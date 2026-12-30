package com.example.subtrack.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Konversi tanggal antara format API (YYYY-MM-DD), tampilan Indonesia, dan DatePicker
class DateFormatTest {

    @Test
    fun parseApiDate_readsDateAndIsoDateTime() {
        assertEquals(LocalDate.of(2026, 12, 5), parseApiDate("2026-12-05"))
        assertEquals(LocalDate.of(2026, 12, 5), parseApiDate("2026-12-05T10:30:00.000Z"))
    }

    @Test
    fun parseApiDate_returnsNullForEmptyOrInvalidText() {
        assertNull(parseApiDate(null))
        assertNull(parseApiDate(""))
        assertNull(parseApiDate("05-12-2026"))
        assertNull(parseApiDate("2026-13-40"))
    }

    @Test
    fun displayDate_usesIndonesianMonthNames() {
        assertEquals("5 Des 2026", displayDate("2026-12-05"))
        assertEquals("17 Agu 2026", displayDate("2026-08-17"))
    }

    @Test
    fun displayDate_returnsUnreadableTextAsIs() {
        assertEquals("bukan tanggal", displayDate("bukan tanggal"))
        assertEquals("", displayDate(null))
    }

    @Test
    fun dateToApi_isInverseOfDisplayDate() {
        assertEquals("2026-12-05", dateToApi("5 Des 2026"))
        assertEquals("2026-12-05", dateToApi(displayDate("2026-12-05")))
        assertNull(dateToApi("32 Des 2026"))
    }

    @Test
    fun datePickerMillis_roundTripKeepsSameDate() {
        val millis = apiDateToMillis("2026-12-05")!!
        assertEquals("2026-12-05", millisToApiDate(millis))
        assertNull(apiDateToMillis(null))
    }

    @Test
    fun lastMonths_startsFromCurrentMonthAndCrossesYear() {
        val months = lastMonths(LocalDate.of(2026, 3, 31))

        assertEquals(12, months.size)
        assertEquals("2026-03", months.first())
        assertEquals("2025-04", months.last())
    }

    @Test
    fun displayMonth_usesIndonesianMonthName() {
        assertEquals("Desember 2026", displayMonth("2026-12"))
    }
}
