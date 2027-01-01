package com.example.subtrack.util

import com.example.subtrack.R
import com.example.subtrack.model.dto.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

// Aturan validasi bersama, termasuk nilai tepat di batas dan lewat satu dari batas
class FormValidationTest {

    private val today = LocalDate.of(2027, 1, 1)

    private fun person(name: String) =
        personNameError(name, 3..50, R.string.error_name_too_short, R.string.error_name_too_long)

    private fun item(name: String) = itemNameError(name, 2..50, R.string.error_service_name_range)

    @Test
    fun cleanName_trimsAndCollapsesSpaces() = assertEquals("Andi B", cleanName("  Andi \t  B\u00A0 "))

    @Test
    fun personName() {
        listOf("Andi B", "Nur'aini", "Nur’aini", "Dr. Siti-Aminah, S.T.", "José", "abc", "a".repeat(50))
            .forEach { assertNull(it, person(it)) }
        listOf("", "   ").forEach { assertEquals(R.string.error_required, person(it)) }
        assertEquals(R.string.error_name_too_short, person("ab"))
        // Spasi ganda dihitung satu: "a b" = 3 karakter
        assertNull(person("a    b"))
        assertEquals(R.string.error_name_too_long, person("a".repeat(51)))
        listOf("12345", "...").forEach { assertEquals(it, R.string.error_name_needs_letter, person(it)) }
        listOf("Andi 2", "@ndi", "Andi_B").forEach {
            assertEquals(it, R.string.error_name_invalid_characters, person(it))
        }
    }

    @Test
    fun itemName() {
        listOf("100", "ab", "Disney+", "a".repeat(50)).forEach { assertNull(it, item(it)) }
        assertEquals(R.string.error_required, item("  "))
        assertEquals(R.string.error_name_needs_letter_or_digit, item("---"))
        assertEquals(R.string.error_service_name_range, item("a"))
        assertEquals(R.string.error_service_name_range, item("a".repeat(51)))
    }

    @Test
    fun email() {
        listOf("budi@mail.com", " budi.s+1@mail.co.id ", "a".repeat(91) + "@mail.com").forEach { assertNull(it, emailError(it)) }
        listOf("", "  ").forEach { assertEquals(R.string.error_required, emailError(it)) }
        listOf("budi", "budi@", "budi@mail", "bu di@mail.com", "a..b@mail.com", ".a@mail.com")
            .forEach { assertEquals(it, R.string.error_invalid_email, emailError(it)) }
        assertEquals(R.string.error_email_too_long, emailError("a".repeat(92) + "@mail.com"))
    }

    @Test
    fun contact() {
        listOf(
            "", "  ", "budi@mail.com", "0812-3456-7890", "+62 812 3456 7890", "(0812) 3456.7890", "62812345678",
            "081234567", "0812345678901", "+12345678", "+123456789012345"
        ).forEach { assertNull(it, contactError(it)) }
        listOf("08123456", "08123456789012", "+1234567", "+1234567890123456", "+6221234567", "021234567", "budi")
            .forEach { assertEquals(it, R.string.error_invalid_contact, contactError(it)) }
        assertNull(contactError("a".repeat(91) + "@mail.com"))
        assertEquals(R.string.error_contact_too_long, contactError("a".repeat(92) + "@mail.com"))
    }

    @Test
    fun paymentMethod() {
        listOf("", "  ", "GoPay", "BCA 1234", "BCA 1234567", "a".repeat(30)).forEach { assertNull(it, paymentMethodError(it)) }
        listOf("12345", "BCA 1234567890", "BCA 12345678", "---")
            .forEach { assertEquals(it, R.string.error_method_is_number, paymentMethodError(it)) }
        assertEquals(R.string.error_method_too_long, paymentMethodError("a".repeat(31)))
    }

    @Test
    fun money() {
        assertEquals(R.string.error_required, moneyError(""))
        assertEquals(R.string.error_required, moneyError("  "))
        assertEquals(R.string.error_must_be_positive, moneyError("0"))
        assertNull(moneyError("0", allowZero = true))
        assertNull(moneyError("1"))
        assertNull(moneyError("999999999999"))
        assertEquals(R.string.error_amount_too_large, moneyError("1000000000000"))
        listOf("1.5", "abc").forEach { assertEquals(R.string.error_invalid_number, moneyError(it)) }
    }

    @Test
    fun website() {
        listOf("", "https://www.netflix.com", "http://a.co:8080/x?y=1", "HTTPS://NETFLIX.COM", "https://a.co/" + "x".repeat(242))
            .forEach { assertNull(it, websiteError(it)) }
        listOf("ftp://netflix.com", "https://netflix", "https://", "https://1.2.3.4", "https://net flix.com", "https://-a.com")
            .forEach { assertEquals(it, R.string.error_invalid_url, websiteError(it)) }
        assertEquals(R.string.error_url_too_long, websiteError("https://a.co/" + "x".repeat(243)))
    }

    @Test
    fun planDate() {
        assertEquals(R.string.error_required, planDateError("", today))
        assertNull(planDateError("2000-01-01", today))
        assertEquals(R.string.error_date_too_early, planDateError("1999-12-31", today))
        assertNull(planDateError("2032-01-01", today))
        assertEquals(R.string.error_date_too_far, planDateError("2032-01-02", today))
    }

    @Test
    fun nextBillingRange_followsScheduleFromStartDate() {
        fun range(start: String, cycle: BillingCycle, following: Boolean = false) =
            nextBillingRange(LocalDate.parse(start), cycle, following, today).let { "${it.start}..${it.endInclusive}" }
        // Langganan lama: jadwal terdekat mulai hari ini, bukan sebulan dari tanggal mulai
        assertEquals("2027-01-08..2027-01-22", range("2024-03-15", BillingCycle.BULANAN))
        // Mode ubah boleh maju satu siklus lagi
        assertEquals("2027-01-08..2027-02-22", range("2024-03-15", BillingCycle.BULANAN, following = true))
        assertEquals("2027-03-25..2027-04-08", range("2027-01-01", BillingCycle.TRIWULAN))
        assertEquals("2027-12-25..2028-01-08", range("2027-01-01", BillingCycle.TAHUNAN))
        // Akhir bulan: 31 Jan -> 28 Feb
        assertEquals("2027-02-21..2027-03-07", range("2027-01-31", BillingCycle.BULANAN))
        // Tidak melewati batas 5 tahun dari hari ini
        assertEquals("2032-01-01..2032-01-01", range("2032-01-01", BillingCycle.TAHUNAN))
    }

    @Test
    fun paidDate() {
        assertEquals(R.string.error_required, paidDateError("", today))
        assertNull(paidDateError("2000-01-01", today))
        assertEquals(R.string.error_date_too_early, paidDateError("1999-12-31", today))
        assertNull(paidDateError("2027-01-01", today))
        assertEquals(R.string.error_paid_date_in_future, paidDateError("2027-01-02", today))
    }

    @Test
    fun optionalText() {
        assertNull(optionalTextError("  " + "a".repeat(255) + "  ", R.string.error_notes_too_long))
        assertEquals(R.string.error_notes_too_long, optionalTextError("a".repeat(256), R.string.error_notes_too_long))
    }
}
