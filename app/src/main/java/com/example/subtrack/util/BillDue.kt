package com.example.subtrack.util

import androidx.annotation.StringRes
import com.example.subtrack.R
import com.example.subtrack.model.dto.HasLabel
import com.example.subtrack.model.dto.SubscriptionStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// Tingkat urgensi tagihan untuk penanda warna di dashboard
enum class BillUrgency {
    // Hari ini atau besok
    URGENT,

    // 2-3 hari lagi
    SOON,

    // Lebih dari 3 hari lagi
    NORMAL
}

private const val URGENT_MAX_DAYS = 1L
private const val SOON_MAX_DAYS = 3L

// Sisa hari menuju tanggal tagihan; null jika tanggal kosong, tidak valid, atau sudah lewat.
// today bisa diisi saat pengujian supaya hasilnya tidak bergantung pada tanggal saat ini.
fun daysUntil(apiDate: String?, today: LocalDate = LocalDate.now()): Long? {
    val date = parseApiDate(apiDate) ?: return null
    return ChronoUnit.DAYS.between(today, date).takeIf { it >= 0 }
}

fun billUrgency(days: Long): BillUrgency = when {
    days <= URGENT_MAX_DAYS -> BillUrgency.URGENT
    days <= SOON_MAX_DAYS -> BillUrgency.SOON
    else -> BillUrgency.NORMAL
}

// Penanda tagihan di daftar dan detail langganan
enum class BillMark(@param:StringRes override val label: Int) : HasLabel {
    // Tanggal tagihan sudah lewat
    OVERDUE(R.string.bill_overdue),

    // Hari ini sampai 3 hari lagi
    DUE_SOON(R.string.bill_due_soon)
}

// Penanda hanya untuk langganan ACTIVE; null = tidak perlu ditandai
fun billMark(status: SubscriptionStatus, nextBillingDate: String?, today: LocalDate = LocalDate.now()): BillMark? {
    if (status != SubscriptionStatus.ACTIVE) return null
    val date = parseApiDate(nextBillingDate) ?: return null
    if (date.isBefore(today)) return BillMark.OVERDUE
    val days = daysUntil(nextBillingDate, today) ?: return null
    return if (billUrgency(days) == BillUrgency.NORMAL) null else BillMark.DUE_SOON
}
