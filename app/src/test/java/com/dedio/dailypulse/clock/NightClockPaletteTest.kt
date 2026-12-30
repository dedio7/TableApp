package com.dedio.dailypulse.clock

import androidx.compose.ui.graphics.Color
import com.dedio.dailypulse.settings.ScenePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NightClockPaletteTest {
    @Test
    fun redNightUsesSelectedPaletteAndDayReturnsUserColor() {
        val userColor = Color(0xFF42A5F5)

        assertEquals(NightClockPalette.AMBER.color, NightClockPalette.effectiveColor(userColor, true, NightClockPalette.AMBER))
        assertEquals(userColor, NightClockPalette.effectiveColor(userColor, false, NightClockPalette.AMBER))
    }

    @Test
    fun unknownPaletteFallsBackToLowGlareRed() {
        assertEquals(NightClockPalette.RED, NightClockPalette.fromId("REMOVED"))
    }

    @Test
    fun clockStyleNamesAreBilingualAndIncludeAlbaPulse() {
        assertEquals("Alba Pulse", ClockType.PULSE.label("IT"))
        assertEquals("Clean Flip", ClockType.FLIP.label("EN"))
        assertNotEquals(ClockType.FLIP, ClockType.PULSE)
    }

    @Test
    fun oldCustomSnapshotWithoutPaletteUsesSafeDefaultAndNewSnapshotRoundTrips() {
        val old = ScenePresets.decodeSnapshot("{\"clockType\":\"FLIP\",\"clockColor\":-1}")
        assertEquals("RED", old?.nightPalette)

        val saved = old!!.copy(nightPalette = NightClockPalette.GREEN.id)
        assertEquals(saved, ScenePresets.decodeSnapshot(ScenePresets.encodeSnapshot(saved)))
    }
}
