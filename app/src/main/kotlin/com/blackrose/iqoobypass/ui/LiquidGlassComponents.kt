package com.blackrose.iqoobypass.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.blackrose.iqoobypass.core.BypassVerificationState
import com.blackrose.iqoobypass.core.PowerTelemetry
import com.blackrose.iqoobypass.core.TelemetrySample
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign

val LocalLiquidBackdrop = compositionLocalOf<LayerBackdrop?> { null }
val LocalIsDark = compositionLocalOf { true }

object LiquidPalette {
    fun screenBg(isDark: Boolean): Color = if (isDark) Color(0xFF000000) else Color(0xFFF5F5F7)
    fun cardBg(isDark: Boolean): Color = if (isDark) Color(0xFF17171A) else Color(0xFFFFFFFF)
    fun title(isDark: Boolean): Color = if (isDark) Color(0xFFF5F5F7) else Color(0xFF111113)
    fun summary(isDark: Boolean): Color = if (isDark) Color(0xFF8E8E93) else Color(0xFF6E6E73)
    fun section(isDark: Boolean): Color = if (isDark) Color(0xFF8E8E93) else Color(0xFF6E6E73)
    fun divider(isDark: Boolean): Color = if (isDark) Color.White.copy(alpha = 0.075f) else Color.Black.copy(alpha = 0.065f)
    fun accent(isDark: Boolean): Color = if (isDark) Color(0xFF4B8BFF) else Color(0xFF007AFF)
    fun chipBg(isDark: Boolean): Color = if (isDark) Color(0xFF26262A) else Color(0xFFEEEEF2)

    val emerald = Color(0xFF34D399)
    val cyan = Color(0xFF38BDF8)
    val blue = Color(0xFF5B9BFF)
    val amber = Color(0xFFF59E0B)
    val coral = Color(0xFFF87171)
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    val isDark = LocalIsDark.current
    Text(
        text = title,
        color = LiquidPalette.section(isDark),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 7.dp)
    )
}

@Composable
fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDark.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(LiquidPalette.cardBg(isDark)),
        content = content
    )
}

@Composable
fun RowDivider() {
    val isDark = LocalIsDark.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(0.5.dp)
            .background(LiquidPalette.divider(isDark))
    )
}

@Composable
fun MiuiToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    summary: String? = null,
    accentColor: Color? = null,
    enabled: Boolean = true,
    showDivider: Boolean = true
) {
    val isDark = LocalIsDark.current
    val activeAccent = accentColor ?: LiquidPalette.accent(isDark)
    if (showDivider) RowDivider()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.72f)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = LiquidPalette.title(isDark),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            )
            if (!summary.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary,
                    color = LiquidPalette.summary(isDark),
                    fontSize = 12.5.sp,
                    lineHeight = 16.5.sp
                )
            }
        }
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            surfaceColor = LiquidPalette.cardBg(isDark),
            isDark = isDark,
            accentColor = activeAccent
        )
    }
}

@Composable
fun MiuiActionRow(
    title: String,
    summary: String? = null,
    trailingText: String? = null,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    val isDark = LocalIsDark.current
    val accent = LiquidPalette.accent(isDark)
    if (showDivider) RowDivider()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = LiquidPalette.title(isDark),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            )
            if (!summary.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary,
                    color = LiquidPalette.summary(isDark),
                    fontSize = 12.5.sp,
                    lineHeight = 16.5.sp
                )
            }
        }
        if (trailingText != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDark) 0.16f else 0.11f))
                    .padding(horizontal = 13.dp, vertical = 6.dp)
            ) {
                Text(
                    text = trailingText,
                    color = accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Signature LiquidOS + Kyant0 Refractive Glass Power Hero Card.
 * Crisp single-line telemetry pills so values like 34.8°C never wrap.
 */
@Composable
fun LiquidPowerHeroCard(
    telemetry: PowerTelemetry,
    guardActive: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDark.current
    val s = LocalStrings.current
    val state = telemetry.verificationState

    val targetMeshA = when (state) {
        BypassVerificationState.VERIFIED_BYPASS -> Color(0xFF053832)
        BypassVerificationState.BYPASS_SETTLING -> Color(0xFF0A3A57)
        BypassVerificationState.NORMAL_CHARGING -> Color(0xFF172E6E)
        BypassVerificationState.BYPASS_UNSAFE,
        BypassVerificationState.NO_ROOT,
        BypassVerificationState.NODE_MISSING -> Color(0xFF5C1111)
        else -> Color(0xFF1F1F23)
    }
    val targetMeshB = when (state) {
        BypassVerificationState.VERIFIED_BYPASS -> Color(0xFF0D8B7C)
        BypassVerificationState.BYPASS_SETTLING -> Color(0xFF0284C7)
        BypassVerificationState.NORMAL_CHARGING -> Color(0xFF2563EB)
        BypassVerificationState.BYPASS_UNSAFE,
        BypassVerificationState.NO_ROOT,
        BypassVerificationState.NODE_MISSING -> Color(0xFFDC2626)
        else -> Color(0xFF33333A)
    }
    val targetMeshC = when (state) {
        BypassVerificationState.VERIFIED_BYPASS -> Color(0xFF34D399)
        BypassVerificationState.BYPASS_SETTLING -> Color(0xFF38BDF8)
        BypassVerificationState.NORMAL_CHARGING -> Color(0xFF60A5FA)
        BypassVerificationState.BYPASS_UNSAFE,
        BypassVerificationState.NO_ROOT,
        BypassVerificationState.NODE_MISSING -> Color(0xFFF97316)
        else -> Color(0xFF71717A)
    }

    val meshA by animateColorAsState(targetMeshA, tween(600), label = "meshA")
    val meshB by animateColorAsState(targetMeshB, tween(600), label = "meshB")
    val meshC by animateColorAsState(targetMeshC, tween(600), label = "meshC")

    val statusColor = when (state) {
        BypassVerificationState.VERIFIED_BYPASS -> LiquidPalette.emerald
        BypassVerificationState.BYPASS_SETTLING -> LiquidPalette.cyan
        BypassVerificationState.NORMAL_CHARGING -> Color(0xFF93C5FD)
        BypassVerificationState.BYPASS_UNSAFE,
        BypassVerificationState.NO_ROOT,
        BypassVerificationState.NODE_MISSING -> LiquidPalette.coral
        else -> Color(0xFFE4E4E7)
    }

    val pulse = rememberInfiniteTransition(label = "liveDot")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    val heroBackdrop = rememberLayerBackdrop()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(26.dp))
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(heroBackdrop)
                .background(
                    Brush.linearGradient(colors = listOf(meshA, meshB, meshA))
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(meshC.copy(alpha = 0.62f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.20f),
                        radius = size.maxDimension * 0.54f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.20f),
                    radius = size.maxDimension * 0.54f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.88f),
                        radius = size.maxDimension * 0.44f
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.88f),
                    radius = size.maxDimension * 0.44f
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp)
                .drawBackdrop(
                    backdrop = heroBackdrop,
                    shape = { RoundedCornerShape(20.dp) },
                    effects = {
                        vibrancy()
                        blur(11.dp.toPx())
                        val minDim = size.minDimension
                        if (minDim > 8f) {
                            val maxR = minDim * 0.35f
                            lens(
                                refractionHeight = 14.dp.toPx().coerceAtMost(maxR),
                                refractionAmount = 20.dp.toPx().coerceAtMost(maxR),
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        }
                    },
                    highlight = {
                        Highlight(
                            alpha = if (isDark) 0.54f else 0.72f,
                            style = HighlightStyle.Default(
                                intensity = 0.65f,
                                angle = (42f * PI / 180f).toFloat(),
                                falloff = 1.25f
                            )
                        )
                    },
                    shadow = {
                        Shadow(radius = 12.dp, color = Color.Black.copy(alpha = 0.28f))
                    },
                    innerShadow = {
                        InnerShadow(radius = 4.dp, alpha = 0.22f)
                    },
                    onDrawSurface = {
                        drawRect(Color(0xFF0A0D14).copy(alpha = if (isDark) 0.45f else 0.35f))
                    }
                )
                .padding(horizontal = 17.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.30f))
                        .border(0.7.dp, statusColor.copy(alpha = 0.50f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.5.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = dotAlpha))
                    )
                    Text(
                        text = s.headlineFor(state).uppercase(Locale.US),
                        color = statusColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Text(
                    text = when {
                        guardActive -> s.badgeGuardOn
                        telemetry.usbOnline -> s.badgeUsbOnline
                        else -> s.badgeUnplugged
                    },
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = s.batteryPowerLabel,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2f", telemetry.batteryWatts),
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                        Text(
                            text = "W",
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "%+.0f mA", telemetry.currentMa),
                        color = statusColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                    Text(
                        text = "node=${telemetry.disableChargeRaw} • ${telemetry.batteryStatus}",
                        color = Color.White.copy(alpha = 0.66f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = s.flowFor(telemetry),
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )

            // Crisp single-line Glass Metric Chips (no wrapping!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                GlassMetricChip(
                    label = s.chipBattery,
                    value = if (telemetry.capacity >= 0) "${telemetry.capacity}%" else "--%",
                    modifier = Modifier.weight(1f)
                )
                GlassMetricChip(
                    label = s.chipTemp,
                    value = String.format(Locale.US, "%.1f°C", telemetry.tempC),
                    modifier = Modifier.weight(1f)
                )
                GlassMetricChip(
                    label = s.chipVoltage,
                    value = if (telemetry.voltageV > 0.0) {
                        String.format(Locale.US, "%.2fV", telemetry.voltageV)
                    } else "--V",
                    modifier = Modifier.weight(1f)
                )
                if (telemetry.usbInputWatts != null) {
                    GlassMetricChip(
                        label = s.chipUsbIn,
                        value = String.format(Locale.US, "%.1fW", telemetry.usbInputWatts),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .border(0.6.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(13.dp))
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.60f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Clean real-time scrolling Wattage / Current waveform card with properly aligned W | mA pill.
 */
@Composable
fun LivePowerSparklineCard(
    samples: List<TelemetrySample>,
    showWatts: Boolean,
    onToggleMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDark.current
    val s = LocalStrings.current
    val accent = LiquidPalette.accent(isDark)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(LiquidPalette.cardBg(isDark))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showWatts) s.waveWattsTitle else s.waveCurrentTitle,
                    color = LiquidPalette.title(isDark),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = s.waveSubtitle,
                    color = LiquidPalette.summary(isDark),
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }

            // Segmented W | mA pill (never squeezed!)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(LiquidPalette.chipBg(isDark))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(true to "W", false to "mA").forEach { (isW, label) ->
                    val sel = showWatts == isW
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (sel) accent else Color.Transparent)
                            .clickable { onToggleMode(isW) }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (sel) Color.White else LiquidPalette.summary(isDark),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        val values = samples.map { if (showWatts) it.batteryWatts else it.absCurrentMa }
        val maxVal = max(
            values.maxOrNull() ?: 0f,
            if (showWatts) 5f else 500f
        ) * 1.15f
        val latest = samples.lastOrNull()
        val lineColor = if (latest?.bypassOn == true) LiquidPalette.emerald else accent
        val gridColor = LiquidPalette.divider(isDark)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) Color(0xFF0E0E11) else Color(0xFFF3F4F8))
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                for (i in 0..3) {
                    val y = h * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                        pathEffect = if (i in 1..2) dash else null
                    )
                }

                val floorThreshold = if (showWatts) 0.8f else 150f
                val floorY = h - (floorThreshold / maxVal).coerceIn(0f, 1f) * h
                drawRect(
                    color = LiquidPalette.emerald.copy(alpha = 0.09f),
                    topLeft = Offset(0f, floorY),
                    size = androidx.compose.ui.geometry.Size(w, h - floorY)
                )

                if (values.size >= 2) {
                    val stepX = w / (values.size - 1).coerceAtLeast(1)
                    val strokePath = Path()
                    val fillPath = Path()

                    values.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = h - (v / maxVal).coerceIn(0f, 1f) * h
                        if (idx == 0) {
                            strokePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            strokePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo((values.size - 1) * stepX, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    val lastX = (values.size - 1) * stepX
                    val lastY = h - (values.last() / maxVal).coerceIn(0f, 1f) * h
                    drawCircle(
                        color = lineColor.copy(alpha = 0.28f),
                        radius = 7.5.dp.toPx(),
                        center = Offset(lastX, lastY)
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 3.8.dp.toPx(),
                        center = Offset(lastX, lastY)
                    )
                }
            }

            Text(
                text = if (showWatts) {
                    String.format(Locale.US, "Max %.1fW", maxVal)
                } else {
                    String.format(Locale.US, "Max %.0f mA", maxVal)
                },
                color = LiquidPalette.summary(isDark),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = s.waveFloorLabel,
                color = LiquidPalette.emerald.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
fun RowScope.LiquidBottomTab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        content = content
    )
}

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val latestOnSelect by rememberUpdatedState(onTabSelected)

    val containerBg = if (isDark) Color(0xCC18181B) else Color(0xD9FFFFFF)
    val pillBg = if (isDark) Color(0x34FFFFFF) else Color(0x66FFFFFF)
    val tabsBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

    BoxWithConstraints(
        modifier = modifier
            .height(62.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val padPx = with(density) { 4.dp.toPx() }
        val innerWidthPx = (totalWidthPx - padPx * 2f).coerceAtLeast(1f)
        val tabWidthPx = innerWidthPx / tabsCount.coerceAtLeast(1)

        val offsetAnimation = remember { Animatable(0f) }
        val maxPanelShiftPx = with(density) { 4.dp.toPx() }
        val computePanelOffsetPx: () -> Float = {
            val frac = (offsetAnimation.value / totalWidthPx.coerceAtLeast(1f)).coerceIn(-1f, 1f)
            maxPanelShiftPx * frac.sign * EaseOut.transform(abs(frac))
        }

        var currentIndex by remember { mutableIntStateOf(selectedTabIndex()) }
        val dampedDrag = remember(scope, tabsCount, tabWidthPx) {
            DampedDragAnimation(
                animationScope = scope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).coerceAtLeast(1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 1.24f,
                onDragStarted = {},
                onDragStopped = {
                    val target = targetValue.roundToInt().coerceIn(0, tabsCount - 1)
                    if (target != currentIndex) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    currentIndex = target
                    animateToValue(target.toFloat())
                    scope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
                },
                onDrag = { _, dragAmount ->
                    val delta = (dragAmount.x / tabWidthPx) * if (isLtr) 1f else -1f
                    updateValue((targetValue + delta).coerceIn(0f, (tabsCount - 1).toFloat()))
                    scope.launch { offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x) }
                }
            )
        }

        LaunchedEffect(selectedTabIndex) {
            snapshotFlow { selectedTabIndex() }
                .collectLatest { idx ->
                    currentIndex = idx
                    dampedDrag.animateToValue(idx.toFloat())
                }
        }
        LaunchedEffect(dampedDrag) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { idx -> latestOnSelect(idx) }
        }

        val interactiveHighlight = remember(scope, tabWidthPx, isLtr) {
            InteractiveHighlight(
                animationScope = scope,
                position = { sz, _ ->
                    val panelShift = computePanelOffsetPx()
                    Offset(
                        x = if (isLtr) (dampedDrag.value + 0.5f) * tabWidthPx + panelShift
                        else sz.width - (dampedDrag.value + 0.5f) * tabWidthPx + panelShift,
                        y = sz.height / 2f
                    )
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = computePanelOffsetPx()
                    val p = dampedDrag.pressProgress
                    val s = lerp(1f, 1f + 12.dp.toPx() / size.width.coerceAtLeast(1f), p)
                    scaleX = s
                    scaleY = s
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        blur(8.dp.toPx())
                        val minDim = size.minDimension
                        if (minDim > 8f) {
                            val maxR = minDim * 0.45f
                            lens(
                                refractionHeight = 22.dp.toPx().coerceAtMost(maxR),
                                refractionAmount = 24.dp.toPx().coerceAtMost(maxR),
                                depthEffect = true
                            )
                        }
                    },
                    highlight = { Highlight.Default.copy(alpha = if (isDark) 0.58f else 0.78f) },
                    shadow = {
                        Shadow(
                            radius = 14.dp,
                            color = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f)
                        )
                    },
                    onDrawSurface = { drawRect(containerBg) }
                )
                .then(interactiveHighlight.modifier)
                .padding(4.dp)
        ) {
            val pillWidthDp = with(density) { tabWidthPx.toDp() }
            Box(
                modifier = Modifier
                    .offset {
                        val xOffsetPx = ((if (isLtr) dampedDrag.value else (tabsCount - 1 - dampedDrag.value)) * tabWidthPx).roundToInt()
                        IntOffset(xOffsetPx, 0)
                    }
                    .width(pillWidthDp)
                    .height(54.dp)
                    .graphicsLayer {
                        val vel = (dampedDrag.velocity / 12f).coerceIn(-0.22f, 0.22f)
                        scaleX = dampedDrag.scaleX / (1f - vel * 0.65f)
                        scaleY = dampedDrag.scaleY * (1f - vel * 0.22f)
                    }
                    .then(interactiveHighlight.gestureModifier)
                    .then(dampedDrag.modifier)
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { CircleShape },
                        effects = {
                            val p = dampedDrag.pressProgress
                            blur(8.dp.toPx() * (1f - 0.5f * p))
                            val minDim = size.minDimension
                            if (minDim > 8f) {
                                val maxR = minDim * 0.45f
                                lens(
                                    refractionHeight = lerp(7.dp.toPx(), 12.dp.toPx(), p).coerceAtMost(maxR),
                                    refractionAmount = lerp(9.dp.toPx(), 16.dp.toPx(), p).coerceAtMost(maxR),
                                    chromaticAberration = p > 0.05f
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = lerp(0.70f, 0.96f, dampedDrag.pressProgress)) },
                        shadow = { Shadow(radius = 8.dp, color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.14f)) },
                        innerShadow = {
                            val p = dampedDrag.pressProgress
                            InnerShadow(radius = lerp(3.dp.value, 7.dp.value, p).dp, alpha = lerp(0.22f, 0.45f, p))
                        },
                        onDrawSurface = {
                            val p = dampedDrag.pressProgress
                            drawRect(pillBg.copy(alpha = pillBg.alpha * (1f - 0.35f * p)))
                        }
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(tabsBackdrop),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    surfaceColor: Color,
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val latestChecked by rememberUpdatedState(checked)
    val latestOnChange by rememberUpdatedState(onCheckedChange)

    val trackOff = if (isDark) Color(0xFF343438) else Color(0xFFD6D6DC)
    val trackW = 54.dp
    val trackH = 30.dp
    val thumbW = 28.dp
    val thumbH = 24.dp
    val density = LocalDensity.current
    val maxTravelPx = with(density) { (trackW - thumbW - 6.dp).toPx() }

    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    val damped = remember(scope, maxTravelPx) {
        DampedDragAnimation(
            animationScope = scope,
            initialValue = if (checked) 1f else 0f,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.32f,
            onDragStarted = {},
            onDragStopped = {
                val target = if (didDrag) targetValue >= 0.5f else !latestChecked
                didDrag = false
                fraction = if (target) 1f else 0f
                animateToValue(fraction)
                if (target != latestChecked) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    latestOnChange(target)
                }
            },
            onDrag = { _, dragAmount ->
                if (!didDrag && abs(dragAmount.x) > 0.25f) didDrag = true
                val delta = dragAmount.x / maxTravelPx.coerceAtLeast(1f)
                fraction = (if (isLtr) fraction + delta else fraction - delta).coerceIn(0f, 1f)
            }
        )
    }

    LaunchedEffect(fraction) { damped.updateValue(fraction) }
    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (target != fraction) {
            fraction = target
            damped.animateToValue(target)
        }
    }

    val trackBackdrop = rememberLayerBackdrop()
    val outerBgBackdrop = rememberCanvasBackdrop {
        drawRect(surfaceColor)
        val f = damped.value.coerceIn(0f, 1f)
        drawRect(
            Color(
                red = lerp(trackOff.red, accentColor.red, f),
                green = lerp(trackOff.green, accentColor.green, f),
                blue = lerp(trackOff.blue, accentColor.blue, f),
                alpha = 1f
            )
        )
    }

    val scaledTrackBackdrop = rememberBackdrop(trackBackdrop) { drawBd ->
        val p = damped.pressProgress
        scale(lerp(0.75f, 0.90f, p), lerp(0.4f, 0.85f, p)) { drawBd() }
    }
    val combinedThumbBackdrop = rememberCombinedBackdrop(outerBgBackdrop, scaledTrackBackdrop)

    Box(
        modifier = modifier.size(trackW, trackH),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(trackBackdrop)
                .clip(CircleShape)
                .drawBehind {
                    val f = damped.value.coerceIn(0f, 1f)
                    drawRect(
                        Color(
                            red = lerp(trackOff.red, accentColor.red, f),
                            green = lerp(trackOff.green, accentColor.green, f),
                            blue = lerp(trackOff.blue, accentColor.blue, f),
                            alpha = 1f
                        )
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        latestOnChange(!latestChecked)
                    }
                }
        )

        Box(
            modifier = Modifier
                .padding(start = 3.dp)
                .offset {
                    val xPx = (damped.value.coerceIn(0f, 1f) * maxTravelPx).roundToInt()
                    IntOffset(if (isLtr) xPx else -xPx, 0)
                }
                .size(thumbW, thumbH)
                .graphicsLayer {
                    val vel = (damped.velocity / 50f).coerceIn(-0.2f, 0.2f)
                    scaleX = damped.scaleX / (1f - vel * 0.75f)
                    scaleY = damped.scaleY * (1f - vel * 0.25f)
                }
                .then(damped.modifier)
                .drawBackdrop(
                    backdrop = combinedThumbBackdrop,
                    shape = { CircleShape },
                    effects = {
                        val p = damped.pressProgress
                        blur(6.dp.toPx() * (1f - p))
                        val minDim = size.minDimension
                        if (minDim > 8f) {
                            val maxR = minDim * 0.45f
                            lens(
                                refractionHeight = lerp(4.dp.toPx(), 9.dp.toPx(), p).coerceAtMost(maxR),
                                refractionAmount = lerp(5.dp.toPx(), 11.dp.toPx(), p).coerceAtMost(maxR),
                                chromaticAberration = p > 0.05f
                            )
                        }
                    },
                    highlight = { Highlight.Ambient },
                    shadow = { Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.16f)) },
                    innerShadow = {
                        val p = damped.pressProgress
                        InnerShadow(radius = (4f * p).dp, alpha = p * 0.65f)
                    },
                    onDrawSurface = {
                        drawRect(Color.White.copy(alpha = lerp(0.95f, 0.45f, damped.pressProgress)))
                    }
                )
        )
    }
}
