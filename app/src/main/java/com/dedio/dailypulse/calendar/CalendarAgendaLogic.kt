package com.dedio.dailypulse.calendar

import androidx.compose.ui.graphics.Color

/**
 * Explicit agenda availability state so the UI never conflates missing permission,
 * empty/unconfigured calendars, and a free day.
 */
enum class CalendarStatus {
    PERMISSION_DENIED,
    NO_CALENDARS,
    EMPTY_CALENDAR,
    NO_EVENTS_TODAY,
    HAS_EVENTS,
}

data class CalendarEvent(
    val id: Long = -1,
    val title: String,
    val time: String,
    val color: Color = Color(0xFF4FC3F7),
    val startTime: Long = 0,
    val endTime: Long = 0,
    val isAllDay: Boolean = false,
)

data class AgendaSummary(
    val nextEvent: CalendarEvent?,
    val upcomingEvents: List<CalendarEvent>,
    val pastEventsCount: Int,
)

object CalendarAgendaLogic {

    /**
     * Picks the primary current/next event and the short follow-up list for today's agenda.
     */
    fun selectAgendaSummary(
        events: List<CalendarEvent>,
        nowMillis: Long,
        maxFollowUp: Int = 3,
    ): AgendaSummary {
        if (events.isEmpty()) {
            return AgendaSummary(nextEvent = null, upcomingEvents = emptyList(), pastEventsCount = 0)
        }

        val sorted = events.sortedWith(compareBy<CalendarEvent> { it.isAllDay }.thenBy { it.startTime })
        val activeOrFuture = sorted.filter { event ->
            event.isAllDay || event.endTime > nowMillis || event.startTime >= nowMillis
        }

        if (activeOrFuture.isEmpty()) {
            return AgendaSummary(
                nextEvent = null,
                upcomingEvents = emptyList(),
                pastEventsCount = sorted.size,
            )
        }

        // Prefer timed upcoming/in-progress event over all-day banner when both exist
        val next = activeOrFuture.firstOrNull { !it.isAllDay } ?: activeOrFuture.first()
        val followUp = activeOrFuture.filter { it !== next }.take(maxFollowUp)
        val pastCount = (sorted.size - activeOrFuture.size).coerceAtLeast(0)

        return AgendaSummary(
            nextEvent = next,
            upcomingEvents = followUp,
            pastEventsCount = pastCount,
        )
    }

    /**
     * Formats an honest, easy-to-read countdown ("tra 15 min", "In corso", "in 2h 10m").
     */
    fun formatEventCountdown(
        startMillis: Long,
        endMillis: Long,
        nowMillis: Long,
        isAllDay: Boolean = false,
        language: String = "IT",
    ): String {
        val isEn = language == "EN"
        if (isAllDay) return if (isEn) "All day" else "Tutto il giorno"
        if (nowMillis in startMillis until endMillis) {
            val remainingMins = ((endMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
            return if (isEn) "In progress (${remainingMins}m left)" else "In corso (-${remainingMins} min)"
        }
        if (nowMillis >= endMillis && endMillis > 0L) {
            return if (isEn) "Ended" else "Concluso"
        }

        val diffMs = (startMillis - nowMillis).coerceAtLeast(0L)
        val totalMins = diffMs / 60_000L
        return when {
            totalMins < 1L -> if (isEn) "in < 1m" else "tra < 1 min"
            totalMins < 60L -> if (isEn) "in ${totalMins}m" else "tra $totalMins min"
            totalMins < 24L * 60L -> {
                val hours = totalMins / 60L
                val mins = totalMins % 60L
                if (mins == 0L) {
                    if (isEn) "in ${hours}h" else "tra ${hours}h"
                } else {
                    if (isEn) "in ${hours}h ${mins}m" else "tra ${hours}h ${mins}m"
                }
            }
            else -> {
                val days = totalMins / (24L * 60L)
                if (isEn) "in ${days}d" else if (days == 1L) "tra 1 giorno" else "tra $days giorni"
            }
        }
    }
}
