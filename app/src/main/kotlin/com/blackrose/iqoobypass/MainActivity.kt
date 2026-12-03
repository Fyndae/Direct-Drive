package com.blackrose.iqoobypass

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.blackrose.iqoobypass.core.AppLanguage
import com.blackrose.iqoobypass.core.AppPrefs
import com.blackrose.iqoobypass.core.BypassController
import com.blackrose.iqoobypass.core.ThemeMode
import com.blackrose.iqoobypass.ui.BypassHomePage
import com.blackrose.iqoobypass.ui.LiquidBottomTab
import com.blackrose.iqoobypass.ui.LiquidBottomTabs
import com.blackrose.iqoobypass.ui.LiquidPalette
import com.blackrose.iqoobypass.ui.LiveMonitorPage
import com.blackrose.iqoobypass.ui.LocalIsDark
import com.blackrose.iqoobypass.ui.LocalLiquidBackdrop
import com.blackrose.iqoobypass.ui.LocalStrings
import com.blackrose.iqoobypass.ui.stringsFor
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

class MainActivity : ComponentActivity() {

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var livePollJob: Job? = null

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Optional notification visibility; guard service still functions safely */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        AppPrefs.init(applicationContext)
        super.onCreate(savedInstanceState)

        setContent {
            val themeMode by AppPrefs.themeMode.collectAsState()
            val language by AppPrefs.language.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Live system bar icon contrast update when switching Light / Dark / System
            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            var keepScreenOn by rememberSaveable { mutableStateOf(false) }

            DisposableEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val colors = if (isDark) darkColorScheme() else lightColorScheme()
            val strings = remember(language) { stringsFor(language) }

            MiuixTheme(colors = colors) {
                CompositionLocalProvider(
                    LocalIsDark provides isDark,
                    LocalStrings provides strings
                ) {
                    DirectDriveRoot(
                        isDark = isDark,
                        themeMode = themeMode,
                        language = language,
                        keepScreenOn = keepScreenOn,
                        onToggleKeepScreenOn = { keepScreenOn = it },
                        onToggleBypass = { enable ->
                            if (enable) requestNotificationsIfNeeded()
                            activityScope.launch {
                                BypassController.setBypassEnabled(applicationContext, enable)
                            }
                        },
                        onSelectTheme = { mode -> AppPrefs.setThemeMode(applicationContext, mode) },
                        onSelectLanguage = { lang -> AppPrefs.setLanguage(applicationContext, lang) },
                        onManualRefresh = {
                            activityScope.launch {
                                BypassController.syncGuardIfNeeded(applicationContext)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        livePollJob?.cancel()
        livePollJob = activityScope.launch {
            BypassController.syncGuardIfNeeded(applicationContext)
            while (isActive) {
                delay(1_200L)
                BypassController.readTelemetry()
            }
        }
    }

    override fun onStop() {
        livePollJob?.cancel()
        livePollJob = null
        super.onStop()
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun DirectDriveRoot(
    isDark: Boolean,
    themeMode: ThemeMode,
    language: AppLanguage,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleBypass: (Boolean) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onManualRefresh: () -> Unit
) {
    val s = LocalStrings.current
    val telemetry by BypassController.telemetry.collectAsState()
    val history by BypassController.history.collectAsState()
    val lastEvent by BypassController.lastEvent.collectAsState()
    val isBusy by BypassController.isBusy.collectAsState()
    val guardActive by BypassController.guardRunning.collectAsState()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val backdrop = rememberLayerBackdrop()
    val accent = if (telemetry.bypassEnabled) LiquidPalette.emerald else LiquidPalette.accent(isDark)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val waveformIcon = remember { buildWaveformIcon() }

    LaunchedEffect(lastEvent?.timestampMs) {
        if (lastEvent != null) {
            delay(if (lastEvent?.isWarning == true) 6_000L else 4_000L)
            BypassController.clearEvent()
        }
    }

    CompositionLocalProvider(LocalLiquidBackdrop provides backdrop) {
        Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop),
                    beyondViewportPageCount = 1,
                    userScrollEnabled = false
                ) { page ->
                    if (page == 0) {
                        BypassHomePage(
                            telemetry = telemetry,
                            isBusy = isBusy,
                            guardActive = guardActive,
                            themeMode = themeMode,
                            language = language,
                            lastEvent = lastEvent,
                            onDismissEvent = { BypassController.clearEvent() },
                            onRefresh = onManualRefresh,
                            onToggleBypass = onToggleBypass,
                            onSelectTheme = onSelectTheme,
                            onSelectLanguage = onSelectLanguage
                        )
                    } else {
                        LiveMonitorPage(
                            telemetry = telemetry,
                            history = history,
                            guardActive = guardActive,
                            keepScreenOn = keepScreenOn,
                            onToggleKeepScreenOn = onToggleKeepScreenOn,
                            onRefresh = onManualRefresh
                        )
                    }
                }

                val bgScrim = LiquidPalette.screenBg(isDark)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(navBottom + 94.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.45f to bgScrim.copy(alpha = 0.72f),
                                1.0f to bgScrim
                            )
                        )
                )

                LiquidBottomTabs(
                    selectedTabIndex = { pagerState.currentPage },
                    onTabSelected = { idx ->
                        scope.launch { pagerState.animateScrollToPage(idx) }
                    },
                    backdrop = backdrop,
                    tabsCount = 2,
                    isDark = isDark,
                    accentColor = accent,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 48.dp)
                        .padding(bottom = navBottom + 16.dp)
                ) {
                    // Tab 0: Direct Drive (uses the user's custom twin-blade toggle emblem!)
                    val sel0 = pagerState.currentPage == 0
                    val tint0 = if (sel0) accent else LiquidPalette.title(isDark).copy(alpha = 0.72f)
                    LiquidBottomTab(
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_qs_bypass),
                            contentDescription = s.tabDrive,
                            modifier = Modifier.size(20.dp),
                            tint = tint0
                        )
                        Text(
                            text = s.tabDrive,
                            color = tint0,
                            fontSize = 11.sp,
                            fontWeight = if (sel0) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }

                    // Tab 1: Monitor
                    val sel1 = pagerState.currentPage == 1
                    val tint1 = if (sel1) accent else LiquidPalette.title(isDark).copy(alpha = 0.72f)
                    LiquidBottomTab(
                        onClick = { scope.launch { pagerState.animateScrollToPage(1) } }
                    ) {
                        Icon(
                            imageVector = waveformIcon,
                            contentDescription = s.tabMonitor,
                            modifier = Modifier.size(20.dp),
                            tint = tint1
                        )
                        Text(
                            text = s.tabMonitor,
                            color = tint1,
                            fontSize = 11.sp,
                            fontWeight = if (sel1) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun buildWaveformIcon(): ImageVector =
    ImageVector.Builder(
        name = "Waveform",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(2.5f, 12.5f)
            lineTo(6.2f, 12.5f)
            lineTo(8.8f, 6.2f)
            lineTo(12.2f, 18.0f)
            lineTo(15.4f, 9.5f)
            lineTo(17.8f, 12.5f)
            lineTo(21.5f, 12.5f)
        }
    }.build()
