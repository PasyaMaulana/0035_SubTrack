package com.example.subtrack.view.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

// Durasi (milidetik) dan easing semua animasi aplikasi, supaya geraknya seragam
object Motion {
    // Cepat di awal lalu melambat halus
    val Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // Perpindahan halaman dan tab, juga item daftar
    const val PAGE_MS = 180

    // Bar kategori pengeluaran dan progres iuran
    const val BAR_MS = 500

    // Satu siklus denyut skeleton: alpha 1 ke 0.5 ke 1
    const val SKELETON_CYCLE_MS = 1400

    // Tombol utama saat ditekan
    const val PRESS_MS = 100

    fun <T> spec(durationMs: Int): TweenSpec<T> =
        tween(durationMillis = durationMs, easing = Easing)
}
