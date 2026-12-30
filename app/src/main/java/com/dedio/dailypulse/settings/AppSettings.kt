package com.dedio.dailypulse.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.dedio.dailypulse.background.AuroraMotion
import com.dedio.dailypulse.background.Atmosphere
import com.dedio.dailypulse.crypto.CryptoCurrency
import com.dedio.dailypulse.crypto.CryptoLogic
import com.dedio.dailypulse.news.TickerSpeed
import com.dedio.dailypulse.photos.PhotoSlideshowLogic
import com.dedio.dailypulse.clock.NightClockPalette
import com.dedio.dailypulse.radio.RadioConfig
import com.dedio.dailypulse.radio.RadioStation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "daily_pulse_settings")

class AppSettings(private val context: Context) {

    companion object {
        val CLOCK_TYPE = stringPreferencesKey("clock_type")
        val CLOCK_COLOR = longPreferencesKey("clock_color")
        val CLOCK_NIGHT_PALETTE = stringPreferencesKey("clock_night_palette")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val BINARY_CLOCK_MODE = stringPreferencesKey("binary_clock_mode")

        val WEATHER_ENABLED = booleanPreferencesKey("weather_enabled")
        val WEATHER_LATITUDE = doublePreferencesKey("weather_latitude")
        val WEATHER_LONGITUDE = doublePreferencesKey("weather_longitude")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_USE_GPS = booleanPreferencesKey("weather_use_gps")

        val NEWS_ENABLED = booleanPreferencesKey("news_enabled")
        val NEWS_REFRESH_MINUTES = intPreferencesKey("news_refresh_minutes")
        val NEWS_SOURCES_SET = stringSetPreferencesKey("news_sources_set")

        val BATTERY_ENABLED = booleanPreferencesKey("battery_enabled")
        val MEDIA_ENABLED = booleanPreferencesKey("media_enabled")
        val CALENDAR_ENABLED = booleanPreferencesKey("calendar_enabled")
        val TIMER_ENABLED = booleanPreferencesKey("timer_enabled")

        val ATMOSPHERE_NAME = stringPreferencesKey("atmosphere_name")
        val AURORA_MOTION = stringPreferencesKey("aurora_motion")

        val DATE_FORMAT = stringPreferencesKey("date_format")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val NIGHT_SHIFT_ENABLED = booleanPreferencesKey("night_shift_enabled")
        val ANTI_BURN_IN_ENABLED = booleanPreferencesKey("anti_burn_in_enabled")
        
        val INSPIRATION_ENABLED = booleanPreferencesKey("inspiration_enabled")
        val DISCOVERY_ENABLED = booleanPreferencesKey("discovery_enabled")
        val SUNRISE_MODE_ENABLED = booleanPreferencesKey("sunrise_mode_enabled")
        val NEON_MODE_ENABLED = booleanPreferencesKey("neon_mode_enabled")
        
        val NIGHT_MODE_START = intPreferencesKey("night_mode_start")
        val NIGHT_MODE_END = intPreferencesKey("night_mode_end")
        val NIGHT_MODE_BRIGHTNESS = floatPreferencesKey("night_mode_brightness")

        val APP_ORIENTATION = stringPreferencesKey("app_orientation")

        val LAST_WEATHER_JSON = stringPreferencesKey("last_weather_json")

        // Dynamic Quotes
        val LAST_QUOTE_TEXT = stringPreferencesKey("last_quote_text")
        val LAST_QUOTE_AUTHOR = stringPreferencesKey("last_quote_author")
        val LAST_QUOTE_LANG = stringPreferencesKey("last_quote_lang")
        val LAST_QUOTE_DATE = stringPreferencesKey("last_quote_date")

        val WORLD_CLOCK_ENABLED = booleanPreferencesKey("world_clock_enabled")
        val WORLD_CLOCK_CITIES = stringSetPreferencesKey("world_clock_cities")
        
        val STATS_ENABLED = booleanPreferencesKey("stats_enabled")
        val WIDGET_ORDER = stringPreferencesKey("widget_order")

        val ON_THIS_DAY_ENABLED = booleanPreferencesKey("on_this_day_enabled")
        val VISUAL_NEWS_ENABLED = booleanPreferencesKey("visual_news_enabled")
        val COUNTDOWN_ENABLED = booleanPreferencesKey("countdown_enabled")
        val COUNTDOWN_DATE = stringPreferencesKey("countdown_date")
        val COUNTDOWN_LABEL = stringPreferencesKey("countdown_label")

        // Legacy preference keys kept documented for backwards compatibility with existing installs:
        // "market_ticker_enabled", "market_ticker_symbols" (widget removed — simulated data)

        val RADIO_ENABLED = booleanPreferencesKey("radio_enabled")
        val RADIO_CUSTOM_STATIONS_JSON = stringPreferencesKey("radio_custom_stations_json")
        val RADIO_LAST_STATION_ID = stringPreferencesKey("radio_last_station_id")
        val RADIO_FAVORITE_STATION_IDS = stringSetPreferencesKey("radio_favorite_station_ids")
        val LYRICS_ENABLED = booleanPreferencesKey("lyrics_enabled")

        // Wave: Old-device reliability (scenes, screen management, honest cache)
        val ACTIVE_SCENE = stringPreferencesKey("active_scene")
        val CUSTOM_SNAPSHOT_JSON = stringPreferencesKey("custom_snapshot_json")
        val DISPLAY_DENSITY = stringPreferencesKey("display_density")
        val SCREEN_BRIGHTNESS = floatPreferencesKey("screen_brightness")
        val GESTURE_BRIGHTNESS_ENABLED = booleanPreferencesKey("gesture_brightness_enabled")
        val RED_NIGHT_MODE_ENABLED = booleanPreferencesKey("red_night_mode_enabled")
        val RED_NIGHT_WITH_SCHEDULE = booleanPreferencesKey("red_night_with_schedule")
        val POWER_SAVER_ENABLED = booleanPreferencesKey("power_saver_enabled")
        val KEEP_AWAKE_MODE = stringPreferencesKey("keep_awake_mode")
        val IDLE_DIM_ENABLED = booleanPreferencesKey("idle_dim_enabled")
        val IDLE_DIM_MINUTES = intPreferencesKey("idle_dim_minutes")
        val SLEEP_SCHEDULE_ENABLED = booleanPreferencesKey("sleep_schedule_enabled")
        val SLEEP_START_HOUR = intPreferencesKey("sleep_start_hour")
        val SLEEP_END_HOUR = intPreferencesKey("sleep_end_hour")
        val ALLOW_SCREEN_OFF_IN_SLEEP = booleanPreferencesKey("allow_screen_off_in_sleep")
        val CHARGE_DOCK_SCENE = stringPreferencesKey("charge_dock_scene")

        val LAST_WEATHER_UPDATED_AT = longPreferencesKey("last_weather_updated_at")
        val LAST_WEATHER_CITY_KEY = stringPreferencesKey("last_weather_city_key")
        val LAST_NEWS_JSON = stringPreferencesKey("last_news_json")
        val LAST_NEWS_UPDATED_AT = longPreferencesKey("last_news_updated_at")
        val LAST_VISUAL_NEWS_JSON = stringPreferencesKey("last_visual_news_json")
        val LAST_VISUAL_NEWS_UPDATED_AT = longPreferencesKey("last_visual_news_updated_at")

        // Wave Fase B: Ticker Speed, Local Photo Slideshow, Real Crypto
        val NEWS_TICKER_SPEED = stringPreferencesKey("news_ticker_speed")

        val PHOTO_SLIDESHOW_ENABLED = booleanPreferencesKey("photo_slideshow_enabled")
        val PHOTO_URIS_JSON = stringPreferencesKey("photo_uris_json")
        val PHOTO_TREE_URI = stringPreferencesKey("photo_tree_uri")
        val PHOTO_INTERVAL_SECONDS = intPreferencesKey("photo_interval_seconds")
        val PHOTO_KEN_BURNS_ENABLED = booleanPreferencesKey("photo_ken_burns_enabled")

        val CRYPTO_ENABLED = booleanPreferencesKey("crypto_enabled")
        val CRYPTO_COINS = stringSetPreferencesKey("crypto_coins")
        val CRYPTO_CURRENCY = stringPreferencesKey("crypto_currency")
        val CRYPTO_SHOW_24H_CHANGE = booleanPreferencesKey("crypto_show_24h_change")
        val CRYPTO_REFRESH_MINUTES = intPreferencesKey("crypto_refresh_minutes")
        val LAST_CRYPTO_JSON = stringPreferencesKey("last_crypto_json")
        val LAST_CRYPTO_UPDATED_AT = longPreferencesKey("last_crypto_updated_at")
        val LAST_CRYPTO_QUERY_KEY = stringPreferencesKey("last_crypto_query_key")

        val DEFAULT_WIDGET_ORDER: List<String> = listOf(
            "WORLD_CLOCK", "STATS", "WEATHER", "CALENDAR", "CRYPTO", "MEDIA", "TIMER",
            "INSPIRATION", "DISCOVERY", "ON_THIS_DAY", "VISUAL_NEWS",
            "COUNTDOWN", "RADIO", "LYRICS"
        )

        /**
         * Normalizes a persisted widget order string across app updates:
         * drops unknown/removed widget IDs (such as legacy "MARKET"), removes
         * duplicates/blanks, preserves user ordering, and appends missing defaults.
         */
        fun mergeWidgetOrder(
            savedOrderRaw: String?,
            defaults: List<String> = DEFAULT_WIDGET_ORDER
        ): List<String> {
            val allowed = defaults.toSet()
            val saved = savedOrderRaw
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it in allowed }
                ?: emptyList()
            val merged = LinkedHashSet<String>(defaults.size)
            merged.addAll(saved)
            merged.addAll(defaults)
            return merged.toList()
        }

        fun normalizeCryptoRefreshMinutes(minutes: Int): Int = minutes.coerceIn(5, 60)

        fun moveWidgetInOrder(
            order: List<String>,
            widgetId: String,
            direction: Int,
            defaults: List<String> = DEFAULT_WIDGET_ORDER,
        ): List<String> {
            val merged = mergeWidgetOrder(order.joinToString(","), defaults)
            val from = merged.indexOf(widgetId)
            if (from < 0) return merged
            val to = (from + direction.coerceIn(-1, 1)).coerceIn(0, merged.lastIndex)
            if (from == to) return merged
            return merged.toMutableList().apply { add(to, removeAt(from)) }
        }

        fun moveEnabledWidgetInOrder(
            order: List<String>,
            widgetId: String,
            direction: Int,
            enabledIds: Set<String>,
            defaults: List<String> = DEFAULT_WIDGET_ORDER,
        ): List<String> {
            val merged = mergeWidgetOrder(order.joinToString(","), defaults)
            val currentActive = merged.filter { it in enabledIds }
            val from = currentActive.indexOf(widgetId)
            if (from < 0) return merged
            val to = (from + direction.coerceIn(-1, 1)).coerceIn(0, currentActive.lastIndex)
            return moveEnabledWidgetToIndex(merged, widgetId, to, enabledIds, defaults)
        }

        /** Reorders enabled widgets in visual slots while leaving disabled IDs in their saved slots. */
        fun moveEnabledWidgetToIndex(
            order: List<String>,
            widgetId: String,
            targetActiveIndex: Int,
            enabledIds: Set<String>,
            defaults: List<String> = DEFAULT_WIDGET_ORDER,
        ): List<String> {
            val merged = mergeWidgetOrder(order.joinToString(","), defaults)
            val active = merged.filter { it in enabledIds }.toMutableList()
            val from = active.indexOf(widgetId)
            if (from < 0 || active.isEmpty()) return merged
            val to = targetActiveIndex.coerceIn(0, active.lastIndex)
            if (from == to) return merged
            active.add(to, active.removeAt(from))
            val activeIterator = active.iterator()
            return merged.map { id -> if (id in enabledIds) activeIterator.next() else id }
        }
    }

    val clockType: Flow<String> = context.dataStore.data.map { it[CLOCK_TYPE] ?: "FLIP" }
    suspend fun setClockType(type: String) { context.dataStore.edit { it[CLOCK_TYPE] = type } }

    val clockColor: Flow<Long> = context.dataStore.data.map { it[CLOCK_COLOR] ?: 0xFFE8E8E8L }
    suspend fun setClockColor(color: Long) { context.dataStore.edit { it[CLOCK_COLOR] = color } }

    val clockNightPalette: Flow<String> = context.dataStore.data.map {
        NightClockPalette.fromId(it[CLOCK_NIGHT_PALETTE]).id
    }
    suspend fun setClockNightPalette(id: String) {
        context.dataStore.edit { it[CLOCK_NIGHT_PALETTE] = NightClockPalette.fromId(id).id }
    }

    val showSeconds: Flow<Boolean> = context.dataStore.data.map { it[SHOW_SECONDS] ?: true }
    suspend fun setShowSeconds(show: Boolean) { context.dataStore.edit { it[SHOW_SECONDS] = show } }

    val binaryClockMode: Flow<String> = context.dataStore.data.map { it[BINARY_CLOCK_MODE] ?: "BINARY" }
    suspend fun setBinaryClockMode(mode: String) { context.dataStore.edit { it[BINARY_CLOCK_MODE] = mode } }

    val weatherEnabled: Flow<Boolean> = context.dataStore.data.map { it[WEATHER_ENABLED] ?: true }
    suspend fun setWeatherEnabled(enabled: Boolean) { context.dataStore.edit { it[WEATHER_ENABLED] = enabled } }

    val weatherLatitude: Flow<Double> = context.dataStore.data.map { it[WEATHER_LATITUDE] ?: 41.9028 }
    val weatherLongitude: Flow<Double> = context.dataStore.data.map { it[WEATHER_LONGITUDE] ?: 12.4964 }
    val weatherCity: Flow<String> = context.dataStore.data.map { it[WEATHER_CITY] ?: "Roma" }
    suspend fun setWeatherLocation(lat: Double, lon: Double, city: String) {
        context.dataStore.edit { it[WEATHER_LATITUDE] = lat; it[WEATHER_LONGITUDE] = lon; it[WEATHER_CITY] = city }
    }

    val weatherUseGps: Flow<Boolean> = context.dataStore.data.map { it[WEATHER_USE_GPS] ?: false }
    suspend fun setWeatherUseGps(enabled: Boolean) { context.dataStore.edit { it[WEATHER_USE_GPS] = enabled } }

    val newsEnabled: Flow<Boolean> = context.dataStore.data.map { it[NEWS_ENABLED] ?: true }
    suspend fun setNewsEnabled(enabled: Boolean) { context.dataStore.edit { it[NEWS_ENABLED] = enabled } }

    val newsRefreshMinutes: Flow<Int> = context.dataStore.data.map { it[NEWS_REFRESH_MINUTES] ?: 30 }

    val newsSources: Flow<Set<String>> = context.dataStore.data.map { it[NEWS_SOURCES_SET] ?: emptySet() }
    suspend fun setNewsSources(sources: Set<String>) { context.dataStore.edit { it[NEWS_SOURCES_SET] = sources } }

    val batteryEnabled: Flow<Boolean> = context.dataStore.data.map { it[BATTERY_ENABLED] ?: true }
    suspend fun setBatteryEnabled(enabled: Boolean) { context.dataStore.edit { it[BATTERY_ENABLED] = enabled } }

    val mediaEnabled: Flow<Boolean> = context.dataStore.data.map { it[MEDIA_ENABLED] ?: true }
    suspend fun setMediaEnabled(enabled: Boolean) { context.dataStore.edit { it[MEDIA_ENABLED] = enabled } }

    val calendarEnabled: Flow<Boolean> = context.dataStore.data.map { it[CALENDAR_ENABLED] ?: true }
    suspend fun setCalendarEnabled(enabled: Boolean) { context.dataStore.edit { it[CALENDAR_ENABLED] = enabled } }

    val timerEnabled: Flow<Boolean> = context.dataStore.data.map { it[TIMER_ENABLED] ?: true }
    suspend fun setTimerEnabled(enabled: Boolean) { context.dataStore.edit { it[TIMER_ENABLED] = enabled } }

    val atmosphereName: Flow<String> = context.dataStore.data.map { Atmosphere.fromId(it[ATMOSPHERE_NAME]).name }
    suspend fun setAtmosphereName(name: String) { context.dataStore.edit { it[ATMOSPHERE_NAME] = Atmosphere.fromId(name).name } }

    val auroraMotion: Flow<String> = context.dataStore.data.map { AuroraMotion.fromId(it[AURORA_MOTION]).id }
    suspend fun setAuroraMotion(id: String) {
        context.dataStore.edit { it[AURORA_MOTION] = AuroraMotion.fromId(id).id }
    }

    val dateFormat: Flow<String> = context.dataStore.data.map { it[DATE_FORMAT] ?: "IT" }
    suspend fun setDateFormat(f: String) { context.dataStore.edit { it[DATE_FORMAT] = f } }

    val appLanguage: Flow<String> = context.dataStore.data.map { it[APP_LANGUAGE] ?: "IT" }
    suspend fun setAppLanguage(lang: String) { context.dataStore.edit { it[APP_LANGUAGE] = lang } }

    val nightShiftEnabled: Flow<Boolean> = context.dataStore.data.map { it[NIGHT_SHIFT_ENABLED] ?: false }
    suspend fun setNightShiftEnabled(e: Boolean) { context.dataStore.edit { it[NIGHT_SHIFT_ENABLED] = e } }

    val antiBurnInEnabled: Flow<Boolean> = context.dataStore.data.map { it[ANTI_BURN_IN_ENABLED] ?: true }
    suspend fun setAntiBurnInEnabled(e: Boolean) { context.dataStore.edit { it[ANTI_BURN_IN_ENABLED] = e } }
    
    val inspirationEnabled: Flow<Boolean> = context.dataStore.data.map { it[INSPIRATION_ENABLED] ?: false }
    suspend fun setInspirationEnabled(enabled: Boolean) { context.dataStore.edit { it[INSPIRATION_ENABLED] = enabled } }

    val discoveryEnabled: Flow<Boolean> = context.dataStore.data.map { it[DISCOVERY_ENABLED] ?: false }
    suspend fun setDiscoveryEnabled(enabled: Boolean) { context.dataStore.edit { it[DISCOVERY_ENABLED] = enabled } }

    val sunriseModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[SUNRISE_MODE_ENABLED] ?: false }
    suspend fun setSunriseModeEnabled(enabled: Boolean) { context.dataStore.edit { it[SUNRISE_MODE_ENABLED] = enabled } }

    val neonModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[NEON_MODE_ENABLED] ?: false }
    suspend fun setNeonModeEnabled(enabled: Boolean) { context.dataStore.edit { it[NEON_MODE_ENABLED] = enabled } }

    val nightModeStart: Flow<Int> = context.dataStore.data.map { it[NIGHT_MODE_START] ?: 22 }
    suspend fun setNightModeStart(hour: Int) { context.dataStore.edit { it[NIGHT_MODE_START] = hour } }

    val nightModeEnd: Flow<Int> = context.dataStore.data.map { it[NIGHT_MODE_END] ?: 7 }
    suspend fun setNightModeEnd(hour: Int) { context.dataStore.edit { it[NIGHT_MODE_END] = hour } }

    val nightModeBrightness: Flow<Float> = context.dataStore.data.map { it[NIGHT_MODE_BRIGHTNESS] ?: 0.3f }
    suspend fun setNightModeBrightness(b: Float) { context.dataStore.edit { it[NIGHT_MODE_BRIGHTNESS] = b } }

    val appOrientation: Flow<String> = context.dataStore.data.map { it[APP_ORIENTATION] ?: "AUTO" }
    suspend fun setAppOrientation(orientation: String) { context.dataStore.edit { it[APP_ORIENTATION] = orientation } }

    val lastWeatherJson: Flow<String?> = context.dataStore.data.map { it[LAST_WEATHER_JSON] }
    suspend fun setLastWeatherJson(json: String) { context.dataStore.edit { it[LAST_WEATHER_JSON] = json } }

    // Dynamic Quotes Methods
    val lastQuoteText: Flow<String?> = context.dataStore.data.map { it[LAST_QUOTE_TEXT] }
    val lastQuoteAuthor: Flow<String?> = context.dataStore.data.map { it[LAST_QUOTE_AUTHOR] }
    val lastQuoteLang: Flow<String?> = context.dataStore.data.map { it[LAST_QUOTE_LANG] }
    val lastQuoteDate: Flow<String?> = context.dataStore.data.map { it[LAST_QUOTE_DATE] }

    suspend fun setLastQuote(text: String, author: String, lang: String, date: String) {
        context.dataStore.edit {
            it[LAST_QUOTE_TEXT] = text
            it[LAST_QUOTE_AUTHOR] = author
            it[LAST_QUOTE_LANG] = lang
            it[LAST_QUOTE_DATE] = date
        }
    }

    val worldClockEnabled: Flow<Boolean> = context.dataStore.data.map { it[WORLD_CLOCK_ENABLED] ?: false }
    suspend fun setWorldClockEnabled(enabled: Boolean) { context.dataStore.edit { it[WORLD_CLOCK_ENABLED] = enabled } }

    val worldClockCities: Flow<Set<String>> = context.dataStore.data.map { it[WORLD_CLOCK_CITIES] ?: setOf("Europe/London", "America/New_York", "Asia/Tokyo") }
    suspend fun setWorldClockCities(cities: Set<String>) { context.dataStore.edit { it[WORLD_CLOCK_CITIES] = cities } }

    val statsEnabled: Flow<Boolean> = context.dataStore.data.map { it[STATS_ENABLED] ?: false }
    suspend fun setStatsEnabled(enabled: Boolean) { context.dataStore.edit { it[STATS_ENABLED] = enabled } }

    val radioEnabled: Flow<Boolean> = context.dataStore.data.map { it[RADIO_ENABLED] ?: false }
    suspend fun setRadioEnabled(enabled: Boolean) { context.dataStore.edit { it[RADIO_ENABLED] = enabled } }

    val radioCustomStations: Flow<List<RadioStation>> = context.dataStore.data.map {
        RadioConfig.decode(it[RADIO_CUSTOM_STATIONS_JSON])
    }
    suspend fun setRadioCustomStations(stations: List<RadioStation>) {
        context.dataStore.edit { it[RADIO_CUSTOM_STATIONS_JSON] = RadioConfig.encode(stations.filter(RadioStation::isCustom)) }
    }

    val radioLastStationId: Flow<String?> = context.dataStore.data.map { it[RADIO_LAST_STATION_ID] }
    val radioFavoriteStationIds: Flow<Set<String>> = context.dataStore.data.map { it[RADIO_FAVORITE_STATION_IDS] ?: emptySet() }
    suspend fun setRadioFavoriteStationIds(ids: Set<String>) {
        context.dataStore.edit { it[RADIO_FAVORITE_STATION_IDS] = ids }
    }
    suspend fun setRadioLastStationId(id: String?) {
        context.dataStore.edit {
            if (id.isNullOrBlank()) it.remove(RADIO_LAST_STATION_ID) else it[RADIO_LAST_STATION_ID] = id
        }
    }

    val lyricsEnabled: Flow<Boolean> = context.dataStore.data.map { it[LYRICS_ENABLED] ?: false }
    suspend fun setLyricsEnabled(enabled: Boolean) { context.dataStore.edit { it[LYRICS_ENABLED] = enabled } }

    val widgetOrder: Flow<List<String>> = context.dataStore.data.map {
        mergeWidgetOrder(it[WIDGET_ORDER])
    }
    suspend fun setWidgetOrder(order: List<String>) {
        context.dataStore.edit { it[WIDGET_ORDER] = mergeWidgetOrder(order.joinToString(",")).joinToString(",") }
    }

    val onThisDayEnabled: Flow<Boolean> = context.dataStore.data.map { it[ON_THIS_DAY_ENABLED] ?: false }
    suspend fun setOnThisDayEnabled(enabled: Boolean) { context.dataStore.edit { it[ON_THIS_DAY_ENABLED] = enabled } }

    val visualNewsEnabled: Flow<Boolean> = context.dataStore.data.map { it[VISUAL_NEWS_ENABLED] ?: false }
    suspend fun setVisualNewsEnabled(enabled: Boolean) { context.dataStore.edit { it[VISUAL_NEWS_ENABLED] = enabled } }

    val countdownEnabled: Flow<Boolean> = context.dataStore.data.map { it[COUNTDOWN_ENABLED] ?: false }
    suspend fun setCountdownEnabled(enabled: Boolean) { context.dataStore.edit { it[COUNTDOWN_ENABLED] = enabled } }

    val countdownDate: Flow<String> = context.dataStore.data.map { it[COUNTDOWN_DATE] ?: "2026-12-25" }
    val countdownLabel: Flow<String> = context.dataStore.data.map { it[COUNTDOWN_LABEL] ?: "Christmas" }
    suspend fun setCountdownTarget(date: String, label: String) {
        context.dataStore.edit { it[COUNTDOWN_DATE] = date; it[COUNTDOWN_LABEL] = label }
    }

    // ─── Scenes & Display Management ───
    val activeScene: Flow<String> = context.dataStore.data.map { it[ACTIVE_SCENE] ?: DashboardScene.CUSTOM.id }
    val customSnapshotJson: Flow<String?> = context.dataStore.data.map { it[CUSTOM_SNAPSHOT_JSON] }

    val displayDensity: Flow<String> = context.dataStore.data.map { it[DISPLAY_DENSITY] ?: DisplayDensity.COMFORTABLE.id }
    suspend fun setDisplayDensity(density: String) { context.dataStore.edit { it[DISPLAY_DENSITY] = density } }

    val screenBrightness: Flow<Float> = context.dataStore.data.map { it[SCREEN_BRIGHTNESS] ?: -1f }
    suspend fun setScreenBrightness(brightness: Float) { context.dataStore.edit { it[SCREEN_BRIGHTNESS] = brightness } }

    val gestureBrightnessEnabled: Flow<Boolean> = context.dataStore.data.map { it[GESTURE_BRIGHTNESS_ENABLED] ?: true }
    suspend fun setGestureBrightnessEnabled(enabled: Boolean) { context.dataStore.edit { it[GESTURE_BRIGHTNESS_ENABLED] = enabled } }

    val redNightModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[RED_NIGHT_MODE_ENABLED] ?: false }
    suspend fun setRedNightModeEnabled(enabled: Boolean) { context.dataStore.edit { it[RED_NIGHT_MODE_ENABLED] = enabled } }

    val redNightWithSchedule: Flow<Boolean> = context.dataStore.data.map { it[RED_NIGHT_WITH_SCHEDULE] ?: false }
    suspend fun setRedNightWithSchedule(enabled: Boolean) { context.dataStore.edit { it[RED_NIGHT_WITH_SCHEDULE] = enabled } }

    val powerSaverEnabled: Flow<Boolean> = context.dataStore.data.map { it[POWER_SAVER_ENABLED] ?: false }
    suspend fun setPowerSaverEnabled(enabled: Boolean) { context.dataStore.edit { it[POWER_SAVER_ENABLED] = enabled } }

    val keepAwakeMode: Flow<String> = context.dataStore.data.map { it[KEEP_AWAKE_MODE] ?: KeepAwakeMode.OFF.id }
    suspend fun setKeepAwakeMode(mode: String) { context.dataStore.edit { it[KEEP_AWAKE_MODE] = mode } }

    val idleDimEnabled: Flow<Boolean> = context.dataStore.data.map { it[IDLE_DIM_ENABLED] ?: false }
    suspend fun setIdleDimEnabled(enabled: Boolean) { context.dataStore.edit { it[IDLE_DIM_ENABLED] = enabled } }

    val idleDimMinutes: Flow<Int> = context.dataStore.data.map { it[IDLE_DIM_MINUTES] ?: 2 }
    suspend fun setIdleDimMinutes(minutes: Int) { context.dataStore.edit { it[IDLE_DIM_MINUTES] = minutes.coerceIn(1, 30) } }

    val sleepScheduleEnabled: Flow<Boolean> = context.dataStore.data.map { it[SLEEP_SCHEDULE_ENABLED] ?: false }
    suspend fun setSleepScheduleEnabled(enabled: Boolean) { context.dataStore.edit { it[SLEEP_SCHEDULE_ENABLED] = enabled } }

    val sleepStartHour: Flow<Int> = context.dataStore.data.map { it[SLEEP_START_HOUR] ?: 23 }
    suspend fun setSleepStartHour(hour: Int) { context.dataStore.edit { it[SLEEP_START_HOUR] = hour.coerceIn(0, 23) } }

    val sleepEndHour: Flow<Int> = context.dataStore.data.map { it[SLEEP_END_HOUR] ?: 6 }
    suspend fun setSleepEndHour(hour: Int) { context.dataStore.edit { it[SLEEP_END_HOUR] = hour.coerceIn(0, 23) } }

    val allowScreenOffInSleep: Flow<Boolean> = context.dataStore.data.map { it[ALLOW_SCREEN_OFF_IN_SLEEP] ?: true }
    suspend fun setAllowScreenOffInSleep(allow: Boolean) { context.dataStore.edit { it[ALLOW_SCREEN_OFF_IN_SLEEP] = allow } }

    val chargeDockScene: Flow<String> = context.dataStore.data.map { it[CHARGE_DOCK_SCENE] ?: "NONE" }
    suspend fun setChargeDockScene(sceneId: String) { context.dataStore.edit { it[CHARGE_DOCK_SCENE] = sceneId } }

    // ─── Offline Cache Metadata ───
    val lastWeatherUpdatedAt: Flow<Long> = context.dataStore.data.map { it[LAST_WEATHER_UPDATED_AT] ?: 0L }
    val lastWeatherCityKey: Flow<String?> = context.dataStore.data.map { it[LAST_WEATHER_CITY_KEY] }
    suspend fun setWeatherCache(json: String, updatedAtMs: Long, cityKey: String) {
        context.dataStore.edit {
            it[LAST_WEATHER_JSON] = json
            it[LAST_WEATHER_UPDATED_AT] = updatedAtMs
            it[LAST_WEATHER_CITY_KEY] = cityKey
        }
    }

    val lastNewsJson: Flow<String?> = context.dataStore.data.map { it[LAST_NEWS_JSON] }
    val lastNewsUpdatedAt: Flow<Long> = context.dataStore.data.map { it[LAST_NEWS_UPDATED_AT] ?: 0L }
    suspend fun setNewsCache(json: String, updatedAtMs: Long) {
        context.dataStore.edit {
            it[LAST_NEWS_JSON] = json
            it[LAST_NEWS_UPDATED_AT] = updatedAtMs
        }
    }

    val lastVisualNewsJson: Flow<String?> = context.dataStore.data.map { it[LAST_VISUAL_NEWS_JSON] }
    val lastVisualNewsUpdatedAt: Flow<Long> = context.dataStore.data.map { it[LAST_VISUAL_NEWS_UPDATED_AT] ?: 0L }
    suspend fun setVisualNewsCache(json: String, updatedAtMs: Long) {
        context.dataStore.edit {
            it[LAST_VISUAL_NEWS_JSON] = json
            it[LAST_VISUAL_NEWS_UPDATED_AT] = updatedAtMs
        }
    }

    // ─── Scene Application & Custom Snapshot Preservation ───
    suspend fun markCustomized() {
        context.dataStore.edit { prefs ->
            prefs[ACTIVE_SCENE] = DashboardScene.CUSTOM.id
        }
    }

    suspend fun applyScenePreset(scene: DashboardScene) {
        if (scene == DashboardScene.CUSTOM) {
            restoreCustomSnapshot()
            return
        }
        val spec = ScenePresets.getSpec(scene) ?: return
        context.dataStore.edit { prefs ->
            val currentScene = DashboardScene.fromId(prefs[ACTIVE_SCENE])
            // Always refresh the custom snapshot when coming from CUSTOM so photo URIs,
            // tree, interval, Ken Burns and ticker speed edits made under a preset are kept.
            if (currentScene == DashboardScene.CUSTOM || prefs[CUSTOM_SNAPSHOT_JSON].isNullOrBlank()) {
                val snapshot = snapshotFromPreferences(prefs)
                prefs[CUSTOM_SNAPSHOT_JSON] = ScenePresets.encodeSnapshot(snapshot)
            }

            val mergedOrder = ScenePresets.mergePresetOrder(spec.preferredTopOrder)
            prefs[WIDGET_ORDER] = mergedOrder.joinToString(",")
            applyWidgetStates(prefs) { id -> id in spec.enabledWidgets }
            prefs[NEWS_ENABLED] = spec.newsEnabled
            prefs[DISPLAY_DENSITY] = spec.density.id
            prefs[SCREEN_BRIGHTNESS] = spec.suggestedBrightness
            prefs[ATMOSPHERE_NAME] = spec.atmosphere.name
            prefs[POWER_SAVER_ENABLED] = spec.reducedAnimations
            prefs[RED_NIGHT_MODE_ENABLED] = spec.redNightMode
            prefs[NIGHT_SHIFT_ENABLED] = spec.nightShiftEnabled
            prefs[SHOW_SECONDS] = spec.showSeconds
            // Photo enabled flag, URIs, tree, interval and Ken Burns stay untouched by presets;
            // resolveEffectiveConfig pauses the slideshow whenever red night is active.
            prefs[ACTIVE_SCENE] = scene.id
        }
    }

    suspend fun restoreCustomSnapshot() {
        context.dataStore.edit { prefs ->
            val snapshot = ScenePresets.decodeSnapshot(prefs[CUSTOM_SNAPSHOT_JSON])
            if (snapshot != null) {
                prefs[CLOCK_TYPE] = snapshot.clockType
                prefs[CLOCK_COLOR] = snapshot.clockColor
                prefs[CLOCK_NIGHT_PALETTE] = NightClockPalette.fromId(snapshot.nightPalette).id
                prefs[NEON_MODE_ENABLED] = snapshot.neonModeEnabled
                prefs[SHOW_SECONDS] = snapshot.showSeconds
                prefs[ATMOSPHERE_NAME] = Atmosphere.fromId(snapshot.atmosphereName).name
                prefs[AURORA_MOTION] = AuroraMotion.fromId(snapshot.auroraMotion).id
                prefs[NEWS_ENABLED] = snapshot.newsEnabled
                prefs[NEWS_TICKER_SPEED] = snapshot.newsTickerSpeed
                prefs[WIDGET_ORDER] = mergeWidgetOrder(snapshot.widgetOrder.joinToString(",")).joinToString(",")
                applyWidgetStates(prefs) { id -> snapshot.enabledWidgets[id] ?: false }
                prefs[DISPLAY_DENSITY] = snapshot.displayDensity
                prefs[SCREEN_BRIGHTNESS] = snapshot.screenBrightness
                prefs[NIGHT_SHIFT_ENABLED] = snapshot.nightShiftEnabled
                prefs[RED_NIGHT_MODE_ENABLED] = snapshot.redNightModeEnabled
                prefs[POWER_SAVER_ENABLED] = snapshot.powerSaverEnabled
                prefs[KEEP_AWAKE_MODE] = snapshot.keepAwakeMode
                prefs[PHOTO_SLIDESHOW_ENABLED] = snapshot.photoSlideshowEnabled
                prefs[PHOTO_URIS_JSON] = PhotoSlideshowLogic.encodeUris(snapshot.photoUris)
                if (snapshot.photoTreeUri.isNullOrBlank()) {
                    prefs.remove(PHOTO_TREE_URI)
                } else {
                    prefs[PHOTO_TREE_URI] = snapshot.photoTreeUri
                }
                prefs[PHOTO_INTERVAL_SECONDS] = PhotoSlideshowLogic.clampIntervalSeconds(snapshot.photoIntervalSeconds)
                prefs[PHOTO_KEN_BURNS_ENABLED] = snapshot.photoKenBurnsEnabled
            }
            prefs[ACTIVE_SCENE] = DashboardScene.CUSTOM.id
        }
    }

    suspend fun hasCustomSnapshot(): Boolean {
        val raw = context.dataStore.data.first()[CUSTOM_SNAPSHOT_JSON]
        return !raw.isNullOrBlank()
    }

    // ─── News Ticker Speed ───
    val newsTickerSpeed: Flow<String> = context.dataStore.data.map { it[NEWS_TICKER_SPEED] ?: TickerSpeed.NORMAL.id }
    suspend fun setNewsTickerSpeed(speedId: String) {
        context.dataStore.edit { it[NEWS_TICKER_SPEED] = TickerSpeed.fromId(speedId).id }
    }

    // ─── Local Photo Slideshow ───
    val photoSlideshowEnabled: Flow<Boolean> = context.dataStore.data.map { it[PHOTO_SLIDESHOW_ENABLED] ?: false }
    suspend fun setPhotoSlideshowEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PHOTO_SLIDESHOW_ENABLED] = enabled }
    }

    val photoUris: Flow<List<String>> = context.dataStore.data.map { PhotoSlideshowLogic.decodeUris(it[PHOTO_URIS_JSON]) }
    suspend fun setPhotoUris(uris: List<String>) {
        context.dataStore.edit { it[PHOTO_URIS_JSON] = PhotoSlideshowLogic.encodeUris(uris) }
    }

    val photoTreeUri: Flow<String?> = context.dataStore.data.map { it[PHOTO_TREE_URI] }
    suspend fun setPhotoTreeUri(treeUri: String?) {
        context.dataStore.edit {
            if (treeUri.isNullOrBlank()) it.remove(PHOTO_TREE_URI) else it[PHOTO_TREE_URI] = treeUri
        }
    }

    suspend fun clearLocalPhotos() {
        context.dataStore.edit {
            it.remove(PHOTO_URIS_JSON)
            it.remove(PHOTO_TREE_URI)
            it[PHOTO_SLIDESHOW_ENABLED] = false
        }
    }

    val photoIntervalSeconds: Flow<Int> = context.dataStore.data.map {
        PhotoSlideshowLogic.clampIntervalSeconds(it[PHOTO_INTERVAL_SECONDS] ?: PhotoSlideshowLogic.DEFAULT_INTERVAL_SECONDS)
    }
    suspend fun setPhotoIntervalSeconds(seconds: Int) {
        context.dataStore.edit { it[PHOTO_INTERVAL_SECONDS] = PhotoSlideshowLogic.clampIntervalSeconds(seconds) }
    }

    val photoKenBurnsEnabled: Flow<Boolean> = context.dataStore.data.map { it[PHOTO_KEN_BURNS_ENABLED] ?: true }
    suspend fun setPhotoKenBurnsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PHOTO_KEN_BURNS_ENABLED] = enabled }
    }

    // ─── Real Crypto Widget ───
    val cryptoEnabled: Flow<Boolean> = context.dataStore.data.map { it[CRYPTO_ENABLED] ?: false }
    suspend fun setCryptoEnabled(enabled: Boolean) {
        context.dataStore.edit { it[CRYPTO_ENABLED] = enabled }
    }

    val cryptoCoins: Flow<Set<String>> = context.dataStore.data.map { it[CRYPTO_COINS] ?: CryptoLogic.DEFAULT_COINS }
    suspend fun setCryptoCoins(coins: Set<String>) {
        context.dataStore.edit { it[CRYPTO_COINS] = coins }
    }

    val cryptoCurrency: Flow<String> = context.dataStore.data.map { it[CRYPTO_CURRENCY] ?: CryptoCurrency.EUR.name }
    suspend fun setCryptoCurrency(currency: String) {
        context.dataStore.edit { it[CRYPTO_CURRENCY] = CryptoCurrency.fromCode(currency).name }
    }

    val cryptoShow24hChange: Flow<Boolean> = context.dataStore.data.map { it[CRYPTO_SHOW_24H_CHANGE] ?: true }
    suspend fun setCryptoShow24hChange(show: Boolean) {
        context.dataStore.edit { it[CRYPTO_SHOW_24H_CHANGE] = show }
    }

    val cryptoRefreshMinutes: Flow<Int> = context.dataStore.data.map {
        normalizeCryptoRefreshMinutes(it[CRYPTO_REFRESH_MINUTES] ?: 15)
    }
    suspend fun setCryptoRefreshMinutes(minutes: Int) {
        context.dataStore.edit { it[CRYPTO_REFRESH_MINUTES] = normalizeCryptoRefreshMinutes(minutes) }
    }

    val lastCryptoJson: Flow<String?> = context.dataStore.data.map { it[LAST_CRYPTO_JSON] }
    val lastCryptoUpdatedAt: Flow<Long> = context.dataStore.data.map { it[LAST_CRYPTO_UPDATED_AT] ?: 0L }
    val lastCryptoQueryKey: Flow<String?> = context.dataStore.data.map { it[LAST_CRYPTO_QUERY_KEY] }
    suspend fun setCryptoCache(json: String, updatedAtMs: Long, queryKey: String) {
        context.dataStore.edit {
            it[LAST_CRYPTO_JSON] = json
            it[LAST_CRYPTO_UPDATED_AT] = updatedAtMs
            it[LAST_CRYPTO_QUERY_KEY] = queryKey
        }
    }

    private fun snapshotFromPreferences(prefs: Preferences): CustomDashboardSnapshot {
        val enabledMap = mapOf(
            "WORLD_CLOCK" to (prefs[WORLD_CLOCK_ENABLED] ?: false),
            "STATS" to (prefs[STATS_ENABLED] ?: false),
            "WEATHER" to (prefs[WEATHER_ENABLED] ?: true),
            "CALENDAR" to (prefs[CALENDAR_ENABLED] ?: true),
            "CRYPTO" to (prefs[CRYPTO_ENABLED] ?: false),
            "MEDIA" to (prefs[MEDIA_ENABLED] ?: true),
            "TIMER" to (prefs[TIMER_ENABLED] ?: true),
            "INSPIRATION" to (prefs[INSPIRATION_ENABLED] ?: false),
            "DISCOVERY" to (prefs[DISCOVERY_ENABLED] ?: false),
            "ON_THIS_DAY" to (prefs[ON_THIS_DAY_ENABLED] ?: false),
            "VISUAL_NEWS" to (prefs[VISUAL_NEWS_ENABLED] ?: false),
            "COUNTDOWN" to (prefs[COUNTDOWN_ENABLED] ?: false),
            "RADIO" to (prefs[RADIO_ENABLED] ?: false),
            "LYRICS" to (prefs[LYRICS_ENABLED] ?: false),
        )
        return CustomDashboardSnapshot(
            clockType = prefs[CLOCK_TYPE] ?: "FLIP",
            clockColor = prefs[CLOCK_COLOR] ?: 0xFFE8E8E8L,
            nightPalette = NightClockPalette.fromId(prefs[CLOCK_NIGHT_PALETTE]).id,
            neonModeEnabled = prefs[NEON_MODE_ENABLED] ?: false,
            showSeconds = prefs[SHOW_SECONDS] ?: true,
            atmosphereName = Atmosphere.fromId(prefs[ATMOSPHERE_NAME]).name,
            auroraMotion = AuroraMotion.fromId(prefs[AURORA_MOTION]).id,
            newsEnabled = prefs[NEWS_ENABLED] ?: true,
            newsTickerSpeed = prefs[NEWS_TICKER_SPEED] ?: TickerSpeed.NORMAL.id,
            widgetOrder = mergeWidgetOrder(prefs[WIDGET_ORDER]),
            enabledWidgets = enabledMap,
            displayDensity = prefs[DISPLAY_DENSITY] ?: DisplayDensity.COMFORTABLE.id,
            screenBrightness = prefs[SCREEN_BRIGHTNESS] ?: -1f,
            nightShiftEnabled = prefs[NIGHT_SHIFT_ENABLED] ?: false,
            redNightModeEnabled = prefs[RED_NIGHT_MODE_ENABLED] ?: false,
            powerSaverEnabled = prefs[POWER_SAVER_ENABLED] ?: false,
            keepAwakeMode = prefs[KEEP_AWAKE_MODE] ?: KeepAwakeMode.OFF.id,
            photoSlideshowEnabled = prefs[PHOTO_SLIDESHOW_ENABLED] ?: false,
            photoUris = PhotoSlideshowLogic.decodeUris(prefs[PHOTO_URIS_JSON]),
            photoTreeUri = prefs[PHOTO_TREE_URI],
            photoIntervalSeconds = PhotoSlideshowLogic.clampIntervalSeconds(
                prefs[PHOTO_INTERVAL_SECONDS] ?: PhotoSlideshowLogic.DEFAULT_INTERVAL_SECONDS
            ),
            photoKenBurnsEnabled = prefs[PHOTO_KEN_BURNS_ENABLED] ?: true,
        )
    }

    private fun applyWidgetStates(prefs: MutablePreferences, enabledFor: (String) -> Boolean) {
        prefs[WORLD_CLOCK_ENABLED] = enabledFor("WORLD_CLOCK")
        prefs[STATS_ENABLED] = enabledFor("STATS")
        prefs[WEATHER_ENABLED] = enabledFor("WEATHER")
        prefs[CALENDAR_ENABLED] = enabledFor("CALENDAR")
        prefs[CRYPTO_ENABLED] = enabledFor("CRYPTO")
        prefs[MEDIA_ENABLED] = enabledFor("MEDIA")
        prefs[TIMER_ENABLED] = enabledFor("TIMER")
        prefs[INSPIRATION_ENABLED] = enabledFor("INSPIRATION")
        prefs[DISCOVERY_ENABLED] = enabledFor("DISCOVERY")
        prefs[ON_THIS_DAY_ENABLED] = enabledFor("ON_THIS_DAY")
        prefs[VISUAL_NEWS_ENABLED] = enabledFor("VISUAL_NEWS")
        prefs[COUNTDOWN_ENABLED] = enabledFor("COUNTDOWN")
        prefs[RADIO_ENABLED] = enabledFor("RADIO")
        prefs[LYRICS_ENABLED] = enabledFor("LYRICS")
    }
}
