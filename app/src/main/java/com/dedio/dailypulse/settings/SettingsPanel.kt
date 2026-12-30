package com.dedio.dailypulse.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dedio.dailypulse.background.Atmosphere
import com.dedio.dailypulse.background.AuroraMotion
import com.dedio.dailypulse.crypto.CryptoLogic
import com.dedio.dailypulse.clock.ClockType
import com.dedio.dailypulse.clock.NightClockPalette
import com.dedio.dailypulse.clock.ClockDisplay
import com.dedio.dailypulse.news.TickerSpeed
import com.dedio.dailypulse.photos.PhotoSlideshowLogic
import com.dedio.dailypulse.ui.i18n.LocalStrings
import com.dedio.dailypulse.ui.main.MainScreenViewModel
import com.dedio.dailypulse.ui.main.SceneConfirmationDialog
import com.dedio.dailypulse.ui.main.sceneLabel
import com.dedio.dailypulse.weather.WeatherLocation
import com.dedio.dailypulse.weather.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val AccentBlue = Color(0xFF4FC3F7)
private val PanelBg = Color(0xFF101626)
private val SurfaceBg = Color(0xFF1E294A)
private val TextPrimary = Color(0xFFEEEEEE)
private val TextSecondary = Color(0xFF90A4AE)
private val DividerColor = Color(0xFF263254)

private val CLOCK_COLOR_PRESETS: List<Pair<String, Color>> = listOf(
    "Bianco" to Color(0xFFFFFFFF), "Arancione" to Color(0xFFFF9100), "Azzurro" to Color(0xFF00B0FF),
    "Verde" to Color(0xFF00E676), "Giallo" to Color(0xFFFFEA00), "Rosa" to Color(0xFFFF4081),
    "Viola" to Color(0xFFD500F9), "Rosso" to Color(0xFFFF1744), "Teal" to Color(0xFF1DE9B6),
    "Ambra" to Color(0xFFFFC400), "Indaco" to Color(0xFF651FFF), "Lime" to Color(0xFFC6FF00),
    "Ciano" to Color(0xFF00E5FF), "Deep Orange" to Color(0xFFFF3D00), "Grigio" to Color(0xFFCFD8DC),
    "Oro" to Color(0xFFFFD700),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPanel(
    visible: Boolean,
    onDismiss: () -> Unit,
    onNewsRefresh: () -> Unit = {},
    photoStatus: MainScreenViewModel.PhotoStatus = MainScreenViewModel.PhotoStatus(),
    photoValidationState: MainScreenViewModel.PhotoValidationState = MainScreenViewModel.PhotoValidationState.IDLE,
    onCancelPhotoValidation: () -> Unit = {},
    onClearLocalPhotos: () -> Unit = {},
    onEditDashboard: () -> Unit = {},
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings(context) }
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var expandedSettingsSection by remember { mutableStateOf("scenes") }
    var previewNight by remember { mutableStateOf(false) }

    val clockType by appSettings.clockType.collectAsStateWithLifecycle(initialValue = "FLIP")
    val clockColor by appSettings.clockColor.collectAsStateWithLifecycle(initialValue = 0xFFE8E8E8L)
    val nightClockPalette by appSettings.clockNightPalette.collectAsStateWithLifecycle(initialValue = "RED")
    val showSeconds by appSettings.showSeconds.collectAsStateWithLifecycle(initialValue = true)
    val neonModeEnabled by appSettings.neonModeEnabled.collectAsStateWithLifecycle(initialValue = false)
    val currentCity by appSettings.weatherCity.collectAsStateWithLifecycle(initialValue = "Roma")
    val binaryMode by appSettings.binaryClockMode.collectAsStateWithLifecycle(initialValue = "BINARY")
    val nightShiftEnabled by appSettings.nightShiftEnabled.collectAsStateWithLifecycle(initialValue = false)
    val antiBurnInEnabled by appSettings.antiBurnInEnabled.collectAsStateWithLifecycle(initialValue = true)
    val appLanguage by appSettings.appLanguage.collectAsStateWithLifecycle(initialValue = "IT")
    val dateFormat by appSettings.dateFormat.collectAsStateWithLifecycle(initialValue = "IT")
    val atmosphereName by appSettings.atmosphereName.collectAsStateWithLifecycle(initialValue = "DEEP_SPACE")
    val auroraMotionId by appSettings.auroraMotion.collectAsStateWithLifecycle(initialValue = "NORMAL")
    val appOrientation by appSettings.appOrientation.collectAsStateWithLifecycle(initialValue = "AUTO")
    
    val nightStart by appSettings.nightModeStart.collectAsStateWithLifecycle(initialValue = 22)
    val nightEnd by appSettings.nightModeEnd.collectAsStateWithLifecycle(initialValue = 7)
    val nightBrightness by appSettings.nightModeBrightness.collectAsStateWithLifecycle(initialValue = 0.3f)

    val weatherEnabled by appSettings.weatherEnabled.collectAsStateWithLifecycle(initialValue = true)
    val weatherUseGps by appSettings.weatherUseGps.collectAsStateWithLifecycle(initialValue = false)
    val batteryEnabled by appSettings.batteryEnabled.collectAsStateWithLifecycle(initialValue = true)
    val mediaEnabled by appSettings.mediaEnabled.collectAsStateWithLifecycle(initialValue = true)
    val calendarEnabled by appSettings.calendarEnabled.collectAsStateWithLifecycle(initialValue = true)
    val timerEnabled by appSettings.timerEnabled.collectAsStateWithLifecycle(initialValue = true)
    val worldClockEnabled by appSettings.worldClockEnabled.collectAsStateWithLifecycle(initialValue = false)
    val worldClockCities by appSettings.worldClockCities.collectAsStateWithLifecycle(initialValue = emptySet())
    val statsEnabled by appSettings.statsEnabled.collectAsStateWithLifecycle(initialValue = false)
    val radioEnabled by appSettings.radioEnabled.collectAsStateWithLifecycle(initialValue = false)
    val lyricsEnabled by appSettings.lyricsEnabled.collectAsStateWithLifecycle(initialValue = false)
    val cryptoEnabled by appSettings.cryptoEnabled.collectAsStateWithLifecycle(initialValue = false)
    val cryptoCoins by appSettings.cryptoCoins.collectAsStateWithLifecycle(initialValue = CryptoLogic.DEFAULT_COINS)
    val cryptoCurrency by appSettings.cryptoCurrency.collectAsStateWithLifecycle(initialValue = "EUR")
    val cryptoRefreshMinutes by appSettings.cryptoRefreshMinutes.collectAsStateWithLifecycle(initialValue = 15)
    val cryptoShow24h by appSettings.cryptoShow24hChange.collectAsStateWithLifecycle(initialValue = true)

    val photoSlideshowEnabled by appSettings.photoSlideshowEnabled.collectAsStateWithLifecycle(initialValue = false)
    val photoIntervalSeconds by appSettings.photoIntervalSeconds.collectAsStateWithLifecycle(initialValue = 30)
    val photoKenBurnsEnabled by appSettings.photoKenBurnsEnabled.collectAsStateWithLifecycle(initialValue = true)

    val tickerSpeedRaw by appSettings.newsTickerSpeed.collectAsStateWithLifecycle(initialValue = TickerSpeed.NORMAL.id)
    val tickerSpeed = TickerSpeed.fromId(tickerSpeedRaw)

    var photoPickerLimitHit by remember { mutableStateOf(false) }
    LaunchedEffect(photoPickerLimitHit) {
        if (photoPickerLimitHit) {
            delay(4.seconds)
            photoPickerLimitHit = false
        }
    }

    // maxItems bounds Android Photo Picker's "preparing selected media..." step on old/cloud-heavy devices.
    val multiplePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(PhotoSlideshowLogic.MAX_SELECTED_PHOTOS)
    ) { uris ->
        if (uris.isNullOrEmpty()) {
            Log.d(PhotoSlideshowLogic.TAG, "picker=PickMultipleVisualMedia maxItems=${PhotoSlideshowLogic.MAX_SELECTED_PHOTOS} received=0")
            return@rememberLauncherForActivityResult
        }
        val limited = uris.take(PhotoSlideshowLogic.MAX_SELECTED_PHOTOS)
        photoPickerLimitHit = uris.size > PhotoSlideshowLogic.MAX_SELECTED_PHOTOS
        Log.d(
            PhotoSlideshowLogic.TAG,
            "picker=PickMultipleVisualMedia maxItems=${PhotoSlideshowLogic.MAX_SELECTED_PHOTOS} received=${uris.size} kept=${limited.size}",
        )
        // Persistable permissions and DataStore writes run off the main thread; validation follows in ViewModel.
        scope.launch(Dispatchers.IO) {
            limited.forEach { PhotoSlideshowLogic.takePersistableReadPermission(context, it) }
            val existing = appSettings.photoUris.first()
            val combined = PhotoSlideshowLogic.limitSelectedUris(existing + limited.map { it.toString() })
            appSettings.setPhotoUris(combined)
            appSettings.setPhotoSlideshowEnabled(true)
            appSettings.markCustomized()
        }
    }

    val treePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) {
            Log.d(PhotoSlideshowLogic.TAG, "picker=OpenDocumentTree received=0")
            return@rememberLauncherForActivityResult
        }
        Log.d(PhotoSlideshowLogic.TAG, "picker=OpenDocumentTree received=1")
        scope.launch(Dispatchers.IO) {
            PhotoSlideshowLogic.takePersistableReadPermission(context, uri)
            appSettings.setPhotoTreeUri(uri.toString())
            appSettings.setPhotoSlideshowEnabled(true)
            appSettings.markCustomized()
        }
    }
    val sunriseModeEnabled by appSettings.sunriseModeEnabled.collectAsStateWithLifecycle(initialValue = false)
    
    val onThisDayEnabled by appSettings.onThisDayEnabled.collectAsStateWithLifecycle(initialValue = false)
    val visualNewsEnabled by appSettings.visualNewsEnabled.collectAsStateWithLifecycle(initialValue = false)
    val countdownEnabled by appSettings.countdownEnabled.collectAsStateWithLifecycle(initialValue = false)

    val inspirationEnabled by appSettings.inspirationEnabled.collectAsStateWithLifecycle(initialValue = false)
    val discoveryEnabled by appSettings.discoveryEnabled.collectAsStateWithLifecycle(initialValue = false)
    val newsEnabled by appSettings.newsEnabled.collectAsStateWithLifecycle(initialValue = true)

    val widgetOrder by appSettings.widgetOrder.collectAsStateWithLifecycle(initialValue = AppSettings.DEFAULT_WIDGET_ORDER)

    val activeSceneRaw by appSettings.activeScene.collectAsStateWithLifecycle(initialValue = DashboardScene.CUSTOM.id)
    val activeScene = remember(activeSceneRaw) { DashboardScene.fromId(activeSceneRaw) }
    val customSnapshotJson by appSettings.customSnapshotJson.collectAsStateWithLifecycle(initialValue = null)
    val hasCustomSnapshot = !customSnapshotJson.isNullOrBlank()
    val displayDensityRaw by appSettings.displayDensity.collectAsStateWithLifecycle(initialValue = DisplayDensity.COMFORTABLE.id)
    val screenBrightness by appSettings.screenBrightness.collectAsStateWithLifecycle(initialValue = -1f)
    val gestureBrightnessEnabled by appSettings.gestureBrightnessEnabled.collectAsStateWithLifecycle(initialValue = true)
    val redNightModeEnabled by appSettings.redNightModeEnabled.collectAsStateWithLifecycle(initialValue = false)
    val redNightWithSchedule by appSettings.redNightWithSchedule.collectAsStateWithLifecycle(initialValue = false)
    val powerSaverEnabled by appSettings.powerSaverEnabled.collectAsStateWithLifecycle(initialValue = false)
    val keepAwakeModeRaw by appSettings.keepAwakeMode.collectAsStateWithLifecycle(initialValue = KeepAwakeMode.OFF.id)
    val idleDimEnabled by appSettings.idleDimEnabled.collectAsStateWithLifecycle(initialValue = false)
    val idleDimMinutes by appSettings.idleDimMinutes.collectAsStateWithLifecycle(initialValue = 2)
    val sleepScheduleEnabled by appSettings.sleepScheduleEnabled.collectAsStateWithLifecycle(initialValue = false)
    val sleepStartHour by appSettings.sleepStartHour.collectAsStateWithLifecycle(initialValue = 23)
    val sleepEndHour by appSettings.sleepEndHour.collectAsStateWithLifecycle(initialValue = 6)
    val allowScreenOffInSleep by appSettings.allowScreenOffInSleep.collectAsStateWithLifecycle(initialValue = true)
    val chargeDockScene by appSettings.chargeDockScene.collectAsStateWithLifecycle(initialValue = "NONE")

    var pendingSceneConfirm by remember { mutableStateOf<DashboardScene?>(null) }
    var showAutostartGuide by remember { mutableStateOf(false) }
    var intervalDraft by remember(photoIntervalSeconds) { mutableFloatStateOf(photoIntervalSeconds.toFloat()) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCoarseLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCoarseLocationPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val versionLabel = remember(context) {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = PackageInfoCompat.getLongVersionCode(info)
            "DailyPulse Version ${info.versionName} (Code $code)"
        } catch (_: Exception) {
            "DailyPulse"
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCoarseLocationPermission = granted
        scope.launch { appSettings.setWeatherUseGps(granted) }
    }

    val weatherRepo = remember { WeatherRepository() }
    var cityQuery by remember { mutableStateOf("") }
    val searchResults = remember { mutableStateListOf<WeatherLocation>() }

    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
    if (backDispatcher != null) {
        BackHandler(enabled = visible) {
            onDismiss()
        }
    }

    LaunchedEffect(cityQuery) {
        if (cityQuery.length >= 2) {
            delay(600.milliseconds)
            val results = weatherRepo.searchCity(cityQuery, appLanguage)
            searchResults.clear()
            searchResults.addAll(results)
        } else {
            searchResults.clear()
        }
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable { onDismiss() })
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        ) + fadeIn(),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeOut()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(400.dp)
                    .background(PanelBg)
                    .padding(vertical = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = strings.settingsTitle.uppercase(), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    IconButton(onClick = onDismiss) { Text("✕", color = TextSecondary, fontSize = 20.sp) }
                }
                
                HorizontalDivider(color = DividerColor, thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // ─── 0. DASHBOARD SCENES ───
                SettingGroup(
                    title = strings.scenesSection,
                    summary = sceneLabel(activeScene, strings),
                    expanded = expandedSettingsSection == "scenes",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "scenes") "" else "scenes" },
                ) {
                    val presets = listOf(
                        DashboardScene.MORNING,
                        DashboardScene.WORK,
                        DashboardScene.NIGHT,
                        DashboardScene.WEEKEND,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { scene ->
                                    val isSelected = activeScene == scene
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) AccentBlue.copy(alpha = 0.22f) else SurfaceBg)
                                            .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (scene != activeScene) {
                                                    pendingSceneConfirm = scene
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = sceneLabel(scene, strings).uppercase(),
                                            color = if (isSelected) AccentBlue else TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }

                        if (activeScene != DashboardScene.CUSTOM || hasCustomSnapshot) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (activeScene == DashboardScene.CUSTOM) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                    .border(1.dp, if (activeScene == DashboardScene.CUSTOM) AccentBlue else DividerColor, RoundedCornerShape(10.dp))
                                    .clickable { scope.launch { appSettings.restoreCustomSnapshot() } }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (activeScene == DashboardScene.CUSTOM) {
                                        "✓ ${strings.sceneCustom.uppercase()}"
                                    } else {
                                        "↩ ${strings.sceneReturnCustom.uppercase()}"
                                    },
                                    color = if (activeScene == DashboardScene.CUSTOM) AccentBlue else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // ─── 1. GENERAL & SYSTEM ───
                SettingGroup(
                    title = strings.dataSection,
                    summary = "$appLanguage • $dateFormat • $appOrientation",
                    expanded = expandedSettingsSection == "data",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "data") "" else "data" },
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingLabel(label = strings.languageLabel, horizontalPadding = 0.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("IT" to "ITALIANO", "EN" to "ENGLISH").forEach { (code, label) ->
                            val isSelected = appLanguage == code
                            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg).border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp)).clickable { scope.launch { appSettings.setAppLanguage(code) } }.padding(8.dp), contentAlignment = Alignment.Center) {
                                Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingLabel(label = strings.dateFormatLabel, horizontalPadding = 0.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("IT" to (if(appLanguage == "IT") "GIORNO/MESE" else "DAY/MONTH"), "EN" to (if(appLanguage == "IT") "MESE/GIORNO" else "MONTH/DAY")).forEach { (code, label) ->
                            val isSelected = dateFormat == code
                            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg).border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp)).clickable { scope.launch { appSettings.setDateFormat(code) } }.padding(8.dp), contentAlignment = Alignment.Center) {
                                Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SettingLabel(label = strings.screenOrientationLabel, horizontalPadding = 0.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AUTO" to strings.orientationAuto, "PORTRAIT" to strings.orientationPortrait, "LANDSCAPE" to strings.orientationLandscape).forEach { (code, label) ->
                            val isSelected = appOrientation == code
                            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg).border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp)).clickable { scope.launch { appSettings.setAppOrientation(code) } }.padding(8.dp), contentAlignment = Alignment.Center) {
                                Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 9.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }

                // ─── 2. CLOCK & APPEARANCE ───
                SettingGroup(
                    title = strings.clockAppearanceSection,
                    summary = "${clockType.lowercase().replaceFirstChar(Char::uppercase)} • ${Atmosphere.fromId(atmosphereName).displayName}",
                    expanded = expandedSettingsSection == "appearance",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "appearance") "" else "appearance" },
                ) {
                    SettingLabel(label = strings.clockTypeLabel, horizontalPadding = 0.dp)
                    ClockTypeSelector(selected = clockType, language = appLanguage, onSelect = { scope.launch { appSettings.setClockType(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    SettingLabel(label = strings.clockColorLabel, horizontalPadding = 0.dp)
                    ColorPicker(colors = CLOCK_COLOR_PRESETS, selectedColor = Color(clockColor.toInt()), onColorSelected = { scope.launch { appSettings.setClockColor(it.toArgb().toLong() and 0xFFFFFFFFL); appSettings.markCustomized() } }, horizontalPadding = 0.dp)

                    Spacer(modifier = Modifier.height(12.dp))
                    SettingLabel(label = strings.nightPaletteLabel, horizontalPadding = 0.dp)
                    NightPaletteSelector(
                        selected = nightClockPalette,
                        language = appLanguage,
                        onSelect = { palette -> scope.launch { appSettings.setClockNightPalette(palette.id); appSettings.markCustomized() } },
                    )
                    SettingLabel(label = strings.clockPreviewLabel, horizontalPadding = 0.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to strings.clockPreviewDayLabel, true to strings.clockPreviewNightLabel).forEach { (night, label) ->
                            val selectedPreview = previewNight == night
                            Box(
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (selectedPreview) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                    .border(1.dp, if (selectedPreview) AccentBlue else DividerColor, RoundedCornerShape(10.dp))
                                    .clickable { previewNight = night },
                                contentAlignment = Alignment.Center,
                            ) { Text(label, color = if (selectedPreview) AccentBlue else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF080B14)).border(1.dp, DividerColor, RoundedCornerShape(12.dp)),
                    ) {
                        ClockDisplay(
                            clockType = ClockType.entries.firstOrNull { it.name == clockType } ?: ClockType.FLIP,
                            modifier = Modifier.fillMaxSize(),
                            textColor = if (previewNight) NightClockPalette.fromId(nightClockPalette).color else Color(clockColor.toInt()),
                            showSeconds = false,
                            binaryMode = binaryMode,
                            language = appLanguage,
                            isNeon = neonModeEnabled,
                            reducedMotion = true,
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingSwitch(label = strings.neonModeLabel, checked = neonModeEnabled, onCheckedChange = { scope.launch { appSettings.setNeonModeEnabled(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)
                    Text(strings.clockNeonHint, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                    SettingSwitch(label = strings.showSecondsLabel, checked = showSeconds, onCheckedChange = { scope.launch { appSettings.setShowSeconds(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)

                    Spacer(modifier = Modifier.height(16.dp))
                    SettingLabel(label = strings.backgroundSection, horizontalPadding = 0.dp)
                    AtmosphereGallery(selected = atmosphereName, onSelect = { scope.launch { appSettings.setAtmosphereName(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)
                    if (atmosphereName == Atmosphere.AURORA.name) {
                        Text(
                            text = strings.auroraDescription,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        SettingLabel(label = strings.auroraMotionLabel, horizontalPadding = 0.dp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AuroraMotion.CALM to strings.auroraCalm,
                                AuroraMotion.NORMAL to strings.auroraNormal,
                                AuroraMotion.OFF to strings.auroraOff,
                            ).forEach { (motion, label) ->
                                val selected = AuroraMotion.fromId(auroraMotionId) == motion
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                        .border(1.dp, if (selected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                        .clickable {
                                            scope.launch {
                                                appSettings.setAuroraMotion(motion.id)
                                                appSettings.markCustomized()
                                            }
                                        }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label, color = if (selected) AccentBlue else TextPrimary, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }

                // ─── 2B. LOCAL PHOTO SLIDESHOW ───
                SettingGroup(
                    title = strings.localPhotosSection,
                    summary = strings.photoCountsLabel.format(photoStatus.selectedCount, photoStatus.validCount, photoStatus.revokedCount),
                    expanded = expandedSettingsSection == "photos",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "photos") "" else "photos" },
                ) {
                    SettingSwitch(
                        label = strings.photoSlideshowEnabledLabel,
                        checked = photoSlideshowEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                appSettings.setPhotoSlideshowEnabled(enabled)
                                appSettings.markCustomized()
                            }
                        },
                        horizontalPadding = 0.dp,
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.photoCountsLabel.format(
                            photoStatus.selectedCount,
                            photoStatus.validCount,
                            photoStatus.revokedCount,
                        ),
                        color = if (photoStatus.revokedCount > 0) Color(0xFFFFB74D) else TextSecondary,
                        fontSize = 11.sp,
                    )

                    if (photoSlideshowEnabled && redNightModeEnabled) {
                        Text(
                            text = strings.photoRedNightSuppressed,
                            color = Color(0xFFFFB74D),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (photoSlideshowEnabled && photoStatus.validCount == 0 &&
                        photoValidationState == MainScreenViewModel.PhotoValidationState.IDLE) {
                        Text(
                            text = strings.photoNoValidFallback,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (photoValidationState == MainScreenViewModel.PhotoValidationState.CHECKING) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = strings.photoValidationInProgress, color = AccentBlue, fontSize = 11.sp)
                            TextButton(onClick = onCancelPhotoValidation, modifier = Modifier.heightIn(min = 28.dp)) {
                                Text(text = strings.photoValidationCancel, color = AccentBlue, fontSize = 11.sp)
                            }
                        }
                    }
                    if (photoValidationState == MainScreenViewModel.PhotoValidationState.TIMED_OUT ||
                        photoValidationState == MainScreenViewModel.PhotoValidationState.CANCELLED) {
                        Text(
                            text = strings.photoValidationTimeout,
                            color = Color(0xFFFFB74D),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (photoPickerLimitHit) {
                        Text(
                            text = strings.photoPickerMaxNotice,
                            color = Color(0xFFFFB74D),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            strings.photoPickFilesLabel to {
                                multiplePhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            strings.photoPickFolderLabel to { treePickerLauncher.launch(null) },
                        ).forEach { (label, action) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AccentBlue.copy(alpha = 0.2f))
                                    .border(1.dp, AccentBlue, RoundedCornerShape(8.dp))
                                    .clickable(onClick = { action() })
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = label, color = AccentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    Text(
                        text = strings.photoPickerMaxNotice,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            strings.photoRemoveSelectedLabel to {
                                scope.launch {
                                    appSettings.setPhotoUris(emptyList())
                                    appSettings.markCustomized()
                                }
                            },
                            strings.photoClearAllLabel to {
                                scope.launch {
                                    appSettings.clearLocalPhotos()
                                    onClearLocalPhotos()
                                    appSettings.markCustomized()
                                }
                            },
                        ).forEach { (label, action) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SurfaceBg)
                                    .border(1.dp, DividerColor, RoundedCornerShape(8.dp))
                                    .clickable(onClick = { action() })
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = label, color = TextSecondary, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.photoIntervalLabel.format(intervalDraft.toInt()),
                        color = TextSecondary,
                        fontSize = 11.sp,
                    )
                    Slider(
                        value = intervalDraft,
                        onValueChange = { intervalDraft = it },
                        onValueChangeFinished = {
                            scope.launch {
                                appSettings.setPhotoIntervalSeconds(intervalDraft.toInt())
                                appSettings.markCustomized()
                            }
                        },
                        valueRange = PhotoSlideshowLogic.MIN_INTERVAL_SECONDS.toFloat()..PhotoSlideshowLogic.MAX_INTERVAL_SECONDS.toFloat(),
                    )
                    SettingSwitch(
                        label = strings.photoKenBurnsLabel,
                        checked = photoKenBurnsEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                appSettings.setPhotoKenBurnsEnabled(enabled)
                                appSettings.markCustomized()
                            }
                        },
                        horizontalPadding = 0.dp,
                    )
                }

                // ─── 3. WIDGETS & FEATURES ───
                SettingGroup(
                    title = strings.dashboardSection,
                    summary = strings.dashboardEditHint,
                    expanded = expandedSettingsSection == "dashboard",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "dashboard") "" else "dashboard" },
                ) {
                    SettingLabel(label = if(appLanguage == "IT") "GESTIONE WIDGET" else "WIDGET MANAGEMENT", horizontalPadding = 0.dp)
                    WidgetManagerList(
                        currentOrder = widgetOrder,
                        onToggle = { id, enabled ->
                            scope.launch {
                                appSettings.markCustomized()
                                when(id) {
                                    "WORLD_CLOCK" -> appSettings.setWorldClockEnabled(enabled)
                                    "STATS" -> appSettings.setStatsEnabled(enabled)
                                    "WEATHER" -> appSettings.setWeatherEnabled(enabled)
                                    "CALENDAR" -> appSettings.setCalendarEnabled(enabled)
                                    "MEDIA" -> appSettings.setMediaEnabled(enabled)
                                    "TIMER" -> appSettings.setTimerEnabled(enabled)
                                    "INSPIRATION" -> appSettings.setInspirationEnabled(enabled)
                                    "DISCOVERY" -> appSettings.setDiscoveryEnabled(enabled)
                                    "ON_THIS_DAY" -> appSettings.setOnThisDayEnabled(enabled)
                                    "VISUAL_NEWS" -> appSettings.setVisualNewsEnabled(enabled)
                                    "COUNTDOWN" -> appSettings.setCountdownEnabled(enabled)
                                    "RADIO" -> appSettings.setRadioEnabled(enabled)
                                    "LYRICS" -> appSettings.setLyricsEnabled(enabled)
                                    "CRYPTO" -> appSettings.setCryptoEnabled(enabled)
                                }
                            }
                        },
                        states = mapOf(
                            "WORLD_CLOCK" to worldClockEnabled,
                            "STATS" to statsEnabled,
                            "WEATHER" to weatherEnabled,
                            "CALENDAR" to calendarEnabled,
                            "MEDIA" to mediaEnabled,
                            "TIMER" to timerEnabled,
                            "INSPIRATION" to inspirationEnabled,
                            "DISCOVERY" to discoveryEnabled,
                            "ON_THIS_DAY" to onThisDayEnabled,
                            "VISUAL_NEWS" to visualNewsEnabled,
                            "COUNTDOWN" to countdownEnabled,
                            "RADIO" to radioEnabled,
                            "LYRICS" to lyricsEnabled,
                            "CRYPTO" to cryptoEnabled,
                        ),
                        appLanguage = appLanguage
                    )
                    Button(
                        onClick = onEditDashboard,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(strings.reorderWidgetsLabel)
                    }
                }

                SettingGroup(
                    title = strings.contentSection,
                    summary = "${strings.newsSection}: ${if (newsEnabled) strings.onLabel else strings.offLabel} • ${strings.cryptoSection}: ${if (cryptoEnabled) strings.onLabel else strings.offLabel}",
                    expanded = expandedSettingsSection == "content",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "content") "" else "content" },
                ) {
                    if (cryptoEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))
                        SettingLabel(label = if(appLanguage == "IT") "IMPOSTAZIONI CRYPTO" else "CRYPTO SETTINGS", horizontalPadding = 0.dp)
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = if(appLanguage == "IT") "Valuta" else "Currency", color = TextSecondary, fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("EUR" to "EUR (€)", "USD" to "USD ($)").forEach { (code, label) ->
                                val isSelected = cryptoCurrency.equals(code, true)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                        .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                        .clickable { scope.launch { appSettings.setCryptoCurrency(code) } }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = if(appLanguage == "IT") "Coin visibili (Seleziona 1-6)" else "Visible Coins (Select 1-6)", color = TextSecondary, fontSize = 11.sp)
                        
                        val allCoins = CryptoLogic.SUPPORTED_COINS
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            allCoins.chunked(3).forEach { rowCoins ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rowCoins.forEach { coin ->
                                        val isSelected = cryptoCoins.contains(coin.symbol)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) AccentBlue.copy(alpha = 0.25f) else SurfaceBg)
                                                .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val mutable = cryptoCoins.toMutableSet()
                                                    if (isSelected) {
                                                        if (mutable.size > 1) {
                                                            mutable.remove(coin.symbol)
                                                            scope.launch { appSettings.setCryptoCoins(mutable) }
                                                        }
                                                    } else {
                                                        if (mutable.size < 6) {
                                                            mutable.add(coin.symbol)
                                                            scope.launch { appSettings.setCryptoCoins(mutable) }
                                                        }
                                                    }
                                                }
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = coin.symbol,
                                                color = if (isSelected) AccentBlue else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = strings.cryptoRefreshLabel, color = TextSecondary, fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 15, 30, 60).forEach { minutes ->
                                val isSelected = cryptoRefreshMinutes == minutes
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                        .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                        .clickable { scope.launch { appSettings.setCryptoRefreshMinutes(minutes) } }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(text = "${minutes}m", color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        SettingSwitch(
                            label = strings.cryptoShow24hLabel,
                            checked = cryptoShow24h,
                            onCheckedChange = { scope.launch { appSettings.setCryptoShow24hChange(it) } },
                            horizontalPadding = 0.dp,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (weatherEnabled) {
                        SettingLabel(label = strings.weatherEnabledLabel.uppercase(), horizontalPadding = 0.dp)
                        SettingSwitch(
                            label = strings.gpsLabel,
                            checked = weatherUseGps && hasCoarseLocationPermission,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    hasCoarseLocationPermission = granted
                                    if (granted) {
                                        scope.launch { appSettings.setWeatherUseGps(true) }
                                    } else {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    }
                                } else {
                                    scope.launch { appSettings.setWeatherUseGps(false) }
                                }
                            },
                            horizontalPadding = 0.dp
                        )
                        
                        if (!weatherUseGps) {
                            var localCityQuery by remember { mutableStateOf(currentCity) }
                            OutlinedTextField(
                                value = localCityQuery, 
                                onValueChange = { 
                                    localCityQuery = it
                                    cityQuery = it 
                                }, 
                                placeholder = { Text(strings.weatherSearchPlaceholder, color = TextSecondary, fontSize = 12.sp) }, 
                                label = { Text(strings.weatherCurrentCity.format(currentCity), fontSize = 11.sp) },
                                singleLine = true, 
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = AccentBlue, unfocusedBorderColor = DividerColor, cursorColor = AccentBlue), 
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                            searchResults.forEach { loc ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp)).background(SurfaceBg).clickable { scope.launch { appSettings.setWeatherLocation(loc.latitude, loc.longitude, loc.cityName); cityQuery = ""; searchResults.clear() } }.padding(8.dp)) {
                                    Text("•", color = AccentBlue, fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)); Text(text = loc.cityName, color = TextPrimary, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                    
                    if (countdownEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingLabel(label = if(appLanguage == "IT") "CONFIGURA COUNTDOWN" else "COUNTDOWN CONFIG", horizontalPadding = 0.dp)
                        val cDate by appSettings.countdownDate.collectAsStateWithLifecycle(initialValue = "2026-12-25")
                        val cLabel by appSettings.countdownLabel.collectAsStateWithLifecycle(initialValue = "Christmas")
                        var tempDate by remember { mutableStateOf(cDate) }
                        var tempLabel by remember { mutableStateOf(cLabel) }
                        
                        OutlinedTextField(
                            value = tempLabel,
                            onValueChange = { tempLabel = it },
                            label = { Text("Label", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = AccentBlue)
                        )
                        OutlinedTextField(
                            value = tempDate,
                            onValueChange = { tempDate = it },
                            label = { Text("Date (YYYY-MM-DD)", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedBorderColor = AccentBlue)
                        )
                        Button(
                            onClick = { scope.launch { appSettings.setCountdownTarget(tempDate, tempLabel) } },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("SAVE TARGET", fontSize = 11.sp)
                        }
                    }

                    if (worldClockEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingLabel(label = strings.worldClockLabel.uppercase(), horizontalPadding = 0.dp)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val allTimeZones = listOf(
                                "Pacific/Midway", "Pacific/Honolulu", "America/Anchorage", "America/Los_Angeles",
                                "America/Denver", "America/Chicago", "America/New_York", "America/Halifax",
                                "America/Sao_Paulo", "Atlantic/South_Georgia", "Atlantic/Azores", "Europe/London",
                                "Europe/Rome", "Africa/Cairo", "Europe/Moscow", "Asia/Dubai",
                                "Asia/Karachi", "Asia/Dhaka", "Asia/Bangkok", "Asia/Singapore",
                                "Asia/Tokyo", "Australia/Sydney", "Pacific/Guadalcanal", "Pacific/Auckland"
                            )
                            allTimeZones.forEach { tz ->
                                val isSelected = tz in worldClockCities
                                val cityName = tz.substringAfterLast('/').replace('_', ' ')
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                        .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(6.dp))
                                        .clickable { 
                                            scope.launch { 
                                                val current = worldClockCities.toMutableSet()
                                                if (isSelected) current.remove(tz) else current.add(tz)
                                                appSettings.setWorldClockCities(current)
                                            } 
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(text = cityName, color = if (isSelected) AccentBlue else TextPrimary, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = DividerColor.copy(alpha = 0.5f), thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    SettingSwitch(label = strings.batteryEnabledLabel, checked = batteryEnabled, onCheckedChange = { scope.launch { appSettings.setBatteryEnabled(it) } }, horizontalPadding = 0.dp)
                    SettingSwitch(label = strings.newsEnabledLabel, checked = newsEnabled, onCheckedChange = { scope.launch { appSettings.setNewsEnabled(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)
                    if (newsEnabled) {
                        SettingLabel(label = strings.tickerSpeedLabel, horizontalPadding = 0.dp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                TickerSpeed.SLOW to strings.tickerSpeedSlow,
                                TickerSpeed.NORMAL to strings.tickerSpeedNormal,
                                TickerSpeed.FAST to strings.tickerSpeedFast,
                            ).forEach { (speed, label) ->
                                val isSelected = tickerSpeed == speed
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                        .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                        .clickable {
                                            scope.launch {
                                                appSettings.setNewsTickerSpeed(speed.id)
                                                appSettings.markCustomized()
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                        TextButton(onClick = onNewsRefresh) {
                            Text(strings.newsRefreshButton, color = AccentBlue, fontSize = 12.sp)
                        }
                    }
                }

                // ─── 4. DISPLAY OPTIONS ───
                SettingGroup(
                    title = strings.screenSection,
                    summary = when {
                        redNightModeEnabled -> strings.redNightModeLabel
                        powerSaverEnabled -> strings.powerSaverLabel
                        else -> strings.displayDensityLabel + ": " + displayDensityRaw.lowercase()
                    },
                    expanded = expandedSettingsSection == "screen",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "screen") "" else "screen" },
                ) {
                    SettingLabel(label = strings.displayDensityLabel, horizontalPadding = 0.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            DisplayDensity.COMPACT.id to strings.densityCompact,
                            DisplayDensity.COMFORTABLE.id to strings.densityComfortable,
                            DisplayDensity.LARGE.id to strings.densityLarge,
                        ).forEach { (id, label) ->
                            val isSelected = displayDensityRaw == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                    .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                    .clickable { scope.launch { appSettings.setDisplayDensity(id); appSettings.markCustomized() } }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (screenBrightness < 0f) "${strings.brightnessLabel}: ${strings.brightnessAuto}" else "${strings.brightnessLabel}: ${(screenBrightness * 100).roundToInt()}%",
                            color = TextSecondary,
                            fontSize = 12.sp,
                        )
                        TextButton(onClick = { scope.launch { appSettings.setScreenBrightness(-1f); appSettings.markCustomized() } }) {
                            Text(strings.brightnessAuto, color = AccentBlue, fontSize = 11.sp)
                        }
                    }
                    Slider(
                        value = if (screenBrightness < 0f) 0.55f else screenBrightness.coerceIn(0.05f, 1.0f),
                        onValueChange = { scope.launch { appSettings.setScreenBrightness(it); appSettings.markCustomized() } },
                        valueRange = 0.05f..1.0f,
                    )
                    SettingSwitch(label = strings.gestureBrightnessLabel, checked = gestureBrightnessEnabled, onCheckedChange = { scope.launch { appSettings.setGestureBrightnessEnabled(it) } }, horizontalPadding = 0.dp)

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingLabel(label = strings.keepAwakeLabel, horizontalPadding = 0.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            KeepAwakeMode.OFF.id to strings.keepAwakeOff,
                            KeepAwakeMode.WHILE_CHARGING.id to strings.keepAwakeCharging,
                            KeepAwakeMode.ALWAYS.id to strings.keepAwakeAlways,
                        ).forEach { (id, label) ->
                            val isSelected = keepAwakeModeRaw == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                    .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                    .clickable { scope.launch { appSettings.setKeepAwakeMode(id); appSettings.markCustomized() } }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SettingSwitch(label = strings.redNightModeLabel, checked = redNightModeEnabled, onCheckedChange = { scope.launch { appSettings.setRedNightModeEnabled(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)
                    SettingSwitch(label = strings.redNightWithScheduleLabel, checked = redNightWithSchedule, onCheckedChange = { scope.launch { appSettings.setRedNightWithSchedule(it) } }, horizontalPadding = 0.dp)
                    SettingSwitch(label = strings.powerSaverLabel, checked = powerSaverEnabled, onCheckedChange = { scope.launch { appSettings.setPowerSaverEnabled(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)

                    SettingSwitch(label = strings.dimScheduleLabel, checked = nightShiftEnabled, onCheckedChange = { scope.launch { appSettings.setNightShiftEnabled(it); appSettings.markCustomized() } }, horizontalPadding = 0.dp)
                    if (nightShiftEnabled) {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.nightStartLabel, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Slider(value = nightStart.toFloat(), onValueChange = { scope.launch { appSettings.setNightModeStart(it.toInt()) } }, valueRange = 0f..23f, steps = 22, modifier = Modifier.weight(2f))
                                Text("$nightStart:00", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.nightEndLabel, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Slider(value = nightEnd.toFloat(), onValueChange = { scope.launch { appSettings.setNightModeEnd(it.toInt()) } }, valueRange = 0f..23f, steps = 22, modifier = Modifier.weight(2f))
                                Text("$nightEnd:00", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.nightBrightnessLabel, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Slider(value = nightBrightness, onValueChange = { scope.launch { appSettings.setNightModeBrightness(it) } }, valueRange = 0.05f..0.8f, modifier = Modifier.weight(2f))
                            }
                        }
                    }

                    SettingSwitch(label = strings.idleDimLabel, checked = idleDimEnabled, onCheckedChange = { scope.launch { appSettings.setIdleDimEnabled(it) } }, horizontalPadding = 0.dp)
                    if (idleDimEnabled) {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 5).forEach { mins ->
                                val isSelected = idleDimMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                        .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                        .clickable { scope.launch { appSettings.setIdleDimMinutes(mins) } }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(strings.idleDimMinutesLabel.format(mins), color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    SettingSwitch(label = strings.sleepScheduleLabel, checked = sleepScheduleEnabled, onCheckedChange = { scope.launch { appSettings.setSleepScheduleEnabled(it) } }, horizontalPadding = 0.dp)
                    if (sleepScheduleEnabled) {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.sleepStartLabel, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Slider(value = sleepStartHour.toFloat(), onValueChange = { scope.launch { appSettings.setSleepStartHour(it.toInt()) } }, valueRange = 0f..23f, steps = 22, modifier = Modifier.weight(2f))
                                Text("$sleepStartHour:00", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.sleepEndLabel, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Slider(value = sleepEndHour.toFloat(), onValueChange = { scope.launch { appSettings.setSleepEndHour(it.toInt()) } }, valueRange = 0f..23f, steps = 22, modifier = Modifier.weight(2f))
                                Text("$sleepEndHour:00", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                            }
                            SettingSwitch(label = strings.allowScreenOffInSleepLabel, checked = allowScreenOffInSleep, onCheckedChange = { scope.launch { appSettings.setAllowScreenOffInSleep(it) } }, horizontalPadding = 0.dp)
                        }
                    }

                    SettingSwitch(label = strings.antiBurnInLabel, checked = antiBurnInEnabled, onCheckedChange = { scope.launch { appSettings.setAntiBurnInEnabled(it) } }, horizontalPadding = 0.dp)
                    SettingSwitch(label = strings.sunriseModeLabel, checked = sunriseModeEnabled, onCheckedChange = { scope.launch { appSettings.setSunriseModeEnabled(it) } }, horizontalPadding = 0.dp)
                }

                SettingGroup(
                    title = strings.advancedSection,
                    summary = strings.autostartSection,
                    expanded = expandedSettingsSection == "advanced",
                    onToggle = { expandedSettingsSection = if (expandedSettingsSection == "advanced") "" else "advanced" },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentBlue.copy(alpha = 0.15f))
                            .border(1.dp, AccentBlue.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable { showAutostartGuide = true }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = strings.autostartGuideButton.uppercase(), color = AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.autostartLimitNote,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    SettingLabel(label = strings.autostartOnChargeSceneLabel, horizontalPadding = 0.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val chargeChoices = listOf(
                            "NONE" to strings.autostartChargeNone,
                            DashboardScene.MORNING.id to strings.sceneMorning,
                            DashboardScene.NIGHT.id to strings.sceneNight,
                        )
                        chargeChoices.forEach { (id, label) ->
                            val isSelected = chargeDockScene == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg)
                                    .border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp))
                                    .clickable { scope.launch { appSettings.setChargeDockScene(id) } }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) AccentBlue else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }

                    if (clockType == "BINARY") {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = DividerColor.copy(alpha = 0.5f), thickness = 0.5.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = strings.binarySettingsLabel.uppercase(), color = AccentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("BINARY" to (if(appLanguage == "IT") "Binario" else "Binary"), "BCD" to "BCD").forEach { (code, label) ->
                                val isSelected = binaryMode == code
                                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg).border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp)).clickable { scope.launch { appSettings.setBinaryClockMode(code) } }.padding(8.dp), contentAlignment = Alignment.Center) {
                                    Text(text = label, color = if (isSelected) AccentBlue else TextSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = versionLabel,
                        color = TextSecondary.copy(alpha = 0.5f),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    SceneConfirmationDialog(
        pendingScene = pendingSceneConfirm,
        strings = strings,
        onConfirm = { scene ->
            pendingSceneConfirm = null
            scope.launch { appSettings.applyScenePreset(scene) }
        },
        onDismiss = { pendingSceneConfirm = null },
    )

    if (showAutostartGuide) {
        AlertDialog(
            onDismissRequest = { showAutostartGuide = false },
            containerColor = PanelBg,
            title = {
                Text(strings.autostartOnboardingTitle, color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(strings.autostartOnboardingSteps, color = TextPrimary.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 19.sp)
            },
            confirmButton = {
                Button(onClick = {
                    showAutostartGuide = false
                    try {
                        context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS))
                    } catch (_: Exception) {}
                }) {
                    Text(strings.openDreamSettings)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAutostartGuide = false }) {
                    Text(strings.close, color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun WidgetManagerList(
    currentOrder: List<String>,
    onToggle: (String, Boolean) -> Unit,
    states: Map<String, Boolean>,
    appLanguage: String
) {
    val widgetNames = mapOf(
        "WORLD_CLOCK" to (if (appLanguage == "IT") "Orologio Mondiale" else "World Clock"),
        "STATS" to (if (appLanguage == "IT") "Statistiche Sistema" else "System Stats"),
        "WEATHER" to (if (appLanguage == "IT") "Meteo" else "Weather"),
        "CALENDAR" to (if (appLanguage == "IT") "Calendario" else "Calendar"),
        "MEDIA" to (if (appLanguage == "IT") "Media Player" else "Media Player"),
        "TIMER" to (if (appLanguage == "IT") "Timer / Pomodoro" else "Timer / Pomodoro"),
        "INSPIRATION" to (if (appLanguage == "IT") "Citazione del Giorno" else "Quote of the Day"),
        "DISCOVERY" to (if (appLanguage == "IT") "Discovery" else "Discovery"),
        "ON_THIS_DAY" to (if (appLanguage == "IT") "Accadde Oggi" else "On This Day"),
        "VISUAL_NEWS" to (if (appLanguage == "IT") "News Visive" else "Visual News"),
        "COUNTDOWN" to (if (appLanguage == "IT") "Countdown Evento" else "Event Countdown"),
        "RADIO" to (if (appLanguage == "IT") "Web Radio" else "Web Radio"),
        "LYRICS" to (if (appLanguage == "IT") "Testi Spotify" else "Spotify Lyrics")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        currentOrder.forEach { id ->
            val isEnabled = states[id] ?: false
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isEnabled) SurfaceBg else SurfaceBg.copy(alpha = 0.4f))
                    .border(1.dp, if (isEnabled) DividerColor else DividerColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Toggle Switch
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { onToggle(id, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AccentBlue,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = DividerColor
                    ),
                    modifier = Modifier.scale(0.6f)
                )
                
                // 2. Label
                Text(
                    text = widgetNames[id] ?: id,
                    color = if (isEnabled) TextPrimary else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (isEnabled) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                )
                

            }
        }
    }
}

@Composable
private fun SettingGroup(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceBg.copy(alpha = 0.4f))
            .border(1.dp, DividerColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = AccentBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (summary.isNotBlank()) {
                    Text(summary, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
                }
            }
            Text(if (expanded) "⌃" else "⌄", color = AccentBlue, fontSize = 20.sp)
        }
        AnimatedVisibility(visible = expanded) {
            Column(content = content)
        }
    }
}

@Composable
private fun AtmosphereGallery(selected: String, onSelect: (String) -> Unit, horizontalPadding: androidx.compose.ui.unit.Dp = 20.dp) {
    val atmospheres = Atmosphere.entries
    Column(modifier = Modifier.padding(horizontal = horizontalPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        atmospheres.asSequence().chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { atm ->
                    val isSelected = selected == atm.name
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(atm.colors))
                            .border(if (isSelected) 2.dp else 0.dp, Color.White, RoundedCornerShape(10.dp))
                            .clickable { onSelect(atm.name) }
                            .padding(6.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            text = atm.displayName.uppercase(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingLabel(label: String, horizontalPadding: androidx.compose.ui.unit.Dp = 20.dp) {
    Text(text = label, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 4.dp))
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, horizontalPadding: androidx.compose.ui.unit.Dp = 20.dp) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentBlue, uncheckedThumbColor = TextSecondary, uncheckedTrackColor = DividerColor), modifier = Modifier.scale(0.7f))
    }
}

@Composable
private fun ColorPicker(colors: List<Pair<String, Color>>, selectedColor: Color, onColorSelected: (Color) -> Unit, horizontalPadding: androidx.compose.ui.unit.Dp = 20.dp) {
    val rows = colors.chunked(8)
    Column(modifier = Modifier.padding(horizontal = horizontalPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowColors ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowColors.forEach { (_, color) ->
                    val isSelected = selectedColor.toArgb() == color.toArgb()
                    Box(modifier = Modifier.size(if (isSelected) 28.dp else 24.dp).clip(CircleShape).background(color).border(if (isSelected) 2.dp else 1.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.3f), CircleShape).clickable { onColorSelected(color) }, contentAlignment = Alignment.Center) {
                        if (isSelected) { Text("✓", color = if (color.luminance() > 0.5f) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NightPaletteSelector(selected: String, language: String, onSelect: (NightClockPalette) -> Unit) {
    NightClockPalette.entries.chunked(2).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { palette ->
                val chosen = palette.id == selected
                Row(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (chosen) AccentBlue.copy(alpha = 0.14f) else SurfaceBg)
                        .border(1.dp, if (chosen) AccentBlue else DividerColor, RoundedCornerShape(10.dp))
                        .clickable { onSelect(palette) }.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(palette.color))
                    Text(palette.label(language), color = if (chosen) AccentBlue else TextPrimary, fontSize = 10.sp, maxLines = 2)
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ClockTypeSelector(selected: String, language: String, onSelect: (String) -> Unit, horizontalPadding: androidx.compose.ui.unit.Dp = 20.dp) {
    val types = ClockType.entries
    val rows = types.chunked(3)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowTypes ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowTypes.forEach { clockType ->
                    val isSelected = selected == clockType.name
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else SurfaceBg).border(1.dp, if (isSelected) AccentBlue else DividerColor, RoundedCornerShape(8.dp)).clickable { onSelect(clockType.name) }.padding(vertical = 8.dp, horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        Text(text = clockType.label(language).uppercase(), color = if (isSelected) AccentBlue else TextPrimary, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    }
                }
            }
        }
    }
}
