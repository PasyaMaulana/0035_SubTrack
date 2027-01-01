package com.example.subtrack.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException

// Format tanggal API (YYYY-MM-DD)
private val FORMAT_API: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

// Format tampilan Indonesia, contoh 5 Des 2026 (nama bulan dari Locale Indonesia)
private val DISPLAY_FORMAT: DateTimeFormatter = DateTimeFormatterBuilder()
    .parseCaseInsensitive()
    .appendPattern("d MMM yyyy")
    .toFormatter(LOCALE_INDONESIA)

// Teks API -> LocalDate; null jika kosong atau formatnya salah
fun parseApiDate(date: String?): LocalDate? {
    if (date.isNullOrBlank()) return null
    return try {
        // take(10) agar tetap aman jika server mengirim tanggal-waktu ISO
        LocalDate.parse(date.take(10), FORMAT_API)
    } catch (e: DateTimeParseException) {
        null
    }
}

// "2026-12-05" -> "5 Des 2026". Teks yang tidak bisa dibaca dikembalikan apa adanya.
fun displayDate(apiDate: String?): String =
    parseApiDate(apiDate)?.format(DISPLAY_FORMAT) ?: apiDate.orEmpty()

// Tanggal-waktu ISO UTC dari server (contoh created_at "2026-11-28T00:30:00.000Z") -> "28 Nov 2026"
// menurut zona waktu perangkat, supaya tanggal tidak mundur sehari. Selain format itu, dibaca seperti tanggal biasa.
fun displayDateTime(isoDateTime: String?): String {
    if (isoDateTime.isNullOrBlank()) return ""
    return try {
        Instant.parse(isoDateTime).atZone(ZoneId.systemDefault()).toLocalDate().format(DISPLAY_FORMAT)
    } catch (e: DateTimeParseException) {
        displayDate(isoDateTime)
    }
}

// "5 Des 2026" -> "2026-12-05"; null jika formatnya salah
fun dateToApi(displayDate: String): String? = try {
    LocalDate.parse(displayDate.trim(), DISPLAY_FORMAT).format(FORMAT_API)
} catch (e: DateTimeParseException) {
    null
}

// Backend menghitung "hari ini" menurut WIB, jadi form memakai zona yang sama
private val SERVER_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

fun todayDate(): LocalDate = LocalDate.now(SERVER_ZONE)

// Tanggal hari ini dalam format API, dipakai sebagai nilai awal form
fun todayApi(): String = todayDate().format(FORMAT_API)

// DatePicker Material 3 memakai milidetik UTC tengah malam, jadi konversinya memakai UTC
fun millisToApiDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().format(FORMAT_API)

fun apiDateToMillis(apiDate: String?): Long? =
    parseApiDate(apiDate)?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()

// Format tampilan bulan, contoh Desember 2026
private val DISPLAY_MONTH_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_INDONESIA)

private const val MONTH_FILTER_COUNT = 12

// 12 bulan terakhir dalam format API (YYYY-MM), dimulai dari bulan ini.
// today bisa diisi saat pengujian supaya hasilnya tidak bergantung pada tanggal saat ini.
fun lastMonths(today: LocalDate = LocalDate.now()): List<String> {
    val currentMonth = YearMonth.from(today)
    // YearMonth.toString() menghasilkan format ISO YYYY-MM
    return List(MONTH_FILTER_COUNT) { currentMonth.minusMonths(it.toLong()).toString() }
}

// "2026-12" -> "Desember 2026"
fun displayMonth(apiMonth: String): String = YearMonth.parse(apiMonth).format(DISPLAY_MONTH_FORMAT)
