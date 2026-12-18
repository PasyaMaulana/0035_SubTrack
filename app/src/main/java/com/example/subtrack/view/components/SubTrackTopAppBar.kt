package com.example.subtrack.view.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.subtrack.R

// Top app bar seragam untuk semua layar.
// onBack null -> tanpa tombol kembali (layar tab utama). aksi -> tombol di kanan (opsional).
// onBrand = true -> latar biru gelap, dipakai jika di bawahnya ada BrandHeader.
// showLogo = true -> logo SubTrack kecil di kiri judul (dipakai di layar beranda/dashboard).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubTrackTopAppBar(
    @StringRes titleRes: Int,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    showLogo: Boolean = false,
    onBrand: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val containerColor =
        if (onBrand) colorResource(R.color.ic_launcher_background) else MaterialTheme.colorScheme.background
    val contentColor =
        if (onBrand) colorResource(R.color.logo_light) else MaterialTheme.colorScheme.onSurface
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))
            ) {
                if (showLogo) {
                    // Dekorasi saja, judul di sebelahnya sudah dibaca screen reader
                    SubTrackLogo(
                        size = dimensionResource(R.dimen.logo_size_small),
                        contentDescription = null
                    )
                }
                Text(
                    text = stringResource(titleRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            }
        },
        actions = actions,
        // Warna sama dengan latar layar (tidak berubah saat di-scroll) supaya terlihat menyatu
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = containerColor,
            titleContentColor = contentColor
        ),
        modifier = modifier
    )
}

// Satu tombol ikon untuk slot aksi top app bar, contoh edit atau hapus
@Composable
fun TopAppBarAction(
    icon: ImageVector,
    @StringRes contentDescriptionRes: Int,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(imageVector = icon, contentDescription = stringResource(contentDescriptionRes))
    }
}
