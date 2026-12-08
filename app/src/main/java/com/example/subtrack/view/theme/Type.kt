package com.example.subtrack.view.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.subtrack.R

// Plus Jakarta Sans (variable font, lisensi SIL OFL 1.1, lihat licenses/PlusJakartaSans-OFL.txt).
// Satu file .ttf berisi semua ketebalan; tiap Font di bawah memilih ketebalan lewat sumbu "wght".
// Font disimpan di res/font supaya tidak bergantung pada unduhan Google Play Services.
// Overload Font dengan variationSettings masih ditandai eksperimental oleh Compose.
@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: FontWeight) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val PlusJakartaSans = FontFamily(
    jakarta(FontWeight.Normal),
    jakarta(FontWeight.Medium),
    jakarta(FontWeight.SemiBold),
    jakarta(FontWeight.Bold)
)

// "tnum" = angka tabular: setiap digit selebar sama, jadi nominal Rupiah sejajar di daftar
// dan angka tidak bergeser saat nilainya berubah.
private fun TextStyle.subTrack() = copy(fontFamily = PlusJakartaSans, fontFeatureSettings = "tnum")

// Tipografi minimalis: judul semibold, angka dan teks tubuh tetap ringan.
private val BaseTypography = Typography()

val Typography = Typography(
    displayLarge = BaseTypography.displayLarge.subTrack(),
    displayMedium = BaseTypography.displayMedium.subTrack(),
    displaySmall = BaseTypography.displaySmall.subTrack(),
    headlineLarge = BaseTypography.headlineLarge.subTrack(),
    headlineMedium = BaseTypography.headlineMedium.subTrack().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = BaseTypography.headlineSmall.subTrack().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = BaseTypography.titleLarge.subTrack().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = BaseTypography.titleMedium.subTrack().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = BaseTypography.titleSmall.subTrack().copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    bodyLarge = BaseTypography.bodyLarge.subTrack().copy(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = BaseTypography.bodyMedium.subTrack().copy(letterSpacing = 0.1.sp),
    bodySmall = BaseTypography.bodySmall.subTrack(),
    labelLarge = BaseTypography.labelLarge.subTrack().copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    labelMedium = BaseTypography.labelMedium.subTrack().copy(fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    labelSmall = BaseTypography.labelSmall.subTrack().copy(fontWeight = FontWeight.Medium)
)
