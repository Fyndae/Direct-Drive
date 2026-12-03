package com.blackrose.iqoobypass.core

/**
 * Hardware sysfs paths for iQOO Neo 10 true bypass charging & live power telemetry.
 */
object SysfsPaths {
    // Primary toggle node: "1" = bypass ON (battery charging stopped), "0" = normal charging
    const val DISABLE_CHARGE = "/sys/class/cms_class/disable_charge"

    // Required telemetry & safety guardrail nodes
    const val USB_ONLINE = "/sys/class/power_supply/usb/online"
    const val BATTERY_CURRENT_NOW = "/sys/class/power_supply/battery/current_now"
    const val BATTERY_CAPACITY = "/sys/class/power_supply/battery/capacity"
    const val BATTERY_TEMP = "/sys/class/power_supply/battery/temp"

    // Optional read-only telemetry nodes for live wattage & verification diagnostics
    const val BATTERY_VOLTAGE_NOW = "/sys/class/power_supply/battery/voltage_now"
    const val BATTERY_STATUS = "/sys/class/power_supply/battery/status"
    const val USB_VOLTAGE_NOW = "/sys/class/power_supply/usb/voltage_now"
    const val USB_CURRENT_NOW = "/sys/class/power_supply/usb/current_now"

    // Mandatory safety thresholds
    const val MIN_SAFE_CAPACITY = 25
    const val GUARD_CHECK_INTERVAL_MS = 5_000L

    // Near-zero battery current threshold (mA) confirming hardware bypass isolation
    const val BYPASS_VERIFIED_MAX_MA = 150.0
}
