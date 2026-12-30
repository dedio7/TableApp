package com.dedio.dailypulse.ui.main

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dedio.dailypulse.background.AmbientBackground
import com.dedio.dailypulse.background.BackgroundConfig
import com.dedio.dailypulse.battery.rememberBatteryState
import com.dedio.dailypulse.calendar.CalendarWidget
import com.dedio.dailypulse.clock.ClockDisplay
import com.dedio.dailypulse.clock.ClockType
import com.dedio.dailypulse.clock.NightClockPalette
import com.dedio.dailypulse.clock.DateWidget
import com.dedio.dailypulse.clock.WorldClockWidget
import com.dedio.dailypulse.countdown.CountdownWidget
import com.dedio.dailypulse.crypto.CryptoWidget
import com.dedio.dailypulse.photos.PhotoSlideshowBackground
import com.dedio.dailypulse.history.OnThisDayWidget
import com.dedio.dailypulse.inspiration.DiscoveryWidget
import com.dedio.dailypulse.inspiration.InspirationWidget
import com.dedio.dailypulse.media.LyricsWidget
import com.dedio.dailypulse.media.MediaWidget
import com.dedio.dailypulse.news.NewsTicker
import com.dedio.dailypulse.news.visual.VisualNewsWidget
import com.dedio.dailypulse.radio.RadioWidget
import com.dedio.dailypulse.settings.AppSettings
import com.dedio.dailypulse.settings.DashboardScene
import com.dedio.dailypulse.settings.DisplayDensity
import com.dedio.dailypulse.settings.KeepAwakeMode
import com.dedio.dailypulse.settings.SettingsPanel
import com.dedio.dailypulse.stats.StatsWidget
import com.dedio.dailypulse.sunrise.SunriseManager
import com.dedio.dailypulse.timer.TimerWidget
import com.dedio.dailypulse.ui.i18n.LocalStrings
import com.dedio.dailypulse.ui.i18n.Strings
import com.dedio.dailypulse.ui.i18n.ProvideLocalization
import com.dedio.dailypulse.weather.WeatherWidget
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Composable
private fun DiscoveryPager(
    textColor: Color,
    lastInteraction: () -> Unit,
) {
    var motivationIndex by remember { mutableIntStateOf(1) }
    val pages = listOf(1, 2, 3)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(onDragEnd = {
                        if (kotlin.math.abs(totalDrag) > 60f) {
                            val currentIndexInList = pages.indexOf(motivationIndex).coerceAtLeast(0)
                            val nextIndexInList = if (totalDrag < 0) {
                                (currentIndexInList + 1) % pages.size
                            } else {
                                ((currentIndexInList - 1 + pages.size) % pages.size)
                            }
                            motivationIndex = pages[nextIndexInList]
                        }
                        totalDrag = 0f
                    }) { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                        lastInteraction()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Crossfade(targetState = motivationIndex, label = "motivationFade") { index ->
                when (index) {
                    1 -> DiscoveryWidget(index = 0, textColor = textColor)
                    2 -> DiscoveryWidget(index = 1, textColor = textColor)
                    3 -> DiscoveryWidget(index = 2, textColor = textColor)
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pages.forEach { page ->
                Box(
                    modifier = Modifier
                        .size(if (motivationIndex == page) 6.dp else 4.dp)
                        .clip(CircleShape)
                        .background(color = if (motivationIndex == page) textColor else textColor.copy(alpha = 0.3f))
                )
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun RenderWidget(
    widgetId: String,
    clockColor: Color,
    weatherLat: Double,
    weatherLon: Double,
    weatherCity: String,
    appLanguage: String,
    countdownDate: String,
    countdownLabel: String,
    worldClockCities: Set<String>,
    mediaInfo: com.dedio.dailypulse.media.MediaInfo,
    isSmallHeight: Boolean,
    powerSaver: Boolean,
    redNightMode: Boolean,
    density: DisplayDensity,
    lastInteraction: () -> Unit,
    strings: Strings,
    isReorderMode: Boolean,
    orderIndex: Int,
    orderCount: Int,
    isLandscape: Boolean,
    onMoveWidget: (String, Int) -> Unit,
    onPreviewMoveWidget: (String, Int) -> Unit,
    onDragFinished: () -> Unit,
) {
    val dragThresholdPx = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(isReorderMode, widgetId, isLandscape, orderIndex) {
                if (isReorderMode) {
                    var accumulatedX = 0f
                    var accumulatedY = 0f
                    var moved = false
                    detectDragGesturesAfterLongPress(
                        onDragStart = { accumulatedX = 0f; accumulatedY = 0f; moved = false },
                        onDragEnd = { if (moved) onDragFinished() },
                        onDragCancel = { if (moved) onDragFinished() },
                    ) { change, dragAmount ->
                        change.consume()
                        accumulatedX += dragAmount.x
                        accumulatedY += dragAmount.y
                        val horizontalWins = isLandscape && kotlin.math.abs(accumulatedX) > kotlin.math.abs(accumulatedY)
                        val distance = if (horizontalWins) accumulatedX else accumulatedY
                        if (kotlin.math.abs(distance) >= dragThresholdPx) {
                            val direction = if (horizontalWins) {
                                if (distance > 0) 1 else -1
                            } else {
                                val rowDirection = if (distance > 0) 1 else -1
                                rowDirection * if (isLandscape) 2 else 1
                            }
                            onPreviewMoveWidget(widgetId, direction)
                            moved = true
                            if (horizontalWins) accumulatedX = 0f else accumulatedY = 0f
                        }
                    }
                }
            },
    ) {
        when (widgetId) {
        "WORLD_CLOCK" -> WorldClockWidget(timeZones = worldClockCities, textColor = clockColor)
        "STATS" -> StatsWidget(textColor = clockColor)
        "WEATHER" -> WeatherWidget(
            modifier = Modifier.fillMaxWidth(),
            textColor = clockColor,
            latitude = weatherLat,
            longitude = weatherLon,
            cityName = weatherCity,
            language = appLanguage,
            powerSaver = powerSaver,
            density = density,
        )
        "CALENDAR" -> CalendarWidget(
            modifier = Modifier.fillMaxWidth(),
            textColor = clockColor,
            language = appLanguage,
            density = density,
        )
        "MEDIA" -> MediaWidget(modifier = Modifier.fillMaxWidth())
        "TIMER" -> TimerWidget(modifier = Modifier.fillMaxWidth())
        "INSPIRATION" -> InspirationWidget(textColor = clockColor, isSmallHeight = isSmallHeight)
        "DISCOVERY" -> DiscoveryPager(textColor = clockColor, lastInteraction = lastInteraction)
        "ON_THIS_DAY" -> OnThisDayWidget(textColor = clockColor, language = appLanguage)
        "VISUAL_NEWS" -> VisualNewsWidget(
            textColor = clockColor,
            language = appLanguage,
            powerSaver = powerSaver,
        )
        "COUNTDOWN" -> CountdownWidget(targetDate = countdownDate, label = countdownLabel, textColor = clockColor)
        "RADIO" -> RadioWidget(textColor = clockColor)
        "LYRICS" -> LyricsWidget(mediaInfo = mediaInfo, textColor = clockColor)
        "CRYPTO" -> CryptoWidget(
            modifier = Modifier.fillMaxWidth(),
            textColor = clockColor,
            language = appLanguage,
            powerSaver = powerSaver,
            redNightMode = redNightMode,
            density = density,
        )
        }
        if (isReorderMode) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.30f))
                    .border(2.dp, Color(0xFFB388FF).copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            )
            Row(
                modifier = Modifier.align(Alignment.TopStart).zIndex(1f)
                    .padding(6.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color(0xEE101626)).border(1.dp, Color(0xFFB388FF), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("⠿  ${strings.dashboardEditHint}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(1f)
                    .clip(RoundedCornerShape(bottomStart = 12.dp))
                    .background(Color(0xEE101626))
                    .border(1.dp, Color(0xFFB388FF), RoundedCornerShape(bottomStart = 12.dp))
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.dashboardPositionLabel.format(orderIndex + 1, orderCount),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(
                    onClick = { onMoveWidget(widgetId, -1) },
                    enabled = orderIndex > 0,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = strings.dashboardMoveUpLabel },
                ) { Text("↑", color = Color.White, fontSize = 20.sp) }
                IconButton(
                    onClick = { onMoveWidget(widgetId, 1) },
                    enabled = orderIndex < orderCount - 1,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = strings.dashboardMoveDownLabel },
                ) { Text("↓", color = Color.White, fontSize = 20.sp) }
            }
        }
        if (widgetId == "INSPIRATION" || widgetId == "DISCOVERY") {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        color = clockColor.copy(alpha = if (redNightMode) 0.52f else 0.30f),
                        shape = RoundedCornerShape(14.dp),
                    ),
            )
        }
    }
}

@Composable
private fun rememberChargingGlowAlpha(enabled: Boolean): Float {
    if (!enabled) return 0.65f
    val alpha by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "alpha",
    )
    return alpha
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    isDreamMode: Boolean = false,
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings(context) }
    val viewModel: MainScreenViewModel = viewModel {
        MainScreenViewModel(context.applicationContext as android.app.Application, appSettings)
    }
    val batteryInfo = rememberBatteryState()
    val mediaInfo = com.dedio.dailypulse.media.rememberMediaController()

    // ── Settings ──────────────────────────────────────────────────────────
    val atmosphere by viewModel.atmosphere.collectAsStateWithLifecycle()
    val auroraMotion by viewModel.auroraMotion.collectAsStateWithLifecycle()
    val clockTypeName by viewModel.clockTypeName.collectAsStateWithLifecycle()
    val clockColorLong by viewModel.clockColorLong.collectAsStateWithLifecycle()
    val clockNightPaletteName by viewModel.clockNightPalette.collectAsStateWithLifecycle()
    val showSeconds by viewModel.showSeconds.collectAsStateWithLifecycle()
    val neonModeEnabled by viewModel.neonModeEnabled.collectAsStateWithLifecycle()
    val binaryModeName by viewModel.binaryModeName.collectAsStateWithLifecycle()
    val newsEnabled by viewModel.newsEnabled.collectAsStateWithLifecycle()
    val newsRefreshMinutes by viewModel.newsRefreshMinutes.collectAsStateWithLifecycle()
    val newsSources by viewModel.newsSources.collectAsStateWithLifecycle()
    val newsTickerSpeed by viewModel.newsTickerSpeed.collectAsStateWithLifecycle()
    val weatherEnabled by viewModel.weatherEnabled.collectAsStateWithLifecycle()
    val weatherLat by viewModel.weatherLat.collectAsStateWithLifecycle()
    val weatherLon by viewModel.weatherLon.collectAsStateWithLifecycle()
    val weatherCity by viewModel.weatherCity.collectAsStateWithLifecycle()
    val batteryEnabled by viewModel.batteryEnabled.collectAsStateWithLifecycle()
    val mediaEnabled by viewModel.mediaEnabled.collectAsStateWithLifecycle()
    val calendarEnabled by viewModel.calendarEnabled.collectAsStateWithLifecycle()
    val timerEnabled by viewModel.timerEnabled.collectAsStateWithLifecycle()
    val dateFormat by viewModel.dateFormat.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val antiBurnInEnabled by viewModel.antiBurnInEnabled.collectAsStateWithLifecycle()
    val inspirationEnabled by viewModel.inspirationEnabled.collectAsStateWithLifecycle()
    val discoveryEnabled by viewModel.discoveryEnabled.collectAsStateWithLifecycle()
    val sunriseModeEnabled by viewModel.sunriseModeEnabled.collectAsStateWithLifecycle()
    val worldClockEnabled by viewModel.worldClockEnabled.collectAsStateWithLifecycle()
    val worldClockCities by viewModel.worldClockCities.collectAsStateWithLifecycle()
    val statsEnabled by viewModel.statsEnabled.collectAsStateWithLifecycle()
    val widgetOrder by viewModel.widgetOrder.collectAsStateWithLifecycle()
    val onThisDayEnabled by viewModel.onThisDayEnabled.collectAsStateWithLifecycle()
    val visualNewsEnabled by viewModel.visualNewsEnabled.collectAsStateWithLifecycle()
    val countdownEnabled by viewModel.countdownEnabled.collectAsStateWithLifecycle()
    val countdownDate by viewModel.countdownDate.collectAsStateWithLifecycle()
    val countdownLabel by viewModel.countdownLabel.collectAsStateWithLifecycle()
    val radioEnabled by viewModel.radioEnabled.collectAsStateWithLifecycle()
    val lyricsEnabled by viewModel.lyricsEnabled.collectAsStateWithLifecycle()
    val cryptoEnabled by viewModel.cryptoEnabled.collectAsStateWithLifecycle()
    val burnInOffset by viewModel.burnInOffset.collectAsStateWithLifecycle()
    val applyNightShift by viewModel.applyNightShift.collectAsStateWithLifecycle()
    val nightBrightness by viewModel.nightBrightness.collectAsStateWithLifecycle()

    val activeScene by viewModel.activeScene.collectAsStateWithLifecycle()
    val hasCustomSnapshot by viewModel.hasCustomSnapshot.collectAsStateWithLifecycle()
    val displayDensity by viewModel.displayDensity.collectAsStateWithLifecycle()
    val screenBrightness by viewModel.screenBrightness.collectAsStateWithLifecycle()
    val gestureBrightnessEnabled by viewModel.gestureBrightnessEnabled.collectAsStateWithLifecycle()
    val effectiveRedNightMode by viewModel.effectiveRedNightMode.collectAsStateWithLifecycle()
    val effectiveReducedAnimations by viewModel.effectiveReducedAnimations.collectAsStateWithLifecycle()
    val powerSaverEnabled by viewModel.powerSaverEnabled.collectAsStateWithLifecycle()
    val keepAwakeMode by viewModel.keepAwakeMode.collectAsStateWithLifecycle()
    val idleDimEnabled by viewModel.idleDimEnabled.collectAsStateWithLifecycle()
    val idleDimMinutes by viewModel.idleDimMinutes.collectAsStateWithLifecycle()
    val isSleepScheduleActive by viewModel.isSleepScheduleActive.collectAsStateWithLifecycle()
    val allowScreenOffInSleep by viewModel.allowScreenOffInSleep.collectAsStateWithLifecycle()
    val chargeDockScene by viewModel.chargeDockScene.collectAsStateWithLifecycle()
    val photoConfig by viewModel.photoSlideshowConfig.collectAsStateWithLifecycle()
    val photoStatus by viewModel.photoStatus.collectAsStateWithLifecycle()
    val photoValidationState by viewModel.photoValidationState.collectAsStateWithLifecycle()
    val photoRevokedNotice by viewModel.photoRevokedNotice.collectAsStateWithLifecycle()

    // --- UX Idle & Idle-Dim Logic ---
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isIdle by remember { mutableStateOf(false) }
    var isIdleDimActive by remember { mutableStateOf(false) }
    var gestureToastVisible by remember { mutableStateOf(false) }
    var pendingSceneConfirm by remember { mutableStateOf<DashboardScene?>(null) }

    LaunchedEffect(lastInteraction) {
        isIdle = false
        delay(8.seconds)
        isIdle = true
    }

    LaunchedEffect(lastInteraction, idleDimEnabled, idleDimMinutes) {
        isIdleDimActive = false
        if (idleDimEnabled) {
            delay(idleDimMinutes.minutes)
            isIdleDimActive = true
        }
    }

    LaunchedEffect(gestureToastVisible) {
        if (gestureToastVisible) {
            delay(2.seconds)
            gestureToastVisible = false
        }
    }

    LaunchedEffect(photoRevokedNotice) {
        if (photoRevokedNotice > 0) {
            delay(4.seconds)
            viewModel.dismissPhotoRevokedNotice()
        }
    }

    // Optional in-app scene switch when charger is plugged in while app is open
    var previousCharging by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(batteryInfo.isCharging, chargeDockScene) {
        val wasCharging = previousCharging
        previousCharging = batteryInfo.isCharging
        if (wasCharging == false && batteryInfo.isCharging && chargeDockScene != "NONE") {
            val targetScene = DashboardScene.fromId(chargeDockScene)
            if (targetScene != DashboardScene.CUSTOM) {
                viewModel.applyScene(targetScene)
            }
        }
    }

    val isKeepAwakeActive = remember(keepAwakeMode, batteryInfo.isCharging, isSleepScheduleActive, allowScreenOffInSleep) {
        shouldKeepScreenAwake(
            mode = keepAwakeMode,
            isCharging = batteryInfo.isCharging,
            isSleepActive = isSleepScheduleActive,
            allowScreenOffInSleep = allowScreenOffInSleep,
        )
    }

    // --- Explicit Keep Screen On & Window Brightness (zero special permissions) ---
    LaunchedEffect(isKeepAwakeActive, screenBrightness, applyNightShift, nightBrightness, isIdleDimActive, isSleepScheduleActive) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val window = activity.window ?: return@LaunchedEffect

        if (isKeepAwakeActive) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val effectiveBrightness = when {
            isSleepScheduleActive -> 0.05f
            isIdleDimActive -> 0.08f
            applyNightShift -> {
                val base = if (screenBrightness > 0f) screenBrightness else 1.0f
                minOf(base, nightBrightness.coerceIn(0.05f, 0.8f))
            }
            screenBrightness > 0f -> screenBrightness.coerceIn(0.05f, 1.0f)
            else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }

        val lp = window.attributes
        if (lp.screenBrightness != effectiveBrightness) {
            lp.screenBrightness = effectiveBrightness
            window.attributes = lp
        }
    }

    val controlsAlpha by animateFloatAsState(
        targetValue = if (isIdle) 0f else 1f,
        animationSpec = if (effectiveReducedAnimations) snap() else if (isIdle) tween(1500) else tween(300),
        label = "fade",
    )
    val batteryGlowAlpha = rememberChargingGlowAlpha(
        enabled = batteryInfo.isCharging && !effectiveReducedAnimations,
    )

    val enabledWidgetIds = buildSet {
        if (worldClockEnabled) add("WORLD_CLOCK")
        if (statsEnabled) add("STATS")
        if (weatherEnabled) add("WEATHER")
        if (calendarEnabled) add("CALENDAR")
        if (mediaEnabled) add("MEDIA")
        if (timerEnabled) add("TIMER")
        if (inspirationEnabled) add("INSPIRATION")
        if (discoveryEnabled) add("DISCOVERY")
        if (onThisDayEnabled) add("ON_THIS_DAY")
        if (visualNewsEnabled) add("VISUAL_NEWS")
        if (countdownEnabled) add("COUNTDOWN")
        if (radioEnabled) add("RADIO")
        if (lyricsEnabled) add("LYRICS")
        if (cryptoEnabled) add("CRYPTO")
    }
    val anyWidgetEnabled = enabledWidgetIds.isNotEmpty()

    val sunriseManager = remember { SunriseManager(context) }
    val sunriseProgress = if (sunriseModeEnabled && !effectiveRedNightMode) {
        sunriseManager.rememberSunriseProgress()
    } else 0f

    val config = remember(atmosphere, auroraMotion, mediaInfo.isPlaying, sunriseProgress, effectiveReducedAnimations, effectiveRedNightMode, photoConfig.isActive, applyNightShift) {
        BackgroundConfig(
            atmosphere = atmosphere,
            isMusicPlaying = mediaInfo.isPlaying && !effectiveRedNightMode,
            reducedAnimations = effectiveReducedAnimations,
            redNightMode = effectiveRedNightMode,
            photoBackgroundActive = photoConfig.isActive,
            auroraMotion = auroraMotion,
            dimMode = applyNightShift,
        )
    }

    val clockType = remember(clockTypeName) {
        try { ClockType.valueOf(clockTypeName) } catch (_: Exception) { ClockType.FLIP }
    }
    val clockColor = NightClockPalette.effectiveColor(
        userColor = Color(clockColorLong.toInt()),
        redNightActive = effectiveRedNightMode,
        palette = NightClockPalette.fromId(clockNightPaletteName),
    )
    val effectiveNeon = neonModeEnabled && !effectiveRedNightMode && !powerSaverEnabled

    var settingsOpen by remember { mutableStateOf(false) }
    var isDashboardEditing by remember { mutableStateOf(false) }
    var dragPreviewOrder by remember(widgetOrder) { mutableStateOf(widgetOrder) }

    fun moveWidgetPreview(id: String, direction: Int) {
        dragPreviewOrder = AppSettings.moveEnabledWidgetInOrder(dragPreviewOrder, id, direction, enabledWidgetIds)
    }

    fun commitWidgetOrder() {
        viewModel.setWidgetOrder(dragPreviewOrder)
    }
    var newsRefreshTrigger by remember { mutableIntStateOf(0) }

    val gearRotation by animateFloatAsState(
        targetValue = if (settingsOpen) 90f else 0f,
        animationSpec = if (effectiveReducedAnimations) snap() else tween(300),
        label = "gear",
    )

    ProvideLocalization(appLanguage) {
        val strings = LocalStrings.current

        Box(modifier = Modifier.fillMaxSize()) {
            if (photoConfig.isActive) {
                PhotoSlideshowBackground(
                    uris = photoConfig.validUris,
                    intervalSeconds = photoConfig.intervalSeconds,
                    kenBurnsEnabled = photoConfig.kenBurnsActive,
                    onUriFailed = { badUri ->
                        viewModel.handleFailedPhotoUri(badUri)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            AmbientBackground(config = config, modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(
                    modifier = modifier
                        .fillMaxSize()
                        .then(
                            if (!isDreamMode) {
                                Modifier.pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(pass = PointerEventPass.Initial)
                                        lastInteraction = System.currentTimeMillis()
                                    }
                                }
                            } else Modifier
                        )
                        .then(
                            if (antiBurnInEnabled) {
                                Modifier.layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) {
                                        placeable.placeRelative(burnInOffset.x.toInt(), burnInOffset.y.toInt())
                                    }
                                }
                            } else Modifier
                        )
                ) {
                val screenHeight = this.maxHeight
                val isSmallHeight = screenHeight < 500.dp
                val isPortrait = this.maxWidth < screenHeight
                val widgetSpacing = when (displayDensity) {
                    DisplayDensity.COMPACT -> 12.dp
                    DisplayDensity.COMFORTABLE -> 16.dp
                    DisplayDensity.LARGE -> 20.dp
                }

                // Left-edge vertical drag gesture for brightness (no special permissions needed)
                if (!isDreamMode && gestureBrightnessEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(48.dp)
                            .fillMaxHeight(0.75f)
                            .zIndex(9f)
                            .pointerInput(screenBrightness) {
                                detectVerticalDragGestures { change, dragAmount ->
                                    change.consume()
                                    lastInteraction = System.currentTimeMillis()
                                    val base = if (screenBrightness < 0f) 0.55f else screenBrightness
                                    val delta = -dragAmount / (size.height.coerceAtLeast(300))
                                    val updated = (base + delta).coerceIn(0.05f, 1.0f)
                                    viewModel.setScreenBrightness(updated)
                                    gestureToastVisible = true
                                }
                            }
                    )
                }

                // Top-left Quick Controls HUD (Scenes, Brightness, Red Night, Eco, Keep Awake)
                if (!isDreamMode) {
                    QuickControlsBar(
                        visibleAlpha = controlsAlpha,
                        activeScene = activeScene,
                        hasCustomSnapshot = hasCustomSnapshot,
                        screenBrightness = screenBrightness,
                        redNightMode = effectiveRedNightMode,
                        powerSaver = powerSaverEnabled,
                        keepAwakeMode = keepAwakeMode,
                        isKeepAwakeActive = isKeepAwakeActive,
                        layoutEditMode = isDashboardEditing,
                        strings = strings,
                        onSceneSelected = { target ->
                            if (target == DashboardScene.CUSTOM) {
                                viewModel.restoreCustomScene()
                            } else if (target != activeScene) {
                                pendingSceneConfirm = target
                            }
                        },
                        onAdjustBrightness = { value ->
                            viewModel.setScreenBrightness(value)
                            if (value > 0f) gestureToastVisible = true
                        },
                        onToggleRedNight = { viewModel.setRedNightMode(!effectiveRedNightMode) },
                        onTogglePowerSaver = { viewModel.setPowerSaver(!powerSaverEnabled) },
                        onToggleLayoutEdit = { isDashboardEditing = !isDashboardEditing },
                        onCycleKeepAwake = {
                            val next = when (keepAwakeMode) {
                                KeepAwakeMode.OFF -> KeepAwakeMode.WHILE_CHARGING
                                KeepAwakeMode.WHILE_CHARGING -> KeepAwakeMode.ALWAYS
                                KeepAwakeMode.ALWAYS -> KeepAwakeMode.OFF
                            }
                            viewModel.setKeepAwakeMode(next)
                        },
                        onUserInteraction = { lastInteraction = System.currentTimeMillis() },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(
                                top = if (isPortrait) 28.dp else 8.dp,
                                end = 64.dp,
                            )
                            .zIndex(10f),
                    )
                }

                // 1. Unified Energy Ring & Settings
                if (!isDreamMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = if (isPortrait) 28.dp else 8.dp, end = 8.dp)
                            .size(if (isSmallHeight || isPortrait) 48.dp else 56.dp)
                            .zIndex(10f)
                            .clickable {
                                lastInteraction = System.currentTimeMillis()
                                settingsOpen = !settingsOpen
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSmallHeight || isPortrait) 38.dp else 44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f * controlsAlpha)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (batteryEnabled) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val sw = 2.dp.toPx()
                                    val r = (size.minDimension - sw) / 2f
                                    drawCircle(Color.White.copy(alpha = 0.05f), radius = r, style = Stroke(width = sw))
                                    val sweep = (batteryInfo.level / 100f) * 360f
                                    val ringColor = when {
                                        effectiveRedNightMode -> clockColor.copy(alpha = 0.8f)
                                        batteryInfo.level < 20 && !batteryInfo.isCharging -> Color(0xFFFF5252)
                                        else -> Color(0xFF00E5FF).copy(alpha = 0.8f)
                                    }
                                    drawArc(
                                        color = if (batteryInfo.isCharging) Color.White.copy(alpha = batteryGlowAlpha) else ringColor,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = sw, cap = StrokeCap.Round),
                                    )
                                }
                            }
                            Text(
                                text = "⚙",
                                color = if (effectiveRedNightMode) clockColor.copy(alpha = 0.9f * controlsAlpha) else Color.White.copy(alpha = 0.9f * controlsAlpha),
                                fontSize = if (isSmallHeight || isPortrait) 16.sp else 18.sp,
                                modifier = Modifier.rotate(gearRotation)
                            )
                        }
                    }
                } else {
                    if (batteryEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(36.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 2.dp.toPx()
                                val r = (size.minDimension - sw) / 2f
                                drawCircle(Color.White.copy(alpha = 0.05f), radius = r, style = Stroke(width = sw))
                                val sweep = (batteryInfo.level / 100f) * 360f
                                val ringColor = when {
                                    effectiveRedNightMode -> clockColor.copy(alpha = 0.8f)
                                    batteryInfo.level < 20 && !batteryInfo.isCharging -> Color(0xFFFF5252)
                                    else -> Color(0xFF00E5FF).copy(alpha = 0.8f)
                                }
                                drawArc(
                                    color = if (batteryInfo.isCharging) Color.White.copy(alpha = batteryGlowAlpha) else ringColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = sw, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }
                }

                // 2. Main content
                if (isPortrait) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(top = 88.dp, bottom = if (newsEnabled) 80.dp else 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(300.dp).pointerInput(Unit) {
                                var totalDrag = 0f
                                detectHorizontalDragGestures(onDragEnd = {
                                    if (kotlin.math.abs(totalDrag) > 60f) {
                                        val allTypes = ClockType.entries
                                        val currentIndex = allTypes.indexOfFirst { it.name == clockTypeName }
                                        if (currentIndex != -1) {
                                            val nextIndex = if (totalDrag < 0) (currentIndex + 1) % allTypes.size else (currentIndex - 1 + allTypes.size) % allTypes.size
                                            viewModel.setClockType(allTypes[nextIndex].name)
                                        }
                                    }
                                    totalDrag = 0f
                                }) { change, dragAmount -> change.consume(); totalDrag += dragAmount; lastInteraction = System.currentTimeMillis() }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Crossfade(targetState = clockType, label = "clockFade", animationSpec = if (effectiveReducedAnimations) snap() else tween(500)) { targetType ->
                                ClockDisplay(
                                    clockType = targetType,
                                    modifier = Modifier.fillMaxSize(),
                                    textColor = clockColor,
                                    showSeconds = showSeconds,
                                    isNeon = effectiveNeon,
                                    binaryMode = binaryModeName,
                                    reducedMotion = effectiveReducedAnimations,
                                    language = appLanguage,
                                    isFullScreen = !anyWidgetEnabled,
                                )
                            }
                        }
                        DateWidget(textColor = clockColor, dateFormat = dateFormat, isFullScreen = !anyWidgetEnabled)
                        Spacer(modifier = Modifier.height(24.dp))
                        if (anyWidgetEnabled) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(widgetSpacing),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                dragPreviewOrder.forEach { widgetId ->
                                    val enabled = when (widgetId) {
                                        "WORLD_CLOCK" -> worldClockEnabled
                                        "STATS" -> statsEnabled
                                        "WEATHER" -> weatherEnabled
                                        "CALENDAR" -> calendarEnabled
                                        "MEDIA" -> mediaEnabled
                                        "TIMER" -> timerEnabled
                                        "INSPIRATION" -> inspirationEnabled
                                        "DISCOVERY" -> discoveryEnabled
                                        "ON_THIS_DAY" -> onThisDayEnabled
                                        "VISUAL_NEWS" -> visualNewsEnabled
                                        "COUNTDOWN" -> countdownEnabled
                                        "RADIO" -> radioEnabled
                                        "LYRICS" -> lyricsEnabled
                                        "CRYPTO" -> cryptoEnabled
                                        else -> false
                                    }
                                    if (enabled) {
                                        RenderWidget(
                                            widgetId = widgetId,
                                            clockColor = clockColor,
                                            weatherLat = weatherLat,
                                            weatherLon = weatherLon,
                                            weatherCity = weatherCity,
                                            appLanguage = appLanguage,
                                            countdownDate = countdownDate,
                                            countdownLabel = countdownLabel,
                                            worldClockCities = worldClockCities,
                                            mediaInfo = mediaInfo,
                                            isSmallHeight = isSmallHeight,
                                            powerSaver = powerSaverEnabled,
                                            redNightMode = effectiveRedNightMode,
                                            density = displayDensity,
                                            lastInteraction = { lastInteraction = System.currentTimeMillis() },
                                            strings = strings,
                                            isReorderMode = isDashboardEditing,
                                            orderIndex = dragPreviewOrder.filter { it in enabledWidgetIds }.indexOf(widgetId),
                                            orderCount = enabledWidgetIds.size,
                                            isLandscape = !isPortrait,
                                            onMoveWidget = { id, direction ->
                                                moveWidgetPreview(id, direction)
                                                commitWidgetOrder()
                                            },
                                            onPreviewMoveWidget = ::moveWidgetPreview,
                                            onDragFinished = ::commitWidgetOrder,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .padding(
                                top = if (isSmallHeight) 56.dp else 64.dp,
                                bottom = if (newsEnabled) 60.dp else 16.dp,
                                start = 24.dp,
                                end = 24.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(if (isSmallHeight) 12.dp else 32.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(if (anyWidgetEnabled) 1.5f else 1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
                                    var totalDrag = 0f
                                    detectHorizontalDragGestures(onDragEnd = {
                                        if (kotlin.math.abs(totalDrag) > 60f) {
                                            val allTypes = ClockType.entries
                                            val currentIndex = allTypes.indexOfFirst { it.name == clockTypeName }
                                            if (currentIndex != -1) {
                                                val nextIndex = if (totalDrag < 0) (currentIndex + 1) % allTypes.size else (currentIndex - 1 + allTypes.size) % allTypes.size
                                                viewModel.setClockType(allTypes[nextIndex].name)
                                            }
                                        }
                                        totalDrag = 0f
                                    }) { change, dragAmount -> change.consume(); totalDrag += dragAmount; lastInteraction = System.currentTimeMillis() }
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Crossfade(targetState = clockType, label = "clockFade", animationSpec = if (effectiveReducedAnimations) snap() else tween(500)) { targetType ->
                                    ClockDisplay(
                                        clockType = targetType,
                                        modifier = Modifier.fillMaxSize(),
                                        textColor = clockColor,
                                        showSeconds = showSeconds,
                                        isNeon = effectiveNeon,
                                        binaryMode = binaryModeName,
                                        reducedMotion = effectiveReducedAnimations,
                                        language = appLanguage,
                                        isFullScreen = !anyWidgetEnabled,
                                    )
                                }
                            }
                            DateWidget(modifier = Modifier.wrapContentWidth(), textColor = clockColor, dateFormat = dateFormat, isFullScreen = !anyWidgetEnabled)
                            Spacer(modifier = Modifier.height(if (isSmallHeight) 12.dp else 24.dp))
                        }
                        if (anyWidgetEnabled) {
                            val activeWidgets = dragPreviewOrder.filter { widgetId ->
                                when (widgetId) {
                                    "WORLD_CLOCK" -> worldClockEnabled
                                    "STATS" -> statsEnabled
                                    "WEATHER" -> weatherEnabled
                                    "CALENDAR" -> calendarEnabled
                                    "MEDIA" -> mediaEnabled
                                    "TIMER" -> timerEnabled
                                    "INSPIRATION" -> inspirationEnabled
                                    "DISCOVERY" -> discoveryEnabled
                                    "ON_THIS_DAY" -> onThisDayEnabled
                                    "VISUAL_NEWS" -> visualNewsEnabled
                                    "COUNTDOWN" -> countdownEnabled
                                    "RADIO" -> radioEnabled
                                    "LYRICS" -> lyricsEnabled
                                    "CRYPTO" -> cryptoEnabled
                                    else -> false
                                }
                            }

                            val col1 = activeWidgets.filterIndexed { index, _ -> index % 2 == 0 }
                            val col2 = activeWidgets.filterIndexed { index, _ -> index % 2 != 0 }

                            Row(
                                modifier = Modifier
                                    .weight(2f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(widgetSpacing)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(widgetSpacing),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    col1.forEach { widgetId ->
                                        RenderWidget(
                                            widgetId = widgetId,
                                            clockColor = clockColor,
                                            weatherLat = weatherLat,
                                            weatherLon = weatherLon,
                                            weatherCity = weatherCity,
                                            appLanguage = appLanguage,
                                            countdownDate = countdownDate,
                                            countdownLabel = countdownLabel,
                                            worldClockCities = worldClockCities,
                                            mediaInfo = mediaInfo,
                                            isSmallHeight = isSmallHeight,
                                            powerSaver = powerSaverEnabled,
                                            redNightMode = effectiveRedNightMode,
                                            density = displayDensity,
                                            lastInteraction = { lastInteraction = System.currentTimeMillis() },
                                            strings = strings,
                                            isReorderMode = isDashboardEditing,
                                            orderIndex = dragPreviewOrder.filter { it in enabledWidgetIds }.indexOf(widgetId),
                                            orderCount = enabledWidgetIds.size,
                                            isLandscape = !isPortrait,
                                            onMoveWidget = { id, direction ->
                                                moveWidgetPreview(id, direction)
                                                commitWidgetOrder()
                                            },
                                            onPreviewMoveWidget = ::moveWidgetPreview,
                                            onDragFinished = ::commitWidgetOrder,
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(widgetSpacing),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    col2.forEach { widgetId ->
                                        RenderWidget(
                                            widgetId = widgetId,
                                            clockColor = clockColor,
                                            weatherLat = weatherLat,
                                            weatherLon = weatherLon,
                                            weatherCity = weatherCity,
                                            appLanguage = appLanguage,
                                            countdownDate = countdownDate,
                                            countdownLabel = countdownLabel,
                                            worldClockCities = worldClockCities,
                                            mediaInfo = mediaInfo,
                                            isSmallHeight = isSmallHeight,
                                            powerSaver = powerSaverEnabled,
                                            redNightMode = effectiveRedNightMode,
                                            density = displayDensity,
                                            lastInteraction = { lastInteraction = System.currentTimeMillis() },
                                            strings = strings,
                                            isReorderMode = isDashboardEditing,
                                            orderIndex = dragPreviewOrder.filter { it in enabledWidgetIds }.indexOf(widgetId),
                                            orderCount = enabledWidgetIds.size,
                                            isLandscape = !isPortrait,
                                            onMoveWidget = { id, direction ->
                                                moveWidgetPreview(id, direction)
                                                commitWidgetOrder()
                                            },
                                            onPreviewMoveWidget = ::moveWidgetPreview,
                                            onDragFinished = ::commitWidgetOrder,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (newsEnabled) {
                    Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                        NewsTicker(
                            modifier = Modifier.fillMaxWidth(),
                            textColor = clockColor,
                            refreshTrigger = newsRefreshTrigger,
                            refreshIntervalMs = newsRefreshMinutes * 60_000L,
                            enabledSources = newsSources,
                            language = appLanguage,
                            powerSaver = powerSaverEnabled,
                            tickerSpeed = newsTickerSpeed,
                        )
                    }
                }

                BrightnessGestureToast(
                    visible = gestureToastVisible,
                    brightness = screenBrightness,
                    strings = strings,
                    modifier = Modifier.align(Alignment.Center).zIndex(20f),
                )
                PhotoRevokedToast(
                    visible = photoRevokedNotice > 0 && !gestureToastVisible,
                    message = strings.photoRevokedNotice.format(photoRevokedNotice),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp).zIndex(20f),
                )
            }

            SettingsPanel(
                visible = settingsOpen,
                onDismiss = { settingsOpen = false },
                onNewsRefresh = { newsRefreshTrigger++ },
                photoStatus = photoStatus,
                photoValidationState = photoValidationState,
                onCancelPhotoValidation = { viewModel.cancelPhotoValidation() },
                onClearLocalPhotos = { viewModel.clearLocalPhotos() },
                onEditDashboard = {
                    settingsOpen = false
                    isDashboardEditing = true
                },
            )

            SceneConfirmationDialog(
                pendingScene = pendingSceneConfirm,
                strings = strings,
                onConfirm = { scene ->
                    pendingSceneConfirm = null
                    viewModel.applyScene(scene)
                },
                onDismiss = { pendingSceneConfirm = null },
            )

            // Scrim overlay for dim schedule, idle dim, or sleep schedule
            val scrimAlpha = when {
                isSleepScheduleActive -> 0.72f
                isIdleDimActive -> 0.60f
                applyNightShift -> (1f - nightBrightness.coerceIn(0.05f, 0.95f)) * 0.75f
                else -> 0f
            }
            if (scrimAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = scrimAlpha))
                )
            }
        }
    }
    }
}
