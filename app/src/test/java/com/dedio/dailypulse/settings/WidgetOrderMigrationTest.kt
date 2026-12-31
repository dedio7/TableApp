package com.dedio.dailypulse.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WidgetOrderMigrationTest {

    @Test
    fun nullOrBlankSavedOrder_returnsDefaultWithoutMarket() {
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER, AppSettings.mergeWidgetOrder(null))
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER, AppSettings.mergeWidgetOrder(""))
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER, AppSettings.mergeWidgetOrder("   ,  "))
        assertFalse("MARKET" in AppSettings.DEFAULT_WIDGET_ORDER)
    }

    @Test
    fun legacyOrderWithMarket_removesMarketAndPreservesRemainingOrder() {
        val legacy = "RADIO,MARKET,WEATHER,STATS,CALENDAR"
        val merged = AppSettings.mergeWidgetOrder(legacy)

        assertFalse("MARKET" in merged)
        assertEquals(listOf("RADIO", "WEATHER", "STATS", "CALENDAR"), merged.take(4))
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER.size, merged.size)
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER.toSet(), merged.toSet())
    }

    @Test
    fun unknownIdsAndDuplicates_areFilteredOut() {
        val corrupted = "WEATHER, UNKNOWN_WIDGET, WEATHER, , CALENDAR, OLD_FEATURE"
        val merged = AppSettings.mergeWidgetOrder(corrupted)

        assertEquals("WEATHER", merged[0])
        assertEquals("CALENDAR", merged[1])
        assertFalse("UNKNOWN_WIDGET" in merged)
        assertFalse("OLD_FEATURE" in merged)
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER.size, merged.size)
        assertEquals(merged.distinct().size, merged.size)
    }

    @Test
    fun partialSavedOrder_appendsMissingDefaults() {
        val partial = "LYRICS,TIMER"
        val merged = AppSettings.mergeWidgetOrder(partial)

        assertEquals(listOf("LYRICS", "TIMER"), merged.take(2))
        assertTrueContainsAllDefaults(merged)
    }

    private fun assertTrueContainsAllDefaults(actual: List<String>) {
        assertEquals(AppSettings.DEFAULT_WIDGET_ORDER.toSet(), actual.toSet())
    }
}
