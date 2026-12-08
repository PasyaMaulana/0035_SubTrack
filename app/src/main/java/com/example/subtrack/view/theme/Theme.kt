package com.example.subtrack.view.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

// Skema warna terang. surface = latar biru sangat muda, surfaceContainerLowest = putih untuk kartu.
private val LightColorScheme = lightColorScheme(
    primary = Blue,
    onPrimary = OnBlue,
    primaryContainer = BlueContainer,
    onPrimaryContainer = OnBlueContainer,
    secondary = Ink,
    onSecondary = OnInk,
    secondaryContainer = InkContainer,
    onSecondaryContainer = OnInkContainer,
    tertiary = Mint,
    onTertiary = OnMint,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintContainer,
    error = ErrorRed,
    onError = OnError,
    errorContainer = ErrorRedContainer,
    onErrorContainer = OnErrorContainer,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = BackgroundLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceTint = Blue,
    surfaceBright = CardWhite,
    surfaceDim = ContainerHighestLight,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = CardWhite,
    surfaceContainer = ContainerLight,
    surfaceContainerHigh = ContainerHighLight,
    surfaceContainerHighest = ContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

// Skema warna gelap dengan struktur yang sama
private val DarkColorScheme = darkColorScheme(
    primary = BlueDark,
    onPrimary = OnBlueDark,
    primaryContainer = BlueContainerDark,
    onPrimaryContainer = OnBlueContainerDark,
    secondary = InkDark,
    onSecondary = OnInkDark,
    secondaryContainer = InkContainerDark,
    onSecondaryContainer = OnInkContainerDark,
    tertiary = MintDark,
    onTertiary = OnMintDark,
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = OnMintContainerDark,
    error = ErrorRedDark,
    onError = OnErrorDark,
    errorContainer = ErrorRedContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = BackgroundDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceTint = BlueDark,
    surfaceBright = ContainerHighestDark,
    surfaceDim = BackgroundDark,
    surfaceContainerLowest = CardDark,
    surfaceContainerLow = CardDark,
    surfaceContainer = ContainerDark,
    surfaceContainerHigh = ContainerHighDark,
    surfaceContainerHighest = ContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

// Tema aplikasi. Default memakai palet SubTrack (dynamicColor = false)
// supaya tampilan konsisten di semua perangkat.
@Composable
fun SubTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        // Warna dinamis Material You hanya tersedia di Android 12+
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
