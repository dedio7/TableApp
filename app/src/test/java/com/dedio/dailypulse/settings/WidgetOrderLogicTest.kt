package com.dedio.dailypulse.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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
    fun dragTargetResolvesToStableOrderIndex() {
        val original = listOf("A", "DISABLED", "B", "C")
        assertEquals(3, WidgetOrderLogic.targetIndex(original, "A", "C"))
        assertEquals(listOf("DISABLED", "B", "C", "A"), WidgetOrderLogic.moveToTarget(original, "A", "C"))
        assertEquals(null, WidgetOrderLogic.targetIndex(original, "A", "A"))
        assertEquals(null, WidgetOrderLogic.targetIndex(original, "MISSING", "C"))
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

    @Test
    fun draftToggleTurnsWidgetsOnAndOffWithoutChangingOrder() {
        val opening = WidgetReorderDraft(listOf("A", "B", "C"), setOf("A", "C"))
        val off = opening.toggle("A")
        assertEquals(listOf("A", "B", "C"), off.order)
        assertEquals(setOf("C"), off.enabledIds)
        assertFalse(off.allDisabled)

        val backOn = off.toggle("A")
        assertEquals(setOf("A", "C"), backOn.enabledIds)
        assertEquals(opening, backOn)
    }

    @Test
    fun draftCancelRestoresExactOrderAndEnabledStates() {
        val opening = WidgetReorderDraft(listOf("A", "B", "C", "D"), setOf("A", "C"))
        val edited = opening
            .toggle("A")
            .toggle("B")
            .moveToTarget("D", "A")
            .move("C", 0)

        assertEquals(listOf("C", "D", "A", "B"), edited.order)
        assertEquals(setOf("B", "C"), edited.enabledIds)

        val cancelled = WidgetReorderDraft(WidgetOrderLogic.cancel(opening.order), opening.enabledIds)
        assertEquals(opening.order, cancelled.order)
        assertEquals(opening.enabledIds, cancelled.enabledIds)
    }

    @Test
    fun allWidgetsOffIsSafeAndCanBeReEnabledInSameDraft() {
        val opening = WidgetReorderDraft(listOf("A", "B"), setOf("A"))
        val allOff = opening.toggle("A")
        assertTrue(allOff.allDisabled)
        assertTrue(allOff.enabledIds.isEmpty())
        assertEquals(listOf("A", "B"), allOff.order)

        val reEnabled = allOff.toggle("B").move("B", 0)
        assertFalse(reEnabled.allDisabled)
        assertEquals(listOf("B", "A"), reEnabled.order)
        assertEquals(setOf("B"), reEnabled.enabledIds)
    }

    @Test
    fun disabledWidgetCanBeDraggedAndKeepsItsState() {
        val opening = WidgetReorderDraft(listOf("A", "DISABLED", "C"), setOf("A", "C"))
        val edited = opening.moveToTarget("DISABLED", "C")

        assertEquals(listOf("A", "C", "DISABLED"), edited.order)
        assertEquals(setOf("A", "C"), edited.enabledIds)
        assertEquals(listOf("A", "C", "DISABLED"), edited.toggle("DISABLED").order)
        assertEquals(setOf("A", "C", "DISABLED"), edited.toggle("DISABLED").enabledIds)
    }

    @Test
    fun mergedWithAddsNewWidgetIdsAndDropsUnknownIds() {
        val draft = WidgetReorderDraft(
            order = listOf("B", "MARKET", "A"),
            enabledIds = setOf("A", "MARKET", "LEGACY"),
        )
        val merged = draft.mergedWith(listOf("A", "B", "C"))

        assertEquals(listOf("B", "A", "C"), merged.order)
        assertEquals(setOf("A"), merged.enabledIds)
        assertFalse("MARKET" in merged.order)
        assertFalse("LEGACY" in merged.enabledIds)
    }
}
