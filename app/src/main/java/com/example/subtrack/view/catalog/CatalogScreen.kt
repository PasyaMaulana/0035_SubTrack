package com.example.subtrack.view.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.Service
import com.example.subtrack.view.components.AddButton
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.ConfirmDialog
import com.example.subtrack.view.components.EmptyView
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.FilterChipRow
import com.example.subtrack.view.components.InitialAvatar
import com.example.subtrack.view.components.ListSkeleton
import com.example.subtrack.view.components.RefreshableFullContent
import com.example.subtrack.view.components.SearchField
import com.example.subtrack.view.components.ServiceStatusChip
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.animatedItem
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.catalog.CatalogUiState
import com.example.subtrack.viewmodel.catalog.CatalogViewModel

// Tab Katalog (admin): cari, filter kategori, daftar layanan, tambah/ubah/hapus.
// resultMessage = pesan dari form setelah simpan/hapus berhasil (dikirim lewat navigasi).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    @StringRes resultMessage: Int?,
    onResultMessageHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Hasil dari form -> tampilkan pesan dan muat ulang daftar
    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            viewModel.receiveFormResult(resultMessage)
            onResultMessageHandled()
        }
    }

    // Snackbar sekali tampil, lalu pesan dihapus dari ViewModel
    val messageText = viewModel.message?.text()
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = { SubTrackTopAppBar(titleRes = R.string.menu_catalog) },
        floatingActionButton = {
            AddButton(onClick = onAdd)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            SearchField(
                value = viewModel.keyword,
                onValueChange = viewModel::onKeywordChange,
                hintRes = R.string.hint_search_services
            )
            FilterChipRow(
                options = Category.entries,
                selected = viewModel.category,
                onSelect = viewModel::onCategoryChange
            )
            PullToRefreshBox(
                isRefreshing = viewModel.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when (val state = viewModel.uiState) {
                    is CatalogUiState.Loading -> ListSkeleton()
                    is CatalogUiState.Error -> RefreshableFullContent {
                        ErrorView(message = state.message.text(), onRetry = viewModel::retry)
                    }
                    is CatalogUiState.Success -> {
                        if (state.items.isEmpty()) {
                            RefreshableFullContent { EmptyCatalog(viewModel.keyword, viewModel.category, onAdd) }
                        } else {
                            ServiceList(
                                items = state.items,
                                onEdit = onEdit,
                                onDelete = viewModel::confirmDelete
                            )
                        }
                    }
                }
                // Indikator tipis saat memuat hasil cari/filter, daftar lama tetap tampil
                if (viewModel.isLoadingList) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    viewModel.deletedService?.let { service ->
        ConfirmDialog(
            message = stringResource(R.string.confirm_delete_service, service.name),
            onConfirm = viewModel::delete,
            onCancel = viewModel::cancelDelete
        )
    }
}

@Composable
private fun ServiceList(
    items: List<Service>,
    onEdit: (Int) -> Unit,
    onDelete: (Service) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = dimensionResource(R.dimen.padding_medium),
            end = dimensionResource(R.dimen.padding_medium),
            top = dimensionResource(R.dimen.padding_small),
            bottom = dimensionResource(R.dimen.list_bottom_padding_fab)
        ),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = modifier.fillMaxSize()
    ) {
        items(items, key = { it.id }) { service ->
            ServiceCard(
                service = service,
                onClick = { onEdit(service.id) },
                onDelete = { onDelete(service) },
                modifier = animatedItem()
            )
        }
    }
}

// Kartu satu layanan: nama, kategori, deskripsi singkat, status aktif, tombol hapus
@Composable
private fun ServiceCard(
    service: Service,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            modifier = Modifier.padding(
                start = dimensionResource(R.dimen.padding_medium),
                top = dimensionResource(R.dimen.padding_medium),
                bottom = dimensionResource(R.dimen.padding_medium)
            )
        ) {
            InitialAvatar(name = service.name, category = service.category)
            Column(
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = service.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(service.category.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!service.description.isNullOrBlank()) {
                    Text(
                        text = service.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ServiceStatusChip(inputEnabled = service.isActive)
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    // Merah hanya di dialog konfirmasi
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Kosong karena hasil cari/filter tidak ada, atau katalog memang belum berisi
@Composable
private fun EmptyCatalog(keyword: String, category: Category?, onAdd: () -> Unit) {
    if (keyword.isNotBlank() || category != null) {
        EmptyView(messageRes = R.string.empty_search_result, icon = Icons.Filled.SearchOff)
    } else {
        EmptyView(
            messageRes = R.string.empty_catalog,
            icon = Icons.Filled.Storefront,
            actionRes = R.string.btn_add,
            onAction = onAdd
        )
    }
}
