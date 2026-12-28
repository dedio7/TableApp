package com.dedio.dailypulse.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "daily_pulse_settings")

class AppSettings(private val context: Context) {

    companion object {
        val CLOCK_TYPE = stringPreferencesKey("clock_type")
        val CLOCK_COLOR = longPreferencesKey("clock_color")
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
        val LYRICS_ENABLED = booleanPreferencesKey("lyrics_enabled")

        val DEFAULT_WIDGET_ORDER: List<String> = listOf(
            "WORLD_CLOCK", "STATS", "WEATHER", "CALENDAR", "MEDIA", "TIMER",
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
    }

    val clockType: Flow<String> = context.dataStore.data.map { it[CLOCK_TYPE] ?: "FLIP" }
    suspend fun setClockType(type: String) { context.dataStore.edit { it[CLOCK_TYPE] = type } }

    val clockColor: Flow<Long> = context.dataStore.data.map { it[CLOCK_COLOR] ?: 0xFFE8E8E8L }
    suspend fun setClockColor(color: Long) { context.dataStore.edit { it[CLOCK_COLOR] = color } }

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

    val atmosphereName: Flow<String> = context.dataStore.data.map { it[ATMOSPHERE_NAME] ?: "DEEP_SPACE" }
    suspend fun setAtmosphereName(name: String) { context.dataStore.edit { it[ATMOSPHERE_NAME] = name } }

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
}
