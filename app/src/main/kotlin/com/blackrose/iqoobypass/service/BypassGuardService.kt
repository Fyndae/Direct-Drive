package com.blackrose.iqoobypass.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.blackrose.iqoobypass.MainActivity
import com.blackrose.iqoobypass.R
import com.blackrose.iqoobypass.core.BypassController
import com.blackrose.iqoobypass.core.BypassVerificationState
import com.blackrose.iqoobypass.core.PowerTelemetry
import com.blackrose.iqoobypass.core.SysfsPaths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Lightweight ForegroundService started ONLY while hardware bypass charging is active.
 * Checks every 5 seconds and automatically writes "0" to /sys/class/cms_class/disable_charge
 * if usb/online becomes "0" (unplugged) or battery capacity drops below 25%, then stops itself.
 * Never runs at boot.
 */
class BypassGuardService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISABLE_BYPASS) {
            scope.launch {
                BypassController.setBypassEnabled(applicationContext, false)
                stopSelf()
            }
            return START_NOT_STICKY
        }

        val initialNotif = buildOngoingNotification(BypassController.telemetry.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIF_ID_GUARD,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_ID_GUARD, initialNotif)
        }

        BypassController.setGuardRunning(true)

        if (monitorJob?.isActive != true) {
            monitorJob = scope.launch {
                runSafetyWatchdogLoop()
            }
        }

        return START_NOT_STICKY
    }

    private suspend fun runSafetyWatchdogLoop() {
        val nm = getSystemService(NotificationManager::class.java)
        while (scope.isActive) {
            val t = BypassController.readTelemetry()

            // Mandatory Guardrail Check 1: Charger unplugged (usb/online != "1")
            if (!t.usbOnline) {
                val reason = "Safety cutoff: Charger unplugged — restored normal charging"
                BypassController.forceSafeDisable(applicationContext, reason)
                postSafetyAlert(nm, reason)
                stopSelf()
                return
            }

            // Mandatory Guardrail Check 2: Battery capacity < 25%
            if (t.capacity in 0 until SysfsPaths.MIN_SAFE_CAPACITY) {
                val reason = "Safety cutoff: Battery dropped to ${t.capacity}% (< ${SysfsPaths.MIN_SAFE_CAPACITY}%) — restored normal charging"
                BypassController.forceSafeDisable(applicationContext, reason)
                postSafetyAlert(nm, reason)
                stopSelf()
                return
            }

            // If bypass was turned off externally, clean up and stop service immediately
            if (!t.bypassEnabled) {
                BypassTileService.requestTileUpdate(applicationContext)
                stopSelf()
                return
            }

            // Update live ongoing telemetry notification & Quick Settings Tile
            nm?.notify(NOTIF_ID_GUARD, buildOngoingNotification(t))
            BypassTileService.requestTileUpdate(applicationContext)

            delay(SysfsPaths.GUARD_CHECK_INTERVAL_MS)
        }
    }

    override fun onDestroy() {
        BypassController.setGuardRunning(false)
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val guardChannel = NotificationChannel(
            CHANNEL_GUARD,
            "Bypass Charging Guard",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Active 5-second safety monitor & live wattage readout while hardware bypass is ON."
            setShowBadge(false)
        }
        val alertChannel = NotificationChannel(
            CHANNEL_ALERT,
            "Safety Cutoff Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifies when bypass charging is automatically disabled for battery safety."
        }
        nm.createNotificationChannel(guardChannel)
        nm.createNotificationChannel(alertChannel)
    }

    private fun buildOngoingNotification(t: PowerTelemetry): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, BypassGuardService::class.java).apply {
                action = ACTION_DISABLE_BYPASS
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusTag = if (t.verificationState == BypassVerificationState.VERIFIED_BYPASS) {
            "Direct Drive Verified"
        } else {
            "Direct Drive Active"
        }
        val wattsStr = String.format(Locale.US, "%.1fW", t.batteryWatts)
        val maStr = String.format(Locale.US, "%.0f mA", t.absCurrentMa)
        val tempStr = String.format(Locale.US, "%.1f°C", t.tempC)
        val capStr = if (t.capacity >= 0) "${t.capacity}%" else "--%"

        return NotificationCompat.Builder(this, CHANNEL_GUARD)
            .setSmallIcon(R.drawable.ic_qs_bypass)
            .setContentTitle("$statusTag • $wattsStr ($maStr)")
            .setContentText("Battery $capStr • $tempStr • Guard checking every 5s")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, "Turn Off", stopIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun postSafetyAlert(nm: NotificationManager?, reason: String) {
        nm ?: return
        val openIntent = PendingIntent.getActivity(
            this,
            12,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alert = NotificationCompat.Builder(this, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_qs_bypass)
            .setContentTitle("Bypass Charging Auto-Disabled")
            .setContentText(reason)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        nm.notify(NOTIF_ID_ALERT, alert)
    }

    companion object {
        const val ACTION_DISABLE_BYPASS = "com.blackrose.iqoobypass.action.DISABLE_BYPASS"
        private const val CHANNEL_GUARD = "iqoo_bypass_guard"
        private const val CHANNEL_ALERT = "iqoo_bypass_alert"
        private const val NOTIF_ID_GUARD = 1001
        private const val NOTIF_ID_ALERT = 1002

        fun start(context: Context) {
            val intent = Intent(context.applicationContext, BypassGuardService::class.java)
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }

        fun stop(context: Context) {
            context.applicationContext.stopService(
                Intent(context.applicationContext, BypassGuardService::class.java)
            )
        }
    }
}
