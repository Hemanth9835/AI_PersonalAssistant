package com.praxis.orbit.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DateTimeResolverTest {

    // Monday, 2026-12-07 10:00
    private val fixedNow = ZonedDateTime.of(
        2026, 12, 7, 10, 0, 0, 0,
        ZoneId.of("Asia/Kolkata")
    )

    @Test
    fun resolvesRelativeAndIsoDatesAccurately() {
        val today = DateTimeResolver.resolve("today", "14:30", fixedNow)
        assertEquals(LocalDate.of(2026, 12, 7), today.date)
        assertEquals(LocalTime.of(14, 30), today.startTime)
        assertTrue(today.missingFields.isEmpty())

        val tomorrow = DateTimeResolver.resolve("tomorrow", null, fixedNow)
        assertEquals(LocalDate.of(2026, 12, 8), tomorrow.date)
        assertNull(tomorrow.startTime)
        assertEquals(listOf("Start time"), tomorrow.missingFields)

        val iso = DateTimeResolver.resolve("2026-12-20", "09:00", fixedNow)
        assertEquals(LocalDate.of(2026, 12, 20), iso.date)
    }

    @Test
    fun resolvesNextWeekdayWithoutInventingMissingValues() {
        val nextMon = DateTimeResolver.resolve("next Monday", null, fixedNow)
        assertEquals(LocalDate.of(2026, 12, 14), nextMon.date)

        val missingBoth = DateTimeResolver.resolve(null, null, fixedNow)
        assertNull(missingBoth.date)
        assertNull(missingBoth.startTime)
        assertEquals(listOf("Date", "Start time"), missingBoth.missingFields)
    }
}
