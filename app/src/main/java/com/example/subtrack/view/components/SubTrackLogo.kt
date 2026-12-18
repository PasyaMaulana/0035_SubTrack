package com.example.subtrack.view.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.example.subtrack.R

// Skala logo di ic_launcher_foreground.xml (ruang kosong untuk launcher bulat)
private const val LAUNCHER_LOGO_SCALE = 0.72f

// Logo SubTrack: huruf S berwarna terang di atas kotak indigo gelap, juga di mode terang.
// Memakai drawable dan warna yang sama dengan ikon launcher supaya identitas visual konsisten.
// contentDescription null jika logo hanya dekorasi (ada teks nama aplikasi di sebelahnya).
@Composable
fun SubTrackLogo(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(R.string.cd_logo)
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            // Sudut proporsional terhadap size, sama dengan logo_subtrack_latar.svg (22 dari 96)
            .clip(RoundedCornerShape(percent = 23))
            .background(colorResource(R.color.ic_launcher_background))
    ) {
        // Ruang kosong untuk launcher dihilangkan supaya proporsi logo sama dengan SVG
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = contentDescription,
            modifier = Modifier.requiredSize(size / LAUNCHER_LOGO_SCALE)
        )
    }
}

// Logo di header Login dan Register: kotak transparan tipis bergaris tepi, sama dengan versi web.
// Hanya untuk latar gelap #222154. Dekorasi saja, nama aplikasi ada di bawahnya.
@Composable
fun SubTrackLogoTile(modifier: Modifier = Modifier) {
    val tileSize = dimensionResource(R.dimen.logo_tile_size)
    val shape = RoundedCornerShape(dimensionResource(R.dimen.logo_tile_radius))
    val logoSize = tileSize - dimensionResource(R.dimen.logo_tile_padding) * 2
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tileSize)
            .background(colorResource(R.color.logo_tile), shape)
            .border(dimensionResource(R.dimen.border_width), colorResource(R.color.logo_tile_border), shape)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.requiredSize(logoSize / LAUNCHER_LOGO_SCALE)
        )
    }
}
