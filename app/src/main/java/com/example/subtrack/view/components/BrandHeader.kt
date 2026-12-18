package com.example.subtrack.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import com.example.subtrack.R

// Header biru gelap di atas isi Dashboard dan Profil, menyatu dengan top app bar (onBrand = true).
// Warnanya sama dengan latar logo dan header Login, di mode terang maupun gelap.
@Composable
fun BrandHeader(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val radius = dimensionResource(R.dimen.radius_large)
    CompositionLocalProvider(LocalContentColor provides colorResource(R.color.logo_light)) {
        Column(
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
            modifier = modifier
                .fillMaxWidth()
                .background(
                    color = colorResource(R.color.ic_launcher_background),
                    shape = RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
                )
                .padding(
                    start = dimensionResource(R.dimen.padding_medium),
                    end = dimensionResource(R.dimen.padding_medium),
                    top = dimensionResource(R.dimen.padding_small),
                    bottom = dimensionResource(R.dimen.padding_large)
                ),
            content = content
        )
    }
}
