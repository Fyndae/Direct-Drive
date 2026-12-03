package com.blackrose.iqoobypass.core

import kotlin.math.abs

enum class BypassVerificationState {
    INITIALIZING,
    NO_ROOT,
    NODE_MISSING,
    VERIFIED_BYPASS,
    BYPASS_SETTLING,
    BYPASS_UNSAFE,
    NORMAL_CHARGING,
    ON_BATTERY
}

data class TelemetrySample(
    val timestampMs: Long,
    val batteryWatts: Float,
    val absCurrentMa: Float,
    val tempC: Float,
    val bypassOn: Boolean
)

data class GuardEvent(
    val message: String,
    val isWarning: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PowerTelemetry(
    val initialized: Boolean = false,
    val hasRoot: Boolean = false,
    val nodePresent: Boolean = false,
    val disableChargeRaw: String = "--",
    val usbOnlineRaw: String = "--",
    val currentNowUa: Long = 0L,
    val voltageNowUv: Long = 0L,
    val capacity: Int = -1,
    val tempTenthsC: Int = 0,
    val batteryStatus: String = "Unknown",
    val usbVoltageNowUv: Long? = null,
    val usbCurrentNowUa: Long? = null,
    val timestampMs: Long = 0L
) {
    val bypassEnabled: Boolean
        get() = disableChargeRaw == "1"

    val usbOnline: Boolean
        get() = usbOnlineRaw == "1"

    /** Battery current in milliamps (microamps / 1000). */
    val currentMa: Double
        get() = currentNowUa / 1000.0

    val absCurrentMa: Double
        get() = abs(currentMa)

    /** Battery voltage in volts (handles both µV and mV kernel scales). */
    val voltageV: Double
        get() = when {
            voltageNowUv == 0L -> 0.0
            abs(voltageNowUv) > 100_000L -> voltageNowUv / 1_000_000.0
            else -> voltageNowUv / 1000.0
        }

    /** Live battery power in watts = |V_batt * I_batt|. Near 0.0W during true hardware bypass. */
    val batteryWatts: Double
        get() = if (voltageV > 0.0) abs(voltageV * currentMa / 1000.0) else 0.0

    val usbVoltageV: Double?
        get() = usbVoltageNowUv?.takeIf { it > 0L }?.let {
            if (it > 100_000L) it / 1_000_000.0 else it / 1000.0
        }

    val usbCurrentMa: Double?
        get() = usbCurrentNowUa?.takeIf { it != 0L }?.let { abs(it) / 1000.0 }

    val usbInputWatts: Double?
        get() {
            val v = usbVoltageV ?: return null
            val ma = usbCurrentMa ?: return null
            return v * ma / 1000.0
        }

    /** Battery temperature in °C (tenths of °C / 10.0). */
    val tempC: Double
        get() = tempTenthsC / 10.0

    val meetsBatteryFloor: Boolean
        get() = capacity >= SysfsPaths.MIN_SAFE_CAPACITY

    val canEnableBypass: Boolean
        get() = hasRoot && nodePresent && usbOnline && meetsBatteryFloor

    val verificationState: BypassVerificationState
        get() = when {
            !initialized -> BypassVerificationState.INITIALIZING
            !hasRoot -> BypassVerificationState.NO_ROOT
            !nodePresent -> BypassVerificationState.NODE_MISSING
            bypassEnabled && (!usbOnline || !meetsBatteryFloor) -> BypassVerificationState.BYPASS_UNSAFE
            bypassEnabled && absCurrentMa <= SysfsPaths.BYPASS_VERIFIED_MAX_MA ->
                BypassVerificationState.VERIFIED_BYPASS
            bypassEnabled -> BypassVerificationState.BYPASS_SETTLING
            usbOnline -> BypassVerificationState.NORMAL_CHARGING
            else -> BypassVerificationState.ON_BATTERY
        }

    val statusHeadline: String
        get() = when (verificationState) {
            BypassVerificationState.INITIALIZING -> "Reading Sensors"
            BypassVerificationState.NO_ROOT -> "Root Required"
            BypassVerificationState.NODE_MISSING -> "Node Not Found"
            BypassVerificationState.VERIFIED_BYPASS -> "Bypass Verified"
            BypassVerificationState.BYPASS_SETTLING -> "Bypass Active"
            BypassVerificationState.BYPASS_UNSAFE -> "Safety Guard Triggered"
            BypassVerificationState.NORMAL_CHARGING -> "Normal Charging"
            BypassVerificationState.ON_BATTERY -> "On Battery"
        }

    val flowDescription: String
        get() = when (verificationState) {
            BypassVerificationState.VERIFIED_BYPASS ->
                "Hardware bypass working • Battery isolated (~0 mA)"
            BypassVerificationState.BYPASS_SETTLING ->
                "disable_charge=1 • Settling battery current"
            BypassVerificationState.BYPASS_UNSAFE ->
                "Guardrail cutting bypass back to normal"
            BypassVerificationState.NORMAL_CHARGING ->
                if (batteryStatus.equals("Full", ignoreCase = true)) {
                    "Charger connected • Battery full"
                } else {
                    "Charger powering device & charging battery"
                }
            BypassVerificationState.ON_BATTERY ->
                "Unplugged • Running from battery"
            BypassVerificationState.NO_ROOT ->
                "Grant superuser access in Magisk / KernelSU / APatch"
            BypassVerificationState.NODE_MISSING ->
                "/sys/class/cms_class/disable_charge not present"
            BypassVerificationState.INITIALIZING ->
                "Querying hardware power_supply nodes…"
        }
}

sealed interface ToggleResult {
    data object Enabled : ToggleResult
    data object Disabled : ToggleResult
    data object NoRoot : ToggleResult
    data object NodeMissing : ToggleResult
    data object RefusedUnplugged : ToggleResult
    data class RefusedLowBattery(val capacity: Int) : ToggleResult
    data class WriteFailed(val detail: String) : ToggleResult
}
