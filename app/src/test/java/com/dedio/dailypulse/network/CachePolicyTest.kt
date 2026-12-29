package com.dedio.dailypulse.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class CachePolicyTest {

    @Test
    fun computeBackoffDelayMs_growsExponentiallyAndCapsAtMax() {
        assertEquals(30_000L, CachePolicy.computeBackoffDelayMs(1))
        assertEquals(60_000L, CachePolicy.computeBackoffDelayMs(2))
        assertEquals(120_000L, CachePolicy.computeBackoffDelayMs(3))
        assertEquals(240_000L, CachePolicy.computeBackoffDelayMs(4))
        // Capped at 30 minutes (1,800,000 ms)
        assertEquals(1_800_000L, CachePolicy.computeBackoffDelayMs(10))
        assertEquals(1_800_000L, CachePolicy.computeBackoffDelayMs(20))
    }

    @Test
    fun formatCacheAge_bilingualFormatting() {
        val now = 1_700_000_000_000L
        assertEquals("sconosciuto", CachePolicy.formatCacheAge(0L, now, "IT"))
        assertEquals("unknown", CachePolicy.formatCacheAge(0L, now, "EN"))

        assertEquals("ora", CachePolicy.formatCacheAge(now - 20_000L, now, "IT"))
        assertEquals("just now", CachePolicy.formatCacheAge(now - 20_000L, now, "EN"))

        assertEquals("15 min fa", CachePolicy.formatCacheAge(now - 15 * 60_000L, now, "IT"))
        assertEquals("15m ago", CachePolicy.formatCacheAge(now - 15 * 60_000L, now, "EN"))

        assertEquals("1 ora fa", CachePolicy.formatCacheAge(now - 65 * 60_000L, now, "IT"))
        assertEquals("3 ore fa", CachePolicy.formatCacheAge(now - 3 * 3_600_000L, now, "IT"))
        assertEquals("3h ago", CachePolicy.formatCacheAge(now - 3 * 3_600_000L, now, "EN"))

        assertEquals("2 giorni fa", CachePolicy.formatCacheAge(now - 48 * 3_600_000L, now, "IT"))
        assertEquals("2d ago", CachePolicy.formatCacheAge(now - 48 * 3_600_000L, now, "EN"))
    }

    @Test
    fun formatUpdateTimestamp_sameDayVsOlderDay() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 29, 14, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = cal.timeInMillis
        val sameDayMs = nowMs - 30 * 60_000L // 13:35
        val prevDayMs = nowMs - 24 * 3_600_000L // 28/12 14:05

        assertEquals("13:35", CachePolicy.formatUpdateTimestamp(sameDayMs, nowMs, "IT", Locale.ITALIAN))
        assertEquals("28/12 14:05", CachePolicy.formatUpdateTimestamp(prevDayMs, nowMs, "IT", Locale.ITALIAN))
        assertEquals("--:--", CachePolicy.formatUpdateTimestamp(0L, nowMs, "IT", Locale.ITALIAN))
    }

    @Test
    fun isCacheStale_evaluatesThresholdProperly() {
        val now = 1_000_000L
        assertTrue(CachePolicy.isCacheStale(0L, now, 60_000L))
        assertFalse(CachePolicy.isCacheStale(now - 30_000L, now, 60_000L))
        assertTrue(CachePolicy.isCacheStale(now - 120_000L, now, 60_000L))
    }
}
