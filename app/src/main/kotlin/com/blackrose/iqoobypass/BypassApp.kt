package com.blackrose.iqoobypass

import android.app.Application
import com.topjohnwu.superuser.Shell

/**
 * Lightweight Application class that configures libsu defaults.
 * Never starts background services or touches sysfs nodes at boot/launch.
 */
class BypassApp : Application() {
    companion object {
        init {
            Shell.enableVerboseLogging = false
            Shell.setDefaultBuilder(
                Shell.Builder.create()
                    .setFlags(Shell.FLAG_MOUNT_MASTER)
                    .setTimeout(5)
            )
        }
    }
}
