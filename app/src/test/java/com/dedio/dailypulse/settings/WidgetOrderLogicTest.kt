package com.dedio.dailypulse.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class WidgetOrderLogicTest {
    @Test
    fun moveSeveralPositionsInEitherDirection() {
        val original = listOf("A", "B", "C", "D", "E")
        assertEquals(listOf("D", "A", "B", "C", "E"), WidgetOrderLogic.move(original, "D", 0))
        assertEquals(listOf("A", "C", "D", "B", "E"), WidgetOrderLogic.move(original, "B", 3))
    }

    @Test
    fun moveClampsAtFirstAndLastAndUnknownIdIsSafe() {
        val original = listOf("A", "B", "C")
        assertEquals(listOf("A", "B", "C"), WidgetOrderLogic.move(original, "A", -100))
        assertEquals(listOf("A", "B", "C"), WidgetOrderLogic.move(original, "C", 100))
        assertSame(original, WidgetOrderLogic.move(original, "MISSING", 1))
    }

    @Test
    fun disabledWidgetsRemainVisibleAndCanBeMoved() {
        val original = listOf("A", "DISABLED", "C")
        assertEquals(listOf("DISABLED", "A", "C"), WidgetOrderLogic.move(original, "DISABLED", 0))
    }

    @Test
    fun mergeDropsUnknownAndDuplicatesAndAddsNewDefaultsOnce() {
        val merged = WidgetOrderLogic.merge(
            savedOrder = listOf("C", "UNKNOWN", "A", "C"),
            availableIds = listOf("A", "B", "C", "D"),
        )
        assertEquals(listOf("C", "A", "B", "D"), merged)
        assertEquals(merged.size, merged.distinct().size)
    }

    @Test
    fun cancelRestoresExactOpeningOrder() {
        val opening = listOf("C", "A", "B", "DISABLED")
        val edited = WidgetOrderLogic.move(opening, "B", 0)
        assertEquals(listOf("B", "C", "A", "DISABLED"), edited)
        assertEquals(opening, WidgetOrderLogic.cancel(opening))
    }
}
