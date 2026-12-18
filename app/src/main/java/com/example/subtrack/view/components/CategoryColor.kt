package com.example.subtrack.view.components

import androidx.annotation.ColorRes
import com.example.subtrack.R
import com.example.subtrack.model.dto.Category

// Warna khas tiap kategori layanan dari colors.xml (versi gelap di values-night/colors.xml).
// Dipakai lewat colorResource(category.colorRes()), contoh bar pengeluaran di dashboard.
@ColorRes
fun Category.colorRes(): Int = when (this) {
    Category.STREAMING_VIDEO -> R.color.category_streaming_video
    Category.MUSIK -> R.color.category_music
    Category.CLOUD_STORAGE -> R.color.category_cloud_storage
    Category.PRODUKTIVITAS -> R.color.category_productivity
    Category.GAMING -> R.color.category_gaming
    Category.LAINNYA -> R.color.category_other
}
