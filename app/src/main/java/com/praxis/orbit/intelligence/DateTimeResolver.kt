package com.praxis.orbit.intelligence

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.Month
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
                    ?: parseMonthDay(norm, today)
                    ?: parseWeekday(norm, today)
            }
        }
    }

    private fun parseMonthDay(norm: String, today: LocalDate): LocalDate? {
        val cleaned = norm.replace(Regex("""(\d+)(st|nd|rd|th)\b"""), "$1").replace(",", " ").trim()
        val dayFirst = Regex("""^(\d{1,2})\s+([a-z]+)$""").matchEntire(cleaned)
        val monthFirst = Regex("""^([a-z]+)\s+(\d{1,2})$""").matchEntire(cleaned)
        val (dayStr, monthStr) = when {
            dayFirst != null -> dayFirst.groupValues[1] to dayFirst.groupValues[2]
            monthFirst != null -> monthFirst.groupValues[2] to monthFirst.groupValues[1]
            else -> return null
        }
        val day = dayStr.toIntOrNull() ?: return null
        val month = MONTH_MAP[monthStr] ?: return null
        return runCatching {
            val candidate = LocalDate.of(today.year, month, day)
            if (candidate.isBefore(today)) candidate.plusYears(1) else candidate
        }.getOrNull()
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

    private val MONTH_MAP = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER
    )
}
