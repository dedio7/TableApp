package com.dedio.dailypulse.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TickerSpeedTest {
    @Test fun speedDurationsAreDistinctForKnownDistance() {
        val distances = TickerSpeed.entries.map { it.durationMs(1200f) }
        assertEquals(listOf(34_285, 21_818, 14_117), distances)
        assertTrue(distances[0] > distances[1] && distances[1] > distances[2])
    }

    @Test fun unknownSpeedUsesNormalAndTinyDistanceHasSafeDuration() {
        assertEquals(TickerSpeed.NORMAL, TickerSpeed.fromId("missing"))
        assertEquals(250, TickerSpeed.FAST.durationMs(0f))
    }
}
