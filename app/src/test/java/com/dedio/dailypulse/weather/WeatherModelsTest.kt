package com.dedio.dailypulse.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherModelsTest {

    @Test
    fun getWeatherDescription_clearSkyDayAndNight_localized() {
        assertEquals(Pair("Sereno", "☀️"), getWeatherDescription(0, isDay = true, language = "IT"))
        assertEquals(Pair("Sereno", "🌙"), getWeatherDescription(0, isDay = false, language = "IT"))
        assertEquals(Pair("Clear sky", "☀️"), getWeatherDescription(0, isDay = true, language = "EN"))
        assertEquals(Pair("Clear sky", "🌙"), getWeatherDescription(0, isDay = false, language = "EN"))
    }

    @Test
    fun getWeatherDescription_rainSnowThunderstorm() {
        assertEquals(Pair("Pioggia moderata", "🌧️"), getWeatherDescription(63, isDay = true, language = "IT"))
        assertEquals(Pair("Heavy snow fall", "❄️"), getWeatherDescription(75, isDay = false, language = "EN"))
        assertEquals(Pair("Temporale", "⛈️"), getWeatherDescription(95, isDay = true, language = "IT"))
    }

    @Test
    fun getWeatherDescription_unknownCode() {
        assertEquals(Pair("Condizioni sconosciute", "❓"), getWeatherDescription(999, isDay = true, language = "IT"))
        assertEquals(Pair("Unknown conditions", "❓"), getWeatherDescription(-1, isDay = false, language = "EN"))
    }
}
