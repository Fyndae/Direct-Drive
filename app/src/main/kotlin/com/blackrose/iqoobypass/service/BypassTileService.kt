package com.blackrose.iqoobypass.service

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.blackrose.iqoobypass.core.BypassController
import com.blackrose.iqoobypass.core.BypassVerificationState
import com.blackrose.iqoobypass.core.PowerTelemetry
import com.blackrose.iqoobypass.core.SysfsPaths
import com.blackrose.iqoobypass.core.ToggleResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Control Panel / Quick Settings Toggle Tile for hardware bypass charging.
 * Shows live wattage & status in the tile subtitle (API 29+) and enforces all safety guardrails.
 */
class BypassTileService : TileService() {

    private var scope: CoroutineScope? = null

    private fun ensureScope(): CoroutineScope {
        val current = scope
        if (current != null) return current
        return CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scope = it }
    }

    override fun onStartListening() {
        super.onStartListening()
        ensureScope().launch {
            val telemetry = BypassController.syncGuardIfNeeded(applicationContext)
            withContext(Dispatchers.Main) {
                applyTelemetryToTile(telemetry)
            }
        }
    }

    override fun onClick() {
        super.onClick()
        ensureScope().launch {
            val current = BypassController.readTelemetry()
            val wantEnable = !current.bypassEnabled
            val result = BypassController.setBypassEnabled(applicationContext, wantEnable)
            val updated = BypassController.telemetry.value

            withContext(Dispatchers.Main) {
                applyTelemetryToTile(updated)
                when (result) {
                    ToggleResult.Enabled -> Unit
                    ToggleResult.Disabled -> Unit
                    ToggleResult.RefusedUnplugged -> showToast("Bypass refused: Plug in charger first")
                    is ToggleResult.RefusedLowBattery ->
                        showToast("Bypass refused: Battery (${result.capacity}%) is below ${SysfsPaths.MIN_SAFE_CAPACITY}%")
                    ToggleResult.NoRoot -> showToast("Root permission required")
                    ToggleResult.NodeMissing -> showToast("Hardware bypass node not found")
                    is ToggleResult.WriteFailed -> showToast("Bypass toggle failed: ${result.detail}")
                }
            }
        }
    }

    override fun onDestroy() {
        scope?.cancel()
        scope = null
        super.onDestroy()
    }

    private fun applyTelemetryToTile(t: PowerTelemetry) {
        val tile = qsTile ?: return
        tile.label = "Direct Drive"
        when {
            !t.initialized -> {
                tile.state = Tile.STATE_INACTIVE
                tile.subtitle = "Checking…"
            }
            !t.hasRoot -> {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.subtitle = "No root"
            }
            !t.nodePresent -> {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.subtitle = "Unsupported"
            }
            t.bypassEnabled -> {
                tile.state = Tile.STATE_ACTIVE
                val tag = if (t.verificationState == BypassVerificationState.VERIFIED_BYPASS) "OK" else "ON"
                tile.subtitle = String.format(Locale.US, "%s • %.1fW • %d%%", tag, t.batteryWatts, t.capacity)
            }
            !t.usbOnline -> {
                tile.state = Tile.STATE_INACTIVE
                tile.subtitle = "Plug in USB"
            }
            t.capacity < SysfsPaths.MIN_SAFE_CAPACITY -> {
                tile.state = Tile.STATE_INACTIVE
                tile.subtitle = "Low batt (${t.capacity}%)"
            }
            else -> {
                tile.state = Tile.STATE_INACTIVE
                tile.subtitle = String.format(Locale.US, "Off • %.1fW", t.batteryWatts)
            }
        }
        tile.updateTile()
    }

    private fun showToast(msg: String) {
        Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
    }

    companion object {
        fun requestTileUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, BypassTileService::class.java)
                )
            }
        }
    }
}
