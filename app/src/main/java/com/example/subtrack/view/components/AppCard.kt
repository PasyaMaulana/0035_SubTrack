package com.example.subtrack.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import com.example.subtrack.R

// Kartu standar SubTrack: latar putih (surfaceContainerLowest), garis tipis, tanpa bayangan.
// Dipakai semua layar supaya tampilan kartu seragam dan bersih.
// garis = false untuk kartu berwarna (contoh kartu sorotan di dashboard).
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor: Color = contentColorFor(backgroundColor).takeOrElse { MaterialTheme.colorScheme.onSurface },
    showBorder: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = backgroundColor, contentColor = contentColor),
        border = cardBorder(showBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier,
        content = content
    )
}

// Versi bisa diketuk, contoh kartu item di daftar langganan/grup/katalog
@Composable
fun AppCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor: Color = contentColorFor(backgroundColor).takeOrElse { MaterialTheme.colorScheme.onSurface },
    showBorder: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = backgroundColor, contentColor = contentColor),
        border = cardBorder(showBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier,
        content = content
    )
}

@Composable
private fun cardBorder(showBorder: Boolean): BorderStroke? =
    if (showBorder) BorderStroke(dimensionResource(R.dimen.border_width), MaterialTheme.colorScheme.outlineVariant)
    else null

