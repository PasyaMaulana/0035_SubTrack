package com.example.subtrack.view.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import com.example.subtrack.R
import com.example.subtrack.model.dto.HasLabel

// Kotak pencarian di atas daftar, dengan tombol hapus teks.
// horizontalPadding diisi 0 jika induknya sudah punya jarak tepi (contoh di layar detail).
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes hintRes: Int,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = dimensionResource(R.dimen.padding_medium)
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(stringResource(hintRes)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search)) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    )
}

// Baris chip filter: "Semua" + setiap pilihan (enum berlabel).
// Chip terpilih ditekan lagi = kembali ke Semua (null).
@Composable
fun <T : HasLabel> FilterChipRow(
    options: List<T>,
    selected: T?,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = dimensionResource(R.dimen.padding_medium)
) {
    LazyRow(
        contentPadding = PaddingValues(
            horizontal = horizontalPadding,
            vertical = dimensionResource(R.dimen.padding_small)
        ),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.btn_all)) }
            )
        }
        items(options) { item ->
            FilterChip(
                selected = selected == item,
                onClick = { onSelect(if (selected == item) null else item) },
                label = { Text(stringResource(item.label)) }
            )
        }
    }
}

// Pull to refresh butuh konten yang bisa di-scroll, jadi ErrorView/EmptyView
// dibungkus LazyColumn berisi satu item setinggi layar
@Composable
fun RefreshableFullContent(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item { Column(modifier = Modifier.fillParentMaxSize()) { content() } }
    }
}
