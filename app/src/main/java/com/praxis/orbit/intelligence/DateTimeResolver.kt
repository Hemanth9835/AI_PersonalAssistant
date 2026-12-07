package com.praxis.orbit.intelligence

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class ResolvedDateTime(
    val date: LocalDate?,
    val startTime: LocalTime?,
    val missingFields: List<String>
)

/**
 * Deterministic java.time resolver for raw_date_text and startTime extracted by an SLMEngine.
 * Never invents missing dates or times.
 */
object DateTimeResolver {

    private val ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE
    private val TIME_24H = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

    fun resolve(
        rawDateText: String?,
        startTimeText: String?,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ): ResolvedDateTime {
        val resolvedDate = rawDateText?.let { parseDate(it, now.toLocalDate()) }
        val resolvedTime = startTimeText?.let { runCatching { LocalTime.parse(it.trim(), TIME_24H) }.getOrNull() }

        val missing = mutableListOf<String>()
        if (resolvedDate == null) missing += "Date"
        if (resolvedTime == null) missing += "Start time"

        return ResolvedDateTime(
            date = resolvedDate,
            startTime = resolvedTime,
            missingFields = missing
        )
    }

    fun parseDate(rawDateText: String, today: LocalDate): LocalDate? {
        val norm = rawDateText.trim().lowercase(Locale.ROOT)
        if (norm.isEmpty()) return null

        return when (norm) {
            "today", "tonight" -> today
            "tomorrow" -> today.plusDays(1)
            "day after tomorrow" -> today.plusDays(2)
            else -> {
                runCatching { LocalDate.parse(norm, ISO_DATE) }.getOrNull()
                    ?: parseWeekday(norm, today)
            }
        }
    }

    private fun parseWeekday(norm: String, today: LocalDate): LocalDate? {
        val isNext = norm.startsWith("next ")
        val dayToken = norm.removePrefix("next ").removePrefix("this ").trim()
        val targetDay = when (dayToken) {
            "monday", "mon" -> DayOfWeek.MONDAY
            "tuesday", "tue", "tues" -> DayOfWeek.TUESDAY
            "wednesday", "wed" -> DayOfWeek.WEDNESDAY
            "thursday", "thu", "thur", "thurs" -> DayOfWeek.THURSDAY
            "friday", "fri" -> DayOfWeek.FRIDAY
            "saturday", "sat" -> DayOfWeek.SATURDAY
            "sunday", "sun" -> DayOfWeek.SUNDAY
            else -> return null
        }
        return if (isNext) {
            today.with(TemporalAdjusters.next(targetDay))
        } else {
            today.with(TemporalAdjusters.nextOrSame(targetDay))
        }
    }
}
