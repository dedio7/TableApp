package com.dedio.dailypulse.network

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.min

/**
 * Pure helpers for honest offline cache reporting and bounded exponential backoff.
 */
object CachePolicy {

    const val DEFAULT_BASE_BACKOFF_MS = 30_000L
    const val DEFAULT_MAX_BACKOFF_MS = 30L * 60_000L

    /**
     * Computes exponential backoff delay for retry attempts (`failureCount >= 1`),
     * capped at [maxDelayMs]. Avoids aggressive 10-second polling when offline.
     */
    fun computeBackoffDelayMs(
        failureCount: Int,
        baseDelayMs: Long = DEFAULT_BASE_BACKOFF_MS,
        maxDelayMs: Long = DEFAULT_MAX_BACKOFF_MS,
    ): Long {
        if (failureCount <= 0) return baseDelayMs
        val shift = (failureCount - 1).coerceIn(0, 10)
        val multiplied = baseDelayMs * (1L shl shift)
        return min(multiplied.coerceAtLeast(baseDelayMs), maxDelayMs)
    }

    /**
     * Formats how old a cached timestamp is in Italian or English.
     */
    fun formatCacheAge(
        updatedAtMs: Long,
        nowMs: Long,
        language: String = "IT",
    ): String {
        val isEn = language == "EN"
        if (updatedAtMs <= 0L) return if (isEn) "unknown" else "sconosciuto"

        val diffMs = (nowMs - updatedAtMs).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        return when {
            mins < 1L -> if (isEn) "just now" else "ora"
            mins < 60L -> if (isEn) "${mins}m ago" else "${mins} min fa"
            mins < 24L * 60L -> {
                val hours = mins / 60L
                if (isEn) "${hours}h ago" else if (hours == 1L) "1 ora fa" else "$hours ore fa"
            }
            else -> {
                val days = mins / (24L * 60L)
                if (isEn) "${days}d ago" else if (days == 1L) "1 giorno fa" else "$days giorni fa"
            }
        }
    }

    /**
     * Formats a concise wall-clock timestamp (e.g., "14:25" today or "28/12 14:25" older).
     */
    fun formatUpdateTimestamp(
        updatedAtMs: Long,
        nowMs: Long,
        language: String = "IT",
        locale: Locale = if (language == "EN") Locale.ENGLISH else Locale.ITALIAN,
    ): String {
        if (updatedAtMs <= 0L) return "--:--"
        val updatedCal = Calendar.getInstance().apply { timeInMillis = updatedAtMs }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val sameDay = updatedCal[Calendar.YEAR] == nowCal[Calendar.YEAR] &&
            updatedCal[Calendar.DAY_OF_YEAR] == nowCal[Calendar.DAY_OF_YEAR]
        val pattern = if (sameDay) "HH:mm" else "dd/MM HH:mm"
        return SimpleDateFormat(pattern, locale).format(Date(updatedAtMs))
    }

    fun isCacheStale(
        updatedAtMs: Long,
        nowMs: Long,
        maxFreshMs: Long,
    ): Boolean {
        if (updatedAtMs <= 0L) return true
        return (nowMs - updatedAtMs) > maxFreshMs
    }
}
