package com.dedio.dailypulse.settings

import com.dedio.dailypulse.background.Atmosphere
import com.dedio.dailypulse.background.AuroraMotion
import com.dedio.dailypulse.news.TickerSpeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenePresetTest {

    @Test
    fun getSpec_customReturnsNull_allPresetsDefined() {
        assertNull(ScenePresets.getSpec(DashboardScene.CUSTOM))

        val morning = ScenePresets.getSpec(DashboardScene.MORNING)!!
        assertEquals(DisplayDensity.LARGE, morning.density)
        assertTrue("WEATHER" in morning.enabledWidgets)
        assertTrue("CALENDAR" in morning.enabledWidgets)
        assertFalse(morning.redNightMode)

        val work = ScenePresets.getSpec(DashboardScene.WORK)!!
        assertEquals(DisplayDensity.COMFORTABLE, work.density)
        assertTrue("CALENDAR" in work.enabledWidgets)
        assertTrue("TIMER" in work.enabledWidgets)

        val night = ScenePresets.getSpec(DashboardScene.NIGHT)!!
        assertTrue(night.redNightMode)
        assertTrue(night.reducedAnimations)
        assertFalse(night.newsEnabled)
        assertFalse(night.showSeconds)
        assertEquals(Atmosphere.MIDNIGHT_SILK, night.atmosphere)
        assertTrue(night.suggestedBrightness <= 0.2f)

        val weekend = ScenePresets.getSpec(DashboardScene.WEEKEND)!!
        assertTrue("MEDIA" in weekend.enabledWidgets)
        assertEquals(Atmosphere.OCEAN_DEPTHS, weekend.atmosphere)
    }

    @Test
    fun mergePresetOrder_placesPreferredFirstAndPreservesAllDefaults() {
        val merged = ScenePresets.mergePresetOrder(listOf("CALENDAR", "TIMER", "UNKNOWN_ID"))

        assertEquals(listOf("CALENDAR", "TIMER"), merged.take(2))
        assertFalse("UNKNOWN_ID" in merged)
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER.size, merged.size)
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER.toSet(), merged.toSet())
    }

    @Test
    fun snapshotCodec_roundTripAndInvalidFallback() {
        val original = CustomDashboardSnapshot(
            clockType = "NIXIE",
            clockColor = 0xFFFF9100L,
            showSeconds = false,
            atmosphereName = "OCEAN_DEPTHS",
            auroraMotion = AuroraMotion.CALM.id,
            newsEnabled = false,
            widgetOrder = listOf("CALENDAR", "WEATHER"),
            enabledWidgets = mapOf("CALENDAR" to true, "WEATHER" to false),
            displayDensity = DisplayDensity.LARGE.id,
            screenBrightness = 0.42f,
            nightShiftEnabled = true,
            neonModeEnabled = true,
            redNightModeEnabled = true,
            powerSaverEnabled = true,
            keepAwakeMode = KeepAwakeMode.WHILE_CHARGING.id,
            newsTickerSpeed = TickerSpeed.FAST.id,
            photoSlideshowEnabled = true,
            photoUris = listOf("content://media/1", "content://media/2"),
            photoTreeUri = "content://com.android.externalstorage.documents/tree/primary%3APhotos",
            photoIntervalSeconds = 45,
            photoKenBurnsEnabled = false,
        )

        val encoded = ScenePresets.encodeSnapshot(original)
        val decoded = ScenePresets.decodeSnapshot(encoded)
        assertNotNull(decoded)
        assertEquals(original, decoded)

        assertNull(ScenePresets.decodeSnapshot(null))
        assertNull(ScenePresets.decodeSnapshot(""))
        assertNull(ScenePresets.decodeSnapshot("{corrupt"))
        val legacySnapshot = ScenePresets.decodeSnapshot("""{"clockType":"DIGITAL","atmosphereName":"GEMINI_ANIMATED"}""")
        assertEquals("GEMINI_ANIMATED", legacySnapshot?.atmosphereName)
        assertEquals(AuroraMotion.NORMAL.id, legacySnapshot?.auroraMotion)
    }

    @Test
    fun waveB_customizationValues_normalizeSafely() {
        assertEquals(5, AppSettings.normalizeCryptoRefreshMinutes(1))
        assertEquals(15, AppSettings.normalizeCryptoRefreshMinutes(15))
        assertEquals(60, AppSettings.normalizeCryptoRefreshMinutes(999))

        assertEquals(TickerSpeed.SLOW, TickerSpeed.fromId("SLOW"))
        assertEquals(TickerSpeed.NORMAL, TickerSpeed.fromId(null))
        assertEquals(TickerSpeed.NORMAL, TickerSpeed.fromId("UNKNOWN"))
        assertEquals(TickerSpeed.FAST, TickerSpeed.fromId("FAST"))
        assertEquals(35f, TickerSpeed.SLOW.pxPerSecond, 0.001f)
        assertEquals(55f, TickerSpeed.NORMAL.pxPerSecond, 0.001f)
        assertEquals(85f, TickerSpeed.FAST.pxPerSecond, 0.001f)
    }

    @Test
    fun dashboardReorder_movesOneWidgetAndPreservesAllIds() {
        val original = listOf("WEATHER", "CALENDAR", "CRYPTO")
        val moved = AppSettings.moveWidgetInOrder(original, "CRYPTO", -1, defaults = original)

        assertEquals(listOf("WEATHER", "CRYPTO", "CALENDAR"), moved)
        assertEquals(original.toSet(), moved.toSet())
        assertEquals(moved.size, moved.distinct().size)
        assertEquals(original, AppSettings.moveWidgetInOrder(original, "WEATHER", -1, defaults = original))
    }

    @Test
    fun dashboardReorder_skipsDisabledWidgetsAndPreservesThem() {
        val original = listOf("WEATHER", "STATS", "CALENDAR", "RADIO")
        val moved = AppSettings.moveEnabledWidgetInOrder(
            order = original,
            widgetId = "CALENDAR",
            direction = -1,
            enabledIds = setOf("WEATHER", "CALENDAR"),
            defaults = original,
        )

        assertEquals(listOf("CALENDAR", "STATS", "WEATHER", "RADIO"), moved)
        assertEquals(original.toSet(), moved.toSet())
        assertEquals(moved.size, moved.distinct().size)
    }

    @Test
    fun widgetOrderMerge_dropsUnknownAndAddsNewDefaultsOnce() {
        val defaults = listOf("WEATHER", "CALENDAR", "CRYPTO", "RADIO")
        val merged = AppSettings.mergeWidgetOrder("CRYPTO,UNKNOWN,WEATHER,CRYPTO", defaults)

        assertEquals(listOf("CRYPTO", "WEATHER", "CALENDAR", "RADIO"), merged)
        assertEquals(merged.size, merged.distinct().size)
    }

    @Test
    fun atmosphereMigration_mapsOldAnimatedIdToOriginalAurora() {
        assertEquals(Atmosphere.AURORA, Atmosphere.fromId("GEMINI_ANIMATED"))
        assertEquals(Atmosphere.AURORA, Atmosphere.fromId("AURORA"))
        assertEquals(Atmosphere.DEEP_SPACE, Atmosphere.fromId("UNKNOWN"))
    }

    @Test
    fun auroraMotion_stopsForPowerRedNightHiddenAndPhotoModes() {
        assertTrue(AuroraMotion.NORMAL.shouldAnimate(true, false, false, false))
        assertFalse(AuroraMotion.NORMAL.shouldAnimate(false, false, false, false))
        assertFalse(AuroraMotion.NORMAL.shouldAnimate(true, true, false, false))
        assertFalse(AuroraMotion.NORMAL.shouldAnimate(true, false, true, false))
        assertFalse(AuroraMotion.NORMAL.shouldAnimate(true, false, false, true))
        assertFalse(AuroraMotion.OFF.shouldAnimate(true, false, false, false))
    }

    @Test
    fun enumFromId_unknownFallsBackSafely() {
        assertEquals(DashboardScene.CUSTOM, DashboardScene.fromId(null))
        assertEquals(DashboardScene.CUSTOM, DashboardScene.fromId("UNKNOWN"))
        assertEquals(DashboardScene.NIGHT, DashboardScene.fromId("NIGHT"))

        assertEquals(DisplayDensity.COMFORTABLE, DisplayDensity.fromId("BAD"))
        assertEquals(DisplayDensity.LARGE, DisplayDensity.fromId("LARGE"))

        assertEquals(KeepAwakeMode.OFF, KeepAwakeMode.fromId("BAD"))
        assertEquals(KeepAwakeMode.ALWAYS, KeepAwakeMode.fromId("ALWAYS"))
    }
}
