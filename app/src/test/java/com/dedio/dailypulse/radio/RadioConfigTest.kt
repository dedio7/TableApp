package com.dedio.dailypulse.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RadioConfigTest {
    @Test
    fun validateUrl_requiresHttpsAndKnownStreamPath() {
        assertEquals(RadioUrlError.HTTPS_REQUIRED, RadioConfig.validateUrl("http://radio.example/live.mp3"))
        assertEquals(RadioUrlError.INVALID_HOST, RadioConfig.validateUrl("https:///live.mp3"))
        assertEquals(RadioUrlError.UNSUPPORTED_FORMAT, RadioConfig.validateUrl("https://radio.example/player"))
        assertNull(RadioConfig.validateUrl("https://radio.example/live.mp3"))
        assertNull(RadioConfig.validateUrl("https://radio.example/live.m3u8"))
    }

    @Test
    fun stationSerialization_roundTripsCustomStationsAndDropsDuplicateIds() {
        val station = RadioStation("custom-1", "My station", "https://radio.example/listen", isCustom = true)
        val decoded = RadioConfig.decode(RadioConfig.encode(listOf(station, station)))

        assertEquals(listOf(station), decoded)
        assertEquals(listOf(RadioConfig.presets.single(), station), RadioConfig.allStations(decoded))
    }

    @Test
    fun toggleFavoriteAddsAndRemovesStationId() {
        val first = RadioConfig.toggleFavorite(emptySet(), "kexp-64")
        assertEquals(setOf("kexp-64"), first)
        assertEquals(emptySet<String>(), RadioConfig.toggleFavorite(first, "kexp-64"))
    }

    @Test
    fun decodeCorruptJsonFallsBackToEmpty() {
        assertEquals(RadioConfig.decode("{bad"), emptyList<RadioStation>())
    }
}
