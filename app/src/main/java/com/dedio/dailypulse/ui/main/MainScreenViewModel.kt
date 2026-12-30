package com.dedio.dailypulse.ui.main

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dedio.dailypulse.background.Atmosphere
import com.dedio.dailypulse.background.AuroraMotion
import com.dedio.dailypulse.settings.AppSettings
import com.dedio.dailypulse.settings.DashboardScene
import com.dedio.dailypulse.settings.DisplayDensity
import com.dedio.dailypulse.settings.KeepAwakeMode
import com.dedio.dailypulse.news.TickerSpeed
import com.dedio.dailypulse.photos.PhotoSlideshowLogic
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.Calendar
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * Pure, unit-testable helper determining whether [hour] falls inside the night-mode window.
 *
 * - Normalizes hours into `0..23` by coercing out-of-range persisted values.
 * - If `start == end`, the window is considered empty/disabled (`false`).
 * - Supports both same-day windows (`start < end`, e.g. `8..18`) and overnight windows
 *   crossing midnight (`start > end`, e.g. `22..7`).
 * - Interval is half-open: `[start, end)`.
 */
internal fun isHourInNightRange(hour: Int, startHour: Int, endHour: Int): Boolean {
    val normalizedHour = hour.coerceIn(0, 23)
    val start = startHour.coerceIn(0, 23)
    val end = endHour.coerceIn(0, 23)
    return when {
        start == end -> false
        start < end -> normalizedHour in start until end
        else -> normalizedHour >= start || normalizedHour < end
    }
}

/**
 * Computes milliseconds remaining until the start of the next wall-clock minute.
 */
internal fun millisUntilNextMinute(nowMillis: Long): Long {
    val remainder = nowMillis.mod(60_000L)
    return (60_000L - remainder).coerceAtLeast(1L)
}

/**
 * Emits the current hour of day immediately, then ticks at the start of each minute
 * (emitting only when the hour actually changes).
 */
internal fun currentHourFlow(
    clockMillis: () -> Long = { System.currentTimeMillis() },
    hourProvider: (Long) -> Int = { millis ->
        Calendar.getInstance().apply { timeInMillis = millis }[Calendar.HOUR_OF_DAY]
    },
    delayFn: suspend (Long) -> Unit = { delay(it.milliseconds) },
): Flow<Int> = flow {
    while (true) {
        val now = clockMillis()
        emit(hourProvider(now))
        delayFn(millisUntilNextMinute(now))
    }
}.distinctUntilChanged()

/**
 * Deterministic 2D pixel-shift pattern for OLED/LCD anti burn-in protection.
 * Traverses a 5x5 grid in [-maxShiftPx..maxShiftPx] so wear is distributed evenly.
 */
internal fun nextBurnInOffset(step: Int, maxShiftPx: Int = 6): Offset {
    if (maxShiftPx <= 0) return Offset.Zero
    val coords = listOf(-2, -1, 0, 1, 2)
    val index = step.mod(25)
    val xStep = coords[(index * 7) % 5]
    val yStep = coords[((index / 5) + (index * 3)) % 5]
    val unit = maxShiftPx / 2f
    return Offset(x = xStep * unit, y = yStep * unit)
}

/**
 * Determines whether FLAG_KEEP_SCREEN_ON should be held given user mode, charging state,
 * and whether the device is currently inside a sleep window that allows screen off.
 */
internal fun shouldKeepScreenAwake(
    mode: KeepAwakeMode,
    isCharging: Boolean,
    isSleepActive: Boolean,
    allowScreenOffInSleep: Boolean,
): Boolean {
    if (isSleepActive && allowScreenOffInSleep) return false
    return when (mode) {
        KeepAwakeMode.OFF -> false
        KeepAwakeMode.WHILE_CHARGING -> isCharging
        KeepAwakeMode.ALWAYS -> true
    }
}

class MainScreenViewModel(
    application: Application,
    private val appSettings: AppSettings,
) : AndroidViewModel(application) {

    private val context: Context get() = getApplication()

    // --- Settings StateFlows ---
    val atmosphereName = appSettings.atmosphereName.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "DEEP_SPACE")

    val atmosphere = atmosphereName.map(Atmosphere::fromId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Atmosphere.DEEP_SPACE)
    val auroraMotion = appSettings.auroraMotion.map(AuroraMotion::fromId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuroraMotion.NORMAL)

    val clockTypeName = appSettings.clockType.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "FLIP")
    val clockColorLong = appSettings.clockColor.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0xFFEEEEEE)
    val clockNightPalette = appSettings.clockNightPalette.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "RED")
    val showSeconds = appSettings.showSeconds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = true)
    val neonModeEnabled = appSettings.neonModeEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val binaryModeName = appSettings.binaryClockMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "BINARY")

    val newsEnabled = appSettings.newsEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val newsRefreshMinutes = appSettings.newsRefreshMinutes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30)
    val newsSources = appSettings.newsSources.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val newsTickerSpeed = appSettings.newsTickerSpeed.map { TickerSpeed.fromId(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TickerSpeed.NORMAL)

    val weatherEnabled = appSettings.weatherEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val weatherLat = appSettings.weatherLatitude.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 41.9028)
    val weatherLon = appSettings.weatherLongitude.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 12.4964)
    val weatherCity = appSettings.weatherCity.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Roma")

    val batteryEnabled = appSettings.batteryEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val mediaEnabled = appSettings.mediaEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val calendarEnabled = appSettings.calendarEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val timerEnabled = appSettings.timerEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val dateFormat = appSettings.dateFormat.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "IT")
    val appLanguage = appSettings.appLanguage.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "IT")
    val antiBurnInEnabled = appSettings.antiBurnInEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val inspirationEnabled = appSettings.inspirationEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val discoveryEnabled = appSettings.discoveryEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val sunriseModeEnabled = appSettings.sunriseModeEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val worldClockEnabled = appSettings.worldClockEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val worldClockCities = appSettings.worldClockCities.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val statsEnabled = appSettings.statsEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val radioEnabled = appSettings.radioEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val lyricsEnabled = appSettings.lyricsEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val cryptoEnabled = appSettings.cryptoEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val widgetOrder = appSettings.widgetOrder.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings.DEFAULT_WIDGET_ORDER)

    val onThisDayEnabled = appSettings.onThisDayEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val visualNewsEnabled = appSettings.visualNewsEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val countdownEnabled = appSettings.countdownEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)
    val countdownDate = appSettings.countdownDate.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "2026-12-25")
    val countdownLabel = appSettings.countdownLabel.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Christmas")

    val nightModeStart = appSettings.nightModeStart.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 22)
    val nightModeEnd = appSettings.nightModeEnd.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 7)
    val nightBrightness = appSettings.nightModeBrightness.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.3f)

    // --- Scenes & Old-Device Screen Management ---
    val activeScene = appSettings.activeScene.map { DashboardScene.fromId(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardScene.CUSTOM)
    val hasCustomSnapshot = appSettings.customSnapshotJson.map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val displayDensity = appSettings.displayDensity.map { DisplayDensity.fromId(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DisplayDensity.COMFORTABLE)
    val screenBrightness = appSettings.screenBrightness
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -1f)
    val gestureBrightnessEnabled = appSettings.gestureBrightnessEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val redNightModeEnabled = appSettings.redNightModeEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val redNightWithSchedule = appSettings.redNightWithSchedule
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val powerSaverEnabled = appSettings.powerSaverEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val keepAwakeMode = appSettings.keepAwakeMode.map { KeepAwakeMode.fromId(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KeepAwakeMode.OFF)
    val idleDimEnabled = appSettings.idleDimEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val idleDimMinutes = appSettings.idleDimMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2)
    val sleepScheduleEnabled = appSettings.sleepScheduleEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val sleepStartHour = appSettings.sleepStartHour
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 23)
    val sleepEndHour = appSettings.sleepEndHour
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 6)
    val allowScreenOffInSleep = appSettings.allowScreenOffInSleep
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val chargeDockScene = appSettings.chargeDockScene
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "NONE")

    val photoSlideshowEnabled = appSettings.photoSlideshowEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val photoUris = appSettings.photoUris.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val photoTreeUri = appSettings.photoTreeUri.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val photoIntervalSeconds = appSettings.photoIntervalSeconds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30)
    val photoKenBurnsEnabled = appSettings.photoKenBurnsEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _validPhotoUris = MutableStateFlow<List<String>>(emptyList())
    val validPhotoUris: StateFlow<List<String>> = _validPhotoUris.asStateFlow()

    private val _blockedPhotoUris = MutableStateFlow<Set<String>>(emptySet())
    private val _photoRevokedNotice = MutableStateFlow(0)
    val photoRevokedNotice: StateFlow<Int> = _photoRevokedNotice.asStateFlow()

    enum class PhotoValidationState { IDLE, CHECKING, TIMED_OUT, CANCELLED }
    private val _photoValidationState = MutableStateFlow(PhotoValidationState.IDLE)
    val photoValidationState: StateFlow<PhotoValidationState> = _photoValidationState.asStateFlow()

    private val _lastValidPhotoUris = MutableStateFlow<List<String>>(emptyList())
    private val _validationGeneration = MutableStateFlow(0)

    data class PhotoStatus(
        val selectedCount: Int = 0,
        val validCount: Int = 0,
        val revokedCount: Int = 0,
    )

    private val _photoStatus = MutableStateFlow(PhotoStatus())
    val photoStatus: StateFlow<PhotoStatus> = _photoStatus.asStateFlow()

    data class ResolvedPhotoConfig(
        val isActive: Boolean,
        val validUris: List<String>,
        val intervalSeconds: Int,
        val kenBurnsActive: Boolean,
    )

    private data class PhotoBaseInputs(
        val enabled: Boolean,
        val validUris: List<String>,
        val redNight: Boolean,
        val powerSaver: Boolean,
        val intervalSeconds: Int,
    )

    fun dismissPhotoRevokedNotice() {
        _photoRevokedNotice.value = 0
    }

    fun clearLocalPhotos() {
        viewModelScope.launch {
            _blockedPhotoUris.value = emptySet()
            _validPhotoUris.value = emptyList()
            _lastValidPhotoUris.value = emptyList()
            _photoRevokedNotice.value = 0
            _photoValidationState.value = PhotoValidationState.IDLE
            appSettings.clearLocalPhotos()
        }
    }

    fun cancelPhotoValidation() {
        _validationGeneration.value += 1
        _photoValidationState.value = PhotoValidationState.CANCELLED
        _validPhotoUris.value = _lastValidPhotoUris.value
    }

    /** Removes a revoked or undecodable URI without crashing, whether picked or tree-derived. */
    fun handleFailedPhotoUri(badUri: String) {
        viewModelScope.launch {
            _blockedPhotoUris.update { it + badUri }
            _validPhotoUris.update { uris -> uris.filter { it != badUri } }
            val current = photoUris.value
            val sanitized = PhotoSlideshowLogic.sanitizeLocalUris(current)
            val updated = PhotoSlideshowLogic.removeUnavailableUris(current, listOf(badUri))
            if (updated.size != sanitized.size) {
                appSettings.setPhotoUris(updated)
            }
            _photoRevokedNotice.value = maxOf(_photoRevokedNotice.value, 1)
        }
    }

    // --- Burn-in Protection ---
    private val _burnInOffset = MutableStateFlow(Offset.Zero)
    val burnInOffset: StateFlow<Offset> = _burnInOffset.asStateFlow()

    // --- Night / Dim / Sleep Schedule Logic ---
    val isNightTime: StateFlow<Boolean> = combine(
        currentHourFlow(),
        nightModeStart,
        nightModeEnd,
    ) { hour, start, end ->
        isHourInNightRange(hour = hour, startHour = start, endHour = end)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val applyNightShift: StateFlow<Boolean> = combine(
        appSettings.nightShiftEnabled,
        isNightTime,
    ) { enabled, night ->
        enabled && night
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val isSleepScheduleActive: StateFlow<Boolean> = combine(
        sleepScheduleEnabled,
        currentHourFlow(),
        sleepStartHour,
        sleepEndHour,
    ) { enabled, hour, start, end ->
        enabled && isHourInNightRange(hour = hour, startHour = start, endHour = end)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val effectiveRedNightMode: StateFlow<Boolean> = combine(
        redNightModeEnabled,
        redNightWithSchedule,
        applyNightShift,
    ) { manualRed, withSchedule, dimActive ->
        manualRed || (withSchedule && dimActive)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val effectiveReducedAnimations: StateFlow<Boolean> = combine(
        powerSaverEnabled,
        effectiveRedNightMode,
    ) { powerSaver, redNight ->
        powerSaver || redNight
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val photoSlideshowConfig: StateFlow<ResolvedPhotoConfig> = combine(
        photoSlideshowEnabled,
        _validPhotoUris,
        effectiveRedNightMode,
        powerSaverEnabled,
        photoIntervalSeconds,
    ) { enabled, valid, redNight, powerSaver, interval ->
        PhotoBaseInputs(enabled, valid, redNight, powerSaver, interval)
    }.combine(photoKenBurnsEnabled) { base, kenBurns ->
        val effective = PhotoSlideshowLogic.resolveEffectiveConfig(
            enabled = base.enabled,
            availableUris = base.validUris,
            redNightMode = base.redNight,
            powerSaver = base.powerSaver,
            kenBurnsEnabled = kenBurns,
            intervalSeconds = base.intervalSeconds,
        )
        ResolvedPhotoConfig(
            isActive = effective.isActive,
            validUris = base.validUris,
            intervalSeconds = effective.intervalSeconds,
            kenBurnsActive = effective.kenBurnsActive,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResolvedPhotoConfig(false, emptyList(), 30, true))

    // --- Dynamic Location Tracking ---
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    init {
        // 1. Deterministic Burn-in Protection Loop (slower in Power Saver)
        viewModelScope.launch {
            combine(appSettings.antiBurnInEnabled, powerSaverEnabled) { enabled, saver ->
                enabled to saver
            }.collectLatest { (enabled, saver) ->
                if (enabled) {
                    var step = 0
                    val interval = if (saver) 2.minutes else 1.minutes
                    while (true) {
                        delay(interval)
                        step++
                        _burnInOffset.value = nextBurnInOffset(step)
                    }
                } else {
                    _burnInOffset.value = Offset.Zero
                }
            }
        }

        // 2. Periodic location refresh if coarse location is enabled and permitted
        viewModelScope.launch {
            while (true) {
                refreshLocationIfGpsEnabled()
                delay(60.minutes)
            }
        }

        // 3. Resolve valid local photos off the main thread with a bounded timeout and cancellation.
        viewModelScope.launch {
            combine(photoUris, photoTreeUri) { uris, tree -> uris to tree }.collectLatest { (uris, tree) ->
                val generation = _validationGeneration.value
                _photoValidationState.value = PhotoValidationState.CHECKING
                val res = try {
                    withTimeout(PhotoSlideshowLogic.VALIDATION_TIMEOUT_MS) {
                        withContext(Dispatchers.IO) {
                            val validationContext = currentCoroutineContext()
                            PhotoSlideshowLogic.resolveValidLocalPhotos(
                                context = context,
                                selectedUris = uris,
                                treeUri = tree,
                                shouldContinue = { validationContext.isActive && _validationGeneration.value == generation },
                            )
                        }
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.w(PhotoSlideshowLogic.TAG, "photo validation timed out after ${PhotoSlideshowLogic.VALIDATION_TIMEOUT_MS}ms")
                    _photoValidationState.value = PhotoValidationState.TIMED_OUT
                    _validPhotoUris.value = _lastValidPhotoUris.value
                    return@collectLatest
                }
                if (_validationGeneration.value != generation) return@collectLatest
                _photoValidationState.value = PhotoValidationState.IDLE
                val cleanValid = res.validUris.filter { it !in _blockedPhotoUris.value }
                val sanitizedSelected = PhotoSlideshowLogic.sanitizeLocalUris(uris)
                val prunedSelected = PhotoSlideshowLogic.removeUnavailableUris(uris, res.revokedUris)
                val treeRevoked = !tree.isNullOrBlank() && tree in res.revokedUris
                _photoStatus.value = PhotoStatus(
                    selectedCount = res.selectedCount,
                    validCount = cleanValid.size,
                    revokedCount = res.revokedCount,
                )
                _validPhotoUris.value = cleanValid
                _lastValidPhotoUris.value = cleanValid
                if (prunedSelected.size != sanitizedSelected.size || treeRevoked) {
                    if (prunedSelected.size != sanitizedSelected.size) {
                        appSettings.setPhotoUris(prunedSelected)
                    }
                    if (treeRevoked) {
                        appSettings.setPhotoTreeUri(null)
                    }
                    _photoRevokedNotice.value = maxOf(
                        _photoRevokedNotice.value,
                        res.revokedCount.coerceAtLeast(1),
                    )
                }
            }
        }
    }

    private fun refreshLocationIfGpsEnabled() {
        viewModelScope.launch {
            val useGps = appSettings.weatherUseGps.firstOrNull() ?: false
            if (!useGps) return@launch

            val hasCoarsePermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasCoarsePermission) return@launch

            try {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        location?.let {
                            updateLocationSettings(it.latitude, it.longitude)
                        }
                    }
            } catch (_: SecurityException) {
                // Permission revoked between check and call
            } catch (_: Exception) {
                // Silently ignore location errors
            }
        }
    }

    private fun updateLocationSettings(lat: Double, lon: Double) {
        viewModelScope.launch {
            // Reverse geocode to get city name
            val geocoder = Geocoder(context, java.util.Locale.getDefault())
            val addresses = try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)
            } catch (_: Exception) {
                null
            }

            val cityName = addresses?.firstOrNull()?.let { address ->
                address.locality ?: address.subAdminArea ?: address.adminArea ?: "Unknown"
            } ?: "Unknown"

            // Only update if significantly changed or city name updated
            val currentCity = appSettings.weatherCity.firstOrNull()
            if ((cityName != "Unknown") && (cityName != currentCity)) {
                appSettings.setWeatherLocation(lat, lon, cityName)
            }
        }
    }

    fun setClockType(type: String) {
        viewModelScope.launch { appSettings.setClockType(type) }
    }

    fun setWidgetOrder(order: List<String>) {
        viewModelScope.launch {
            appSettings.setWidgetOrder(AppSettings.mergeWidgetOrder(order.joinToString(",")))
            appSettings.markCustomized()
        }
    }

    fun applyScene(scene: DashboardScene) {
        viewModelScope.launch { appSettings.applyScenePreset(scene) }
    }

    fun restoreCustomScene() {
        viewModelScope.launch { appSettings.restoreCustomSnapshot() }
    }

    fun setScreenBrightness(brightness: Float) {
        viewModelScope.launch { appSettings.setScreenBrightness(brightness) }
    }

    fun setRedNightMode(enabled: Boolean) {
        viewModelScope.launch { appSettings.setRedNightModeEnabled(enabled) }
    }

    fun setPowerSaver(enabled: Boolean) {
        viewModelScope.launch { appSettings.setPowerSaverEnabled(enabled) }
    }

    fun setKeepAwakeMode(mode: KeepAwakeMode) {
        viewModelScope.launch { appSettings.setKeepAwakeMode(mode.id) }
    }
}
