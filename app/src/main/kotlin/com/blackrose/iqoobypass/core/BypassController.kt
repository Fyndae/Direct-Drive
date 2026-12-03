package com.blackrose.iqoobypass.core

import android.content.Context
import com.blackrose.iqoobypass.service.BypassGuardService
import com.blackrose.iqoobypass.service.BypassTileService
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Thread-safe hardware bypass controller using libsu Shell.cmd exclusively on Dispatchers.IO.
 * Enforces mandatory safety guardrails for every entry point (App UI, QS Tile, Notification, GuardService).
 */
object BypassController {

    private const val MAX_HISTORY = 48

    private val ioMutex = Mutex()

    private val _telemetry = MutableStateFlow(PowerTelemetry())
    val telemetry: StateFlow<PowerTelemetry> = _telemetry.asStateFlow()

    private val _history = MutableStateFlow<List<TelemetrySample>>(emptyList())
    val history: StateFlow<List<TelemetrySample>> = _history.asStateFlow()

    private val _lastEvent = MutableStateFlow<GuardEvent?>(null)
    val lastEvent: StateFlow<GuardEvent?> = _lastEvent.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _guardRunning = MutableStateFlow(false)
    val guardRunning: StateFlow<Boolean> = _guardRunning.asStateFlow()

    internal fun setGuardRunning(running: Boolean) {
        _guardRunning.value = running
    }

    fun clearEvent() {
        _lastEvent.value = null
    }

    /**
     * Reads all hardware sysfs paths in one fast batched root shell call on Dispatchers.IO.
     */
    suspend fun readTelemetry(): PowerTelemetry = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            readTelemetryLocked()
        }
    }

    /**
     * Safely toggles hardware bypass charging.
     * Refuses to enable if usb/online != "1" or battery capacity < 25%.
     * Starts BypassGuardService ONLY while bypass is active; stops it when disabled.
     */
    suspend fun setBypassEnabled(context: Context, enable: Boolean): ToggleResult =
        withContext(Dispatchers.IO) {
            _isBusy.value = true
            try {
                ioMutex.withLock {
                    val appCtx = context.applicationContext
                    val fresh = readTelemetryLocked()

                    if (!fresh.hasRoot) {
                        _lastEvent.value = GuardEvent(
                            message = "Root access denied. Grant root to toggle bypass charging.",
                            isWarning = true
                        )
                        return@withLock ToggleResult.NoRoot
                    }

                    if (!fresh.nodePresent) {
                        _lastEvent.value = GuardEvent(
                            message = "Hardware node ${SysfsPaths.DISABLE_CHARGE} not found.",
                            isWarning = true
                        )
                        return@withLock ToggleResult.NodeMissing
                    }

                    if (enable) {
                        // Mandatory Guardrail 1: Must be plugged in (usb/online == "1")
                        if (!fresh.usbOnline) {
                            _lastEvent.value = GuardEvent(
                                message = "Refused: Plug in USB charger first (usb/online != 1).",
                                isWarning = true
                            )
                            BypassTileService.requestTileUpdate(appCtx)
                            return@withLock ToggleResult.RefusedUnplugged
                        }

                        // Mandatory Guardrail 2: Battery capacity must be >= 25%
                        if (fresh.capacity < SysfsPaths.MIN_SAFE_CAPACITY) {
                            val pctText = if (fresh.capacity >= 0) "${fresh.capacity}%" else "unknown"
                            _lastEvent.value = GuardEvent(
                                message = "Refused: Battery ($pctText) is below ${SysfsPaths.MIN_SAFE_CAPACITY}% safety limit.",
                                isWarning = true
                            )
                            BypassTileService.requestTileUpdate(appCtx)
                            return@withLock ToggleResult.RefusedLowBattery(fresh.capacity)
                        }

                        val writeRes = Shell.cmd(
                            "printf '1' > ${SysfsPaths.DISABLE_CHARGE}"
                        ).exec()

                        val verify = readTelemetryLocked()
                        if (verify.bypassEnabled) {
                            BypassGuardService.start(appCtx)
                            BypassTileService.requestTileUpdate(appCtx)
                            _lastEvent.value = GuardEvent(
                                message = "Hardware bypass enabled • 5s safety guard active",
                                isWarning = false
                            )
                            ToggleResult.Enabled
                        } else {
                            val err = writeRes.err.joinToString(" ").ifBlank {
                                "Kernel rejected write to disable_charge"
                            }
                            _lastEvent.value = GuardEvent(
                                message = "Failed to enable bypass: $err",
                                isWarning = true
                            )
                            ToggleResult.WriteFailed(err)
                        }
                    } else {
                        val writeRes = Shell.cmd(
                            "printf '0' > ${SysfsPaths.DISABLE_CHARGE}"
                        ).exec()

                        val verify = readTelemetryLocked()
                        BypassGuardService.stop(appCtx)
                        BypassTileService.requestTileUpdate(appCtx)

                        if (!verify.bypassEnabled) {
                            _lastEvent.value = GuardEvent(
                                message = "Normal charging restored • Safety guard stopped",
                                isWarning = false
                            )
                            ToggleResult.Disabled
                        } else {
                            val err = writeRes.err.joinToString(" ").ifBlank {
                                "Could not reset disable_charge to 0"
                            }
                            _lastEvent.value = GuardEvent(
                                message = "Failed to disable bypass: $err",
                                isWarning = true
                            )
                            ToggleResult.WriteFailed(err)
                        }
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }

    /**
     * Emergency guardrail cutoff invoked by BypassGuardService when usb/online becomes "0"
     * or battery capacity drops below 25%.
     */
    suspend fun forceSafeDisable(context: Context, reason: String) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val appCtx = context.applicationContext
            Shell.cmd("printf '0' > ${SysfsPaths.DISABLE_CHARGE}").exec()
            readTelemetryLocked()
            _lastEvent.value = GuardEvent(
                message = reason,
                isWarning = true
            )
            BypassTileService.requestTileUpdate(appCtx)
        }
    }

    /**
     * Syncs BypassGuardService if the user opens the app while bypass is already active externally
     * (e.g., toggled via another tool), and immediately cuts off if unsafe.
     */
    suspend fun syncGuardIfNeeded(context: Context): PowerTelemetry = withContext(Dispatchers.IO) {
        val current = readTelemetry()
        val appCtx = context.applicationContext
        if (current.bypassEnabled) {
            when {
                !current.usbOnline -> {
                    forceSafeDisable(appCtx, "Safety cutoff: Charger unplugged")
                    BypassGuardService.stop(appCtx)
                }
                current.capacity < SysfsPaths.MIN_SAFE_CAPACITY -> {
                    forceSafeDisable(
                        appCtx,
                        "Safety cutoff: Battery below ${SysfsPaths.MIN_SAFE_CAPACITY}% (${current.capacity}%)"
                    )
                    BypassGuardService.stop(appCtx)
                }
                !_guardRunning.value -> {
                    BypassGuardService.start(appCtx)
                }
            }
        } else if (_guardRunning.value) {
            BypassGuardService.stop(appCtx)
        }
        _telemetry.value
    }

    private fun readTelemetryLocked(): PowerTelemetry {
        val shell = try {
            Shell.getShell()
        } catch (_: Throwable) {
            val noRoot = PowerTelemetry(
                initialized = true,
                hasRoot = false,
                timestampMs = System.currentTimeMillis()
            )
            _telemetry.value = noRoot
            return noRoot
        }

        if (!shell.isRoot) {
            val noRoot = PowerTelemetry(
                initialized = true,
                hasRoot = false,
                timestampMs = System.currentTimeMillis()
            )
            _telemetry.value = noRoot
            return noRoot
        }

        val cmd = """
            [ -e ${SysfsPaths.DISABLE_CHARGE} ] && echo "EXISTS=1" || echo "EXISTS=0"
            echo "DISABLE=${'$'}(cat ${SysfsPaths.DISABLE_CHARGE} 2>/dev/null | tr -d '\r\n ')"
            echo "USB=${'$'}(cat ${SysfsPaths.USB_ONLINE} 2>/dev/null | tr -d '\r\n ')"
            echo "CURR=${'$'}(cat ${SysfsPaths.BATTERY_CURRENT_NOW} 2>/dev/null | tr -d '\r\n ')"
            echo "VOLT=${'$'}(cat ${SysfsPaths.BATTERY_VOLTAGE_NOW} 2>/dev/null | tr -d '\r\n ')"
            echo "CAP=${'$'}(cat ${SysfsPaths.BATTERY_CAPACITY} 2>/dev/null | tr -d '\r\n ')"
            echo "TEMP=${'$'}(cat ${SysfsPaths.BATTERY_TEMP} 2>/dev/null | tr -d '\r\n ')"
            echo "STAT=${'$'}(cat ${SysfsPaths.BATTERY_STATUS} 2>/dev/null | tr -d '\r\n')"
            echo "UVOLT=${'$'}(cat ${SysfsPaths.USB_VOLTAGE_NOW} 2>/dev/null | tr -d '\r\n ')"
            echo "UCURR=${'$'}(cat ${SysfsPaths.USB_CURRENT_NOW} 2>/dev/null | tr -d '\r\n ')"
        """.trimIndent()

        val result = Shell.cmd(cmd).exec()
        val map = HashMap<String, String>(12)
        for (line in result.out) {
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx)] = line.substring(idx + 1).trim()
            }
        }

        val now = System.currentTimeMillis()
        val parsed = PowerTelemetry(
            initialized = true,
            hasRoot = true,
            nodePresent = map["EXISTS"] == "1",
            disableChargeRaw = map["DISABLE"].orEmpty().ifEmpty { "--" },
            usbOnlineRaw = map["USB"].orEmpty().ifEmpty { "--" },
            currentNowUa = map["CURR"]?.toLongOrNull() ?: 0L,
            voltageNowUv = map["VOLT"]?.toLongOrNull() ?: 0L,
            capacity = map["CAP"]?.toIntOrNull() ?: -1,
            tempTenthsC = map["TEMP"]?.toIntOrNull() ?: 0,
            batteryStatus = map["STAT"].orEmpty().ifEmpty { "Unknown" },
            usbVoltageNowUv = map["UVOLT"]?.toLongOrNull(),
            usbCurrentNowUa = map["UCURR"]?.toLongOrNull(),
            timestampMs = now
        )

        _telemetry.value = parsed

        val sample = TelemetrySample(
            timestampMs = now,
            batteryWatts = parsed.batteryWatts.toFloat(),
            absCurrentMa = parsed.absCurrentMa.toFloat(),
            tempC = parsed.tempC.toFloat(),
            bypassOn = parsed.bypassEnabled
        )
        val currentList = _history.value
        val updated = if (currentList.size >= MAX_HISTORY) {
            currentList.drop(currentList.size - MAX_HISTORY + 1) + sample
        } else {
            currentList + sample
        }
        _history.value = updated

        return parsed
    }
}
