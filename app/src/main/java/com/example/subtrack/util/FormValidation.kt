package com.example.subtrack.util

import androidx.annotation.StringRes
import com.example.subtrack.R
import com.example.subtrack.model.dto.BillingCycle
import java.time.LocalDate

// Aturan validasi yang dipakai bersama oleh semua form, disamakan dengan src/validations/ di backend.
// Setiap fungsi xxxError mengembalikan id pesan dari strings.xml, atau null jika nilainya benar.

const val TEXT_MAX = 255
const val MONEY_MAX = 999_999_999_999L
const val MONEY_MAX_DIGITS = 12

private const val EMAIL_MAX = 100
private const val CONTACT_MAX = 100
private const val METHOD_MAX = 30
private const val METHOD_MAX_DIGITS = 7
private const val MAX_YEARS_AHEAD = 5L

// Kelonggaran tagihan berikutnya dari jadwal siklusnya, misalnya karena digeser penyedia layanan
private const val BILLING_TOLERANCE_DAYS = 7L

// Batas tanggal paling awal untuk semua form
val MIN_DATE: LocalDate = LocalDate.of(2000, 1, 1)

private val SPACES = Regex("[\\s\\p{Z}]+")
private val PERSON_NAME = Regex("[\\p{L}\\p{M} .,'’\\-]*")
private val EMAIL = Regex("(?:[A-Za-z0-9_'+\\-]+\\.)*[A-Za-z0-9_'+\\-]*[A-Za-z0-9_+\\-]@(?:[A-Za-z0-9][A-Za-z0-9\\-]*\\.)+[A-Za-z]{2,}")
private val PHONE_SEPARATORS = Regex("[\\s().\\-]")
private val PHONE = Regex("(?:(?:\\+?62|0)8[0-9]{7,11}|\\+(?!62)[0-9]{8,15})")

// http/https, lalu domain yang punya titik (contoh netflix.com), port dan path opsional
private val WEBSITE = Regex(
    "https?://(?:[^\\s/?#@]*@)?(?:[a-z0-9](?:[a-z0-9\\-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}(?::[0-9]{1,5})?(?:[/?#]\\S*)?",
    RegexOption.IGNORE_CASE
)

// Rapikan nama: spasi di ujung dibuang dan spasi ganda jadi satu
fun cleanName(text: String): String = text.replace(SPACES, " ").trim()

// Nama orang: ada huruf, tanpa angka atau simbol. Contoh benar: "Andi B", "Nur'aini"
@StringRes
fun personNameError(text: String, length: IntRange, @StringRes tooShortRes: Int, @StringRes tooLongRes: Int): Int? {
    val name = cleanName(text)
    return lengthError(name, length, tooShortRes, tooLongRes) ?: when {
        name.none { it.isLetter() } -> R.string.error_name_needs_letter
        !PERSON_NAME.matches(name) -> R.string.error_name_invalid_characters
        else -> null
    }
}

// Nama benda (layanan, paket, grup): boleh angka saja seperti "100", tetapi tidak boleh simbol saja
@StringRes
fun itemNameError(text: String, length: IntRange, @StringRes lengthRes: Int): Int? {
    val name = cleanName(text)
    return lengthError(name, length, lengthRes, lengthRes)
        ?: if (name.none { it.isLetterOrDigit() }) R.string.error_name_needs_letter_or_digit else null
}

private fun lengthError(name: String, length: IntRange, tooShortRes: Int, tooLongRes: Int): Int? = when {
    name.isEmpty() -> R.string.error_required
    name.length < length.first -> tooShortRes
    name.length > length.last -> tooLongRes
    else -> null
}

// Teks opsional seperti catatan dan deskripsi
@StringRes
fun optionalTextError(text: String, @StringRes tooLongRes: Int): Int? =
    if (text.trim().length > TEXT_MAX) tooLongRes else null

@StringRes
fun emailError(text: String): Int? {
    val email = text.trim()
    return when {
        email.isEmpty() -> R.string.error_required
        email.length > EMAIL_MAX -> R.string.error_email_too_long
        !EMAIL.matches(email) -> R.string.error_invalid_email
        else -> null
    }
}

// Kontak opsional: email atau nomor HP, contoh 0812-3456-7890 atau +62 812 3456 7890
@StringRes
fun contactError(text: String): Int? {
    val contact = text.trim()
    return when {
        contact.isEmpty() -> null
        contact.length > CONTACT_MAX -> R.string.error_contact_too_long
        PHONE.matches(contact.replace(PHONE_SEPARATORS, "")) || EMAIL.matches(contact) -> null
        else -> R.string.error_invalid_contact
    }
}

// Metode pembayaran opsional: hanya nama metode, bukan nomor kartu atau rekening
@StringRes
fun paymentMethodError(text: String): Int? {
    val method = text.trim()
    return when {
        method.isEmpty() -> null
        method.length > METHOD_MAX -> R.string.error_method_too_long
        method.none { it.isLetter() } || method.count { it in '0'..'9' } > METHOD_MAX_DIGITS ->
            R.string.error_method_is_number
        else -> null
    }
}

// Website opsional, sudah lengkap dengan https://
@StringRes
fun websiteError(url: String): Int? = when {
    url.isEmpty() -> null
    url.length > TEXT_MAX -> R.string.error_url_too_long
    !WEBSITE.matches(url) -> R.string.error_invalid_url
    else -> null
}

// Nominal rupiah wajib. allowZero = true hanya untuk harga langganan (paket gratis).
@StringRes
fun moneyError(text: String, allowZero: Boolean = false): Int? {
    if (text.isBlank()) return R.string.error_required
    val amount = text.trim().toLongOrNull() ?: return R.string.error_invalid_number
    return when {
        amount > MONEY_MAX -> R.string.error_amount_too_large
        amount < 0 || (amount == 0L && !allowZero) -> R.string.error_must_be_positive
        else -> null
    }
}

// Batas tanggal mulai dan tagihan berikutnya: 5 tahun dari hari ini
fun maxPlanDate(today: LocalDate = todayDate()): LocalDate = today.plusYears(MAX_YEARS_AHEAD)

// Tanggal mulai dan tagihan berikutnya. Kosong -> wajib diisi.
@StringRes
fun planDateError(date: String, today: LocalDate = todayDate()): Int? =
    dateError(date, maxPlanDate(today), R.string.error_date_too_far)

// Tanggal tagihan ke-n dihitung dari tanggal mulai, supaya akhir bulan tidak bergeser (31 Jan -> 28 Feb -> 31 Mar)
private fun billingDate(start: LocalDate, cycle: BillingCycle, n: Long): LocalDate = start.plusMonths(
    n * when (cycle) {
        BillingCycle.BULANAN -> 1L
        BillingCycle.TRIWULAN -> 3L
        BillingCycle.TAHUNAN -> 12L
    }
)

// Rentang tagihan berikutnya yang sesuai siklus: jadwal terdekat mulai hari ini (rumus sama dengan backend),
// lebih atau kurang 7 hari. allowFollowing = true (mode ubah) menambah satu siklus lagi,
// supaya tanggal bisa dimajukan setelah user membayar lebih awal.
fun nextBillingRange(
    start: LocalDate,
    cycle: BillingCycle,
    allowFollowing: Boolean,
    today: LocalDate = todayDate()
): ClosedRange<LocalDate> {
    var n = 1L
    while (billingDate(start, cycle, n) < today) n++
    val last = billingDate(start, cycle, if (allowFollowing) n + 1 else n)
    val max = minOf(last.plusDays(BILLING_TOLERANCE_DAYS), maxPlanDate(today))
    val min = maxOf(billingDate(start, cycle, n).minusDays(BILLING_TOLERANCE_DAYS), start, MIN_DATE)
    return minOf(min, max)..max
}

// Tanggal bayar: sudah terjadi, jadi paling lambat hari ini
@StringRes
fun paidDateError(date: String, today: LocalDate = todayDate()): Int? =
    dateError(date, today, R.string.error_paid_date_in_future)

private fun dateError(text: String, max: LocalDate, tooLateRes: Int): Int? {
    val date = parseApiDate(text) ?: return R.string.error_required
    return when {
        date < MIN_DATE -> R.string.error_date_too_early
        date > max -> tooLateRes
        else -> null
    }
}
