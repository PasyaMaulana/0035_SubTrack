package com.example.subtrack.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.subtrack.R
import com.example.subtrack.model.dto.Category

private const val CATEGORY_TINT_ALPHA = 0.2f

// Kotak berisi huruf pertama nama layanan atau anggota, penanda visual di daftar.
// category diisi -> latar memakai warna kategori yang dipudarkan; null -> biru muda.
// Hanya hiasan: nama lengkap selalu tertulis di sebelahnya.
@Composable
fun InitialAvatar(
    name: String?,
    modifier: Modifier = Modifier,
    category: Category? = null,
    shape: Shape = MaterialTheme.shapes.small
) {
    val background = category?.let { colorResource(it.colorRes()).copy(alpha = CATEGORY_TINT_ALPHA) }
        ?: MaterialTheme.colorScheme.primaryContainer
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(dimensionResource(R.dimen.avatar_size_small))
            .background(background, shape)
            .clearAndSetSemantics { }
    ) {
        Text(
            text = name?.trim()?.firstOrNull()?.uppercase() ?: stringResource(R.string.empty_value),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
