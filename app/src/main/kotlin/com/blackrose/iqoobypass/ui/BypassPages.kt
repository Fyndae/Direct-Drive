package com.blackrose.iqoobypass.ui

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackrose.iqoobypass.R
import com.blackrose.iqoobypass.core.AppLanguage
import com.blackrose.iqoobypass.core.GuardEvent
import com.blackrose.iqoobypass.core.PowerTelemetry
import com.blackrose.iqoobypass.core.TelemetrySample
import com.blackrose.iqoobypass.core.ThemeMode
import com.blackrose.iqoobypass.service.BypassTileService
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.util.Locale

@Composable
private fun MiuixLiquidScreen(
    title: String,
    subtitle: String? = null,
    onRefreshClick: () -> Unit,
    content: LazyListScope.() -> Unit
) {
    val isDark = LocalIsDark.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LiquidPalette.screenBg(isDark))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = topInset + 14.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    color = LiquidPalette.title(isDark),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        text = subtitle,
                        color = LiquidPalette.summary(isDark),
                        fontSize = 12.sp
                    )
                }
            }
            IconButton(onClick = onRefreshClick) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    modifier = Modifier.size(21.dp),
                    tint = LiquidPalette.title(isDark).copy(alpha = 0.80f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollVertical(),
            contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset + 116.dp),
            content = content
        )
    }
}

@Composable
private fun GuardEventBanner(
    event: GuardEvent?,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDark.current
    AnimatedVisibility(visible = event != null) {
        event?.let { ev ->
            val accent = if (ev.isWarning) LiquidPalette.amber else LiquidPalette.emerald
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accent.copy(alpha = if (isDark) 0.15f else 0.13f))
                    .border(0.75.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = ev.message,
                    color = LiquidPalette.title(isDark),
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GuardrailChip(
    label: String,
    value: String,
    ok: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDark.current
    val tint = if (ok) LiquidPalette.emerald else LiquidPalette.coral
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = if (isDark) 0.11f else 0.09f))
            .border(0.65.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = LiquidPalette.summary(isDark),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * TAB 0: Clean iQOO Direct Drive Control + Theme & Language.
 */
@Composable
fun BypassHomePage(
    telemetry: PowerTelemetry,
    isBusy: Boolean,
    guardActive: Boolean,
    themeMode: ThemeMode,
    language: AppLanguage,
    lastEvent: GuardEvent?,
    onDismissEvent: () -> Unit,
    onRefresh: () -> Unit,
    onToggleBypass: (Boolean) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDark.current
    val s = LocalStrings.current
    val accent = LiquidPalette.accent(isDark)

    MiuixLiquidScreen(
        title = s.uiTitle,
        subtitle = s.uiSubtitle,
        onRefreshClick = onRefresh
    ) {
        item(key = "hero") {
            LiquidPowerHeroCard(
                telemetry = telemetry,
                guardActive = guardActive
            )
        }

        item(key = "banner") {
            GuardEventBanner(event = lastEvent, onDismiss = onDismissEvent)
        }

        item(key = "master_control") {
            SectionHeader(s.sectionControl)
            SettingsGroupCard {
                val switchSummary = when {
                    isBusy -> s.switchBusy
                    telemetry.bypassEnabled -> s.switchOn
                    !telemetry.hasRoot -> s.switchNoRoot
                    !telemetry.usbOnline -> s.switchUnplugged
                    !telemetry.meetsBatteryFloor -> s.switchLowBattery(telemetry.capacity)
                    else -> s.switchReady
                }

                MiuiToggleRow(
                    checked = telemetry.bypassEnabled,
                    onCheckedChange = { target ->
                        if (!isBusy) onToggleBypass(target)
                    },
                    title = s.switchTitle,
                    summary = switchSummary,
                    accentColor = LiquidPalette.emerald,
                    enabled = telemetry.bypassEnabled || telemetry.canEnableBypass,
                    showDivider = false
                )

                RowDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuardrailChip(
                        label = s.guardUsb,
                        value = if (telemetry.usbOnline) s.guardOnline else s.guardOffline,
                        ok = telemetry.usbOnline,
                        modifier = Modifier.weight(1f)
                    )
                    GuardrailChip(
                        label = s.guardBattery,
                        value = if (telemetry.capacity >= 0) "${telemetry.capacity}%" else "--%",
                        ok = telemetry.meetsBatteryFloor,
                        modifier = Modifier.weight(1f)
                    )
                    GuardrailChip(
                        label = s.guardWatchdog,
                        value = if (guardActive) s.guardActive else s.guardStandby,
                        ok = guardActive || !telemetry.bypassEnabled,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "quick_panel") {
            SectionHeader(s.sectionPanel)
            SettingsGroupCard {
                MiuiActionRow(
                    title = s.tileTitle,
                    summary = s.tileSummary,
                    trailingText = s.tileAddBtn,
                    showDivider = false,
                    onClick = { requestAddQuickSettingsTile(context, s) }
                )
            }
        }

        item(key = "appearance_language") {
            SectionHeader(s.sectionAppearance)
            SettingsGroupCard {
                // Theme selector: System | Light | Dark
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.themeTitle,
                        color = LiquidPalette.title(isDark),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(LiquidPalette.chipBg(isDark))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            ThemeMode.SYSTEM to s.themeSystem,
                            ThemeMode.LIGHT to s.themeLight,
                            ThemeMode.DARK to s.themeDark
                        ).forEach { (mode, label) ->
                            val selected = themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (selected) accent else Color.Transparent)
                                    .clickable { onSelectTheme(mode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else LiquidPalette.title(isDark).copy(alpha = 0.78f),
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                RowDivider()

                // Language selector: English, Tiếng Việt, Русский, 简体中文 (2x2 clean grid)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.languageTitle,
                        color = LiquidPalette.title(isDark),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(
                            listOf(AppLanguage.EN, AppLanguage.VI),
                            listOf(AppLanguage.RU, AppLanguage.ZH)
                        ).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                pair.forEach { lang ->
                                    val selected = language == lang
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) accent.copy(alpha = if (isDark) 0.22f else 0.14f)
                                                else LiquidPalette.chipBg(isDark)
                                            )
                                            .border(
                                                width = if (selected) 1.dp else 0.dp,
                                                color = if (selected) accent.copy(alpha = 0.75f) else Color.Transparent,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onSelectLanguage(lang) }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lang.nativeName,
                                            color = if (selected) accent else LiquidPalette.title(isDark).copy(alpha = 0.85f),
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "footer") {
            Text(
                text = s.footerSafety,
                color = LiquidPalette.summary(isDark).copy(alpha = 0.82f),
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
            )
        }
    }
}

/**
 * TAB 1: Clean Live Monitor (Waveform + Live Sensors + Keep Screen On).
 */
@Composable
fun LiveMonitorPage(
    telemetry: PowerTelemetry,
    history: List<TelemetrySample>,
    guardActive: Boolean,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onRefresh: () -> Unit
) {
    val isDark = LocalIsDark.current
    val s = LocalStrings.current
    var showWatts by rememberSaveable { mutableStateOf(true) }

    MiuixLiquidScreen(
        title = s.monitorTitle,
        subtitle = s.monitorSubtitle,
        onRefreshClick = onRefresh
    ) {
        item(key = "sparkline") {
            SectionHeader(s.sectionWaveform)
            LivePowerSparklineCard(
                samples = history,
                showWatts = showWatts,
                onToggleMode = { showWatts = it }
            )
        }

        item(key = "live_metrics_grid") {
            SectionHeader(s.sectionSensors)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveMetricTile(
                        title = s.sensorPower,
                        value = String.format(Locale.US, "%.2f W", telemetry.batteryWatts),
                        detail = if (telemetry.bypassEnabled) s.sensorPowerBypassed else telemetry.batteryStatus,
                        accent = if (telemetry.bypassEnabled) LiquidPalette.emerald else LiquidPalette.accent(isDark),
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricTile(
                        title = s.sensorCurrent,
                        value = String.format(Locale.US, "%+.0f mA", telemetry.currentMa),
                        detail = "${telemetry.currentNowUa} µA",
                        accent = LiquidPalette.cyan,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveMetricTile(
                        title = s.sensorTemp,
                        value = String.format(Locale.US, "%.1f °C", telemetry.tempC),
                        detail = when {
                            telemetry.tempC >= 42.0 -> s.tempWarm
                            telemetry.tempC >= 36.0 -> s.tempModerate
                            else -> s.tempCool
                        },
                        accent = when {
                            telemetry.tempC >= 42.0 -> LiquidPalette.coral
                            telemetry.tempC >= 37.0 -> LiquidPalette.amber
                            else -> LiquidPalette.emerald
                        },
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricTile(
                        title = s.sensorVoltage,
                        value = String.format(Locale.US, "%.3f V", telemetry.voltageV),
                        detail = s.sensorLevel(if (telemetry.capacity >= 0) "${telemetry.capacity}%" else "--%"),
                        accent = LiquidPalette.blue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveMetricTile(
                        title = s.sensorUsbRail,
                        value = telemetry.usbInputWatts?.let { String.format(Locale.US, "%.1f W", it) }
                            ?: if (telemetry.usbOnline) s.guardOnline else s.guardOffline,
                        detail = telemetry.usbVoltageV?.let { String.format(Locale.US, "%.2f V rail", it) }
                            ?: "usb/online=${telemetry.usbOnlineRaw}",
                        accent = LiquidPalette.cyan,
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricTile(
                        title = s.sensorWatchdog,
                        value = if (guardActive) s.guardActive else s.guardStandby,
                        detail = "disable_charge=${telemetry.disableChargeRaw}",
                        accent = if (guardActive) LiquidPalette.emerald else LiquidPalette.summary(isDark),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "screen_tools") {
            SectionHeader(s.sectionDisplay)
            SettingsGroupCard {
                MiuiToggleRow(
                    checked = keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                    title = s.keepScreenOnTitle,
                    summary = s.keepScreenOnSummary,
                    showDivider = false
                )
            }
        }
    }
}

@Composable
private fun LiveMetricTile(
    title: String,
    value: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDark.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(LiquidPalette.cardBg(isDark))
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            color = LiquidPalette.summary(isDark),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Text(
            text = value,
            color = accent,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = detail,
            color = LiquidPalette.summary(isDark),
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

private fun requestAddQuickSettingsTile(context: Context, s: AppStrings) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val sbm = context.getSystemService(StatusBarManager::class.java)
        if (sbm != null) {
            sbm.requestAddTileService(
                ComponentName(context, BypassTileService::class.java),
                context.getString(R.string.qs_tile_label),
                AndroidIcon.createWithResource(context, R.drawable.ic_qs_bypass),
                context.mainExecutor
            ) { result ->
                val msg = when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> s.tileAddedToast
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> s.tileAlreadyToast
                    else -> s.tileManualToast
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            return
        }
    }
    Toast.makeText(context, s.tileManualToast, Toast.LENGTH_LONG).show()
}
