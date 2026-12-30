package com.dedio.dailypulse.ui.main

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {

    @Test
    fun nightRange_overnight_22_to_7() {
        val start = 22
        val end = 7

        assertFalse("Before start (21)", isHourInNightRange(21, start, end))
        assertTrue("At start (22)", isHourInNightRange(22, start, end))
        assertTrue("During before midnight (23)", isHourInNightRange(23, start, end))
        assertTrue("At midnight (0)", isHourInNightRange(0, start, end))
        assertTrue("During after midnight (3)", isHourInNightRange(3, start, end))
        assertTrue("Last active hour (6)", isHourInNightRange(6, start, end))
        assertFalse("At end (7)", isHourInNightRange(7, start, end))
        assertFalse("After end (8)", isHourInNightRange(8, start, end))
    }

    @Test
    fun nightRange_daytime_8_to_18() {
        val start = 8
        val end = 18

        assertFalse("Before start (7)", isHourInNightRange(7, start, end))
        assertTrue("At start (8)", isHourInNightRange(8, start, end))
        assertTrue("During (12)", isHourInNightRange(12, start, end))
        assertTrue("Last active hour (17)", isHourInNightRange(17, start, end))
        assertFalse("At end (18)", isHourInNightRange(18, start, end))
        assertFalse("After end (19)", isHourInNightRange(19, start, end))
    }

    @Test
    fun nightRange_startEqualsEnd_returnsFalse() {
        assertFalse(isHourInNightRange(22, 22, 22))
        assertFalse(isHourInNightRange(0, 0, 0))
        assertFalse(isHourInNightRange(12, 5, 5))
    }

    @Test
    fun nightRange_outOfRangeValues_areClampedSafely() {
        // start=-2 -> 0, end=27 -> 23 (window [0, 23))
        assertTrue(isHourInNightRange(0, -2, 27))
        assertTrue(isHourInNightRange(22, -2, 27))
        assertFalse(isHourInNightRange(23, -2, 27))
        // hour > 23 clamps to 23
        assertTrue(isHourInNightRange(25, 22, 7))
        // hour < 0 clamps to 0
        assertTrue(isHourInNightRange(-5, 22, 7))
    }

    @Test
    fun millisUntilNextMinute_computesExactRemainingTime() {
        assertEquals(60_000L, millisUntilNextMinute(0L))
        assertEquals(60_000L, millisUntilNextMinute(120_000L))
        assertEquals(45_000L, millisUntilNextMinute(15_000L))
        assertEquals(1L, millisUntilNextMinute(59_999L))
    }

    @Test
    fun currentHourFlow_emitsImmediatelyAndOnlyWhenHourChanges() = runTest {
        val timestamps = ArrayDeque(
            listOf(
                21L * 3_600_000L + 58 * 60_000L, // 21:58
                21L * 3_600_000L + 59 * 60_000L, // 21:59 (same hour -> suppressed)
                22L * 3_600_000L,                 // 22:00 (hour changed -> emitted)
                22L * 3_600_000L + 1 * 60_000L,  // 22:01 (same hour -> suppressed)
                23L * 3_600_000L,                 // 23:00 (hour changed -> emitted)
            )
        )
        val hours = currentHourFlow(
            clockMillis = { timestamps.removeFirst() },
            hourProvider = { millis -> ((millis / 3_600_000L) % 24L).toInt() },
            delayFn = { /* no-op for deterministic test */ },
        ).take(3).toList()

        assertEquals(listOf(21, 22, 23), hours)
    }

    @Test
    fun nextBurnInOffset_visitsDistinctCoordinatesWithinBounds() {
        val offsets = (0 until 25).map { nextBurnInOffset(it, maxShiftPx = 6) }
        assertEquals(25, offsets.distinct().size)
        offsets.forEach { offset ->
            assertTrue(offset.x in -6f..6f)
            assertTrue(offset.y in -6f..6f)
        }
        assertEquals(0f, nextBurnInOffset(3, maxShiftPx = 0).x, 0.001f)
    }

    @Test
    fun shouldKeepScreenAwake_respectsModeChargingAndSleepWindow() {
        assertFalse(shouldKeepScreenAwake(com.dedio.dailypulse.settings.KeepAwakeMode.OFF, isCharging = true, isSleepActive = false, allowScreenOffInSleep = true))
        assertTrue(shouldKeepScreenAwake(com.dedio.dailypulse.settings.KeepAwakeMode.WHILE_CHARGING, isCharging = true, isSleepActive = false, allowScreenOffInSleep = true))
        assertFalse(shouldKeepScreenAwake(com.dedio.dailypulse.settings.KeepAwakeMode.WHILE_CHARGING, isCharging = false, isSleepActive = false, allowScreenOffInSleep = true))
        assertTrue(shouldKeepScreenAwake(com.dedio.dailypulse.settings.KeepAwakeMode.ALWAYS, isCharging = false, isSleepActive = false, allowScreenOffInSleep = true))

        // Sleep schedule releases wake-lock when allowScreenOffInSleep is true
        assertFalse(shouldKeepScreenAwake(com.dedio.dailypulse.settings.KeepAwakeMode.ALWAYS, isCharging = true, isSleepActive = true, allowScreenOffInSleep = true))
        assertTrue(shouldKeepScreenAwake(com.dedio.dailypulse.settings.KeepAwakeMode.ALWAYS, isCharging = true, isSleepActive = true, allowScreenOffInSleep = false))
    }
}
