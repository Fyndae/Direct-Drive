# iQOO Direct Drive

Minimalist **MIUIX + Liquid Glass** hardware bypass charging controller for rooted **iQOO / vivo** devices (`minSdk 29`, `targetSdk 35`, `com.blackrose.iqoobypass`).

Stops battery charging while plugged in so the charger powers the motherboard directly—reducing heat and battery wear during gaming or heavy workloads.

---

## Features

- **Hardware Direct Drive** — Toggles `/sys/class/cms_class/disable_charge` (`1` = bypass ON, `0` = normal charging) via `libsu:core:6.0.0` strictly on `Dispatchers.IO`.
- **Live Power & Verification Hero** — Real-time **Wattage (W)**, **Current (mA)**, **Battery %**, **Temp (°C)**, **Voltage (V)**, and **USB Input (W)** with instant `Direct Drive Verified` status.
- **Live Monitor** — Real-time scrolling **Watts / mA** waveform chart, sensor tiles, and **Keep Screen On** toggle.
- **Control Panel Quick Settings Tile** — Pin **Direct Drive** to Android Quick Settings with live wattage in the tile subtitle.
- **Appearance & Languages** — Instant **System / Light / Dark** theme switcher and **English**, **Tiếng Việt**, **Русский**, **简体中文**.
- **Mandatory Safety Guardrails**:
  - Refuses to enable if `usb/online != "1"` or battery capacity `< 25%`.
  - Lightweight 5-second `BypassGuardService` (runs **only** while Direct Drive is active) automatically restores normal charging (`0`) if unplugged or battery drops below `25%`, then stops itself.
  - **Zero boot execution** (`no RECEIVE_BOOT_COMPLETED`).

---

## How to Check Device Support (Root Required)

Run this command in Termux or ADB Shell:

```bash
su -c "ls -la /sys/class/cms_class/disable_charge"
```

- **Supported:** Outputs file details (e.g. `-rw-r--r-- 1 root root 4096 ... /sys/class/cms_class/disable_charge`).
- **Not Supported:** Outputs `No such file or directory`.

---

## Build

```bash
gradle assembleRelease
```
