package com.dedio.dailypulse.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarAgendaLogicTest {

    @Test
    fun selectAgendaSummary_picksNextTimedEventAndFollowUp() {
        val now = 1_000_000_000L
        val past = CalendarEvent(id = 1, title = "Past", time = "08:00", startTime = now - 7_200_000L, endTime = now - 3_600_000L)
        val allDay = CalendarEvent(id = 2, title = "Holiday", time = "00:00", startTime = now - 10_000L, endTime = now + 80_000_000L, isAllDay = true)
        val next = CalendarEvent(id = 3, title = "Standup", time = "10:30", startTime = now + 900_000L, endTime = now + 2_700_000L)
        val later1 = CalendarEvent(id = 4, title = "Review", time = "14:00", startTime = now + 10_800_000L, endTime = now + 14_400_000L)
        val later2 = CalendarEvent(id = 5, title = "Dinner", time = "20:00", startTime = now + 32_400_000L, endTime = now + 36_000_000L)

        val summary = CalendarAgendaLogic.selectAgendaSummary(listOf(later2, past, allDay, next, later1), now)

        assertEquals(next, summary.nextEvent)
        assertEquals(listOf(later1, later2, allDay), summary.upcomingEvents)
        assertEquals(1, summary.pastEventsCount)
    }

    @Test
    fun selectAgendaSummary_emptyOrOnlyPastEvents() {
        val now = 1_000_000_000L
        val empty = CalendarAgendaLogic.selectAgendaSummary(emptyList(), now)
        assertNull(empty.nextEvent)
        assertEquals(0, empty.upcomingEvents.size)

        val past = CalendarEvent(id = 1, title = "Morning", time = "08:00", startTime = now - 7_200_000L, endTime = now - 3_600_000L)
        val onlyPast = CalendarAgendaLogic.selectAgendaSummary(listOf(past), now)
        assertNull(onlyPast.nextEvent)
        assertEquals(1, onlyPast.pastEventsCount)
    }

    @Test
    fun formatEventCountdown_bilingualEdgeCases() {
        val now = 1_000_000_000L

        assertEquals("Tutto il giorno", CalendarAgendaLogic.formatEventCountdown(now, now + 1000L, now, isAllDay = true, language = "IT"))
        assertEquals("All day", CalendarAgendaLogic.formatEventCountdown(now, now + 1000L, now, isAllDay = true, language = "EN"))

        // In progress (20m left)
        assertEquals(
            "In corso (-20 min)",
            CalendarAgendaLogic.formatEventCountdown(now - 600_000L, now + 20 * 60_000L, now, language = "IT"),
        )
        assertEquals(
            "In progress (20m left)",
            CalendarAgendaLogic.formatEventCountdown(now - 600_000L, now + 20 * 60_000L, now, language = "EN"),
        )

        // Minutes ahead
        assertEquals("tra 15 min", CalendarAgendaLogic.formatEventCountdown(now + 15 * 60_000L, now + 45 * 60_000L, now, language = "IT"))
        assertEquals("in 15m", CalendarAgendaLogic.formatEventCountdown(now + 15 * 60_000L, now + 45 * 60_000L, now, language = "EN"))

        // Hours ahead
        assertEquals("tra 2h 10m", CalendarAgendaLogic.formatEventCountdown(now + 130 * 60_000L, now + 160 * 60_000L, now, language = "IT"))
        assertEquals("in 2h", CalendarAgendaLogic.formatEventCountdown(now + 120 * 60_000L, now + 160 * 60_000L, now, language = "EN"))

        // Days ahead
        assertEquals("tra 2 giorni", CalendarAgendaLogic.formatEventCountdown(now + 48 * 3_600_000L, now + 49 * 3_600_000L, now, language = "IT"))
        assertEquals("in 2d", CalendarAgendaLogic.formatEventCountdown(now + 48 * 3_600_000L, now + 49 * 3_600_000L, now, language = "EN"))
    }
}
