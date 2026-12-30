package com.example.subtrack.util

import com.example.subtrack.model.dto.SubscriptionStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Sisa hari menuju tagihan dan penanda urgensinya di dashboard
class BillDueTest {

    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun daysUntil_countsDaysFromToday() {
        assertEquals(0L, daysUntil("2026-12-02", today))
        assertEquals(1L, daysUntil("2026-12-03", today))
        assertEquals(10L, daysUntil("2026-12-12", today))
    }

    @Test
    fun daysUntil_crossesMonthAndYear() {
        assertEquals(30L, daysUntil("2027-01-01", today))
    }

    @Test
    fun daysUntil_returnsNullForPastOrInvalidDate() {
        assertNull(daysUntil("2026-12-01", today))
        assertNull(daysUntil(null, today))
        assertNull(daysUntil("bukan tanggal", today))
    }

    @Test
    fun billUrgency_todayAndTomorrowAreUrgent() {
        assertEquals(BillUrgency.URGENT, billUrgency(0))
        assertEquals(BillUrgency.URGENT, billUrgency(1))
    }

    @Test
    fun billUrgency_twoToThreeDaysAreSoon() {
        assertEquals(BillUrgency.SOON, billUrgency(2))
        assertEquals(BillUrgency.SOON, billUrgency(3))
    }

    @Test
    fun billUrgency_moreThanThreeDaysIsNormal() {
        assertEquals(BillUrgency.NORMAL, billUrgency(4))
        assertEquals(BillUrgency.NORMAL, billUrgency(14))
    }

    @Test
    fun billMark_onlyForActiveSubscriptions() {
        assertEquals(BillMark.OVERDUE, billMark(SubscriptionStatus.ACTIVE, "2026-12-01", today))
        assertNull(billMark(SubscriptionStatus.PAUSED, "2026-12-01", today))
        assertNull(billMark(SubscriptionStatus.CANCELLED, "2026-12-02", today))
    }

    @Test
    fun billMark_dueSoonFromTodayUntilThreeDays() {
        assertEquals(BillMark.DUE_SOON, billMark(SubscriptionStatus.ACTIVE, "2026-12-02", today))
        assertEquals(BillMark.DUE_SOON, billMark(SubscriptionStatus.ACTIVE, "2026-12-05", today))
        assertNull(billMark(SubscriptionStatus.ACTIVE, "2026-12-06", today))
        assertNull(billMark(SubscriptionStatus.ACTIVE, null, today))
    }
}
