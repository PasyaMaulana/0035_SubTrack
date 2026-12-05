package com.example.subtrack.model.dto

import androidx.annotation.StringRes
import com.example.subtrack.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Pilihan tetap aplikasi. Nilai JSON lewat @SerialName, teks tampilan lewat label (strings.xml).
// Nama konstanta sama dengan nilai API supaya bisa langsung dipakai sebagai query parameter.

// Kontrak enum yang punya teks tampilan, dipakai EnumChoiceField dan chip status
interface HasLabel {
    @get:StringRes val label: Int
}

@Serializable
enum class Role(@param:StringRes override val label: Int) : HasLabel {
    @SerialName("ADMIN") ADMIN(R.string.role_admin),
    @SerialName("USER") USER(R.string.role_user)
}

@Serializable
enum class Category(@param:StringRes override val label: Int) : HasLabel {
    @SerialName("STREAMING_VIDEO") STREAMING_VIDEO(R.string.category_streaming_video),
    @SerialName("MUSIK") MUSIK(R.string.category_music),
    @SerialName("CLOUD_STORAGE") CLOUD_STORAGE(R.string.category_cloud_storage),
    @SerialName("PRODUKTIVITAS") PRODUKTIVITAS(R.string.category_productivity),
    @SerialName("GAMING") GAMING(R.string.category_gaming),
    @SerialName("LAINNYA") LAINNYA(R.string.category_other)
}

@Serializable
enum class BillingCycle(@param:StringRes override val label: Int) : HasLabel {
    @SerialName("BULANAN") BULANAN(R.string.cycle_monthly),
    @SerialName("TRIWULAN") TRIWULAN(R.string.cycle_quarterly),
    @SerialName("TAHUNAN") TAHUNAN(R.string.cycle_yearly)
}

@Serializable
enum class SubscriptionStatus(@param:StringRes override val label: Int) : HasLabel {
    @SerialName("ACTIVE") ACTIVE(R.string.status_active),
    @SerialName("PAUSED") PAUSED(R.string.status_paused),
    @SerialName("CANCELLED") CANCELLED(R.string.status_cancelled)
}

@Serializable
enum class DuesStatus(@param:StringRes override val label: Int) : HasLabel {
    @SerialName("LUNAS") LUNAS(R.string.dues_paid),
    @SerialName("BELUM_LUNAS") BELUM_LUNAS(R.string.dues_unpaid)
}
