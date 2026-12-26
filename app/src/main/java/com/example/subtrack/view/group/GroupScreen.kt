package com.example.subtrack.view.group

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
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.subtrack.model.dto.Group
import com.example.subtrack.view.components.AddButton
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.EmptyView
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.InitialAvatar
import com.example.subtrack.view.components.ListSkeleton
import com.example.subtrack.view.components.PriceColumn
import com.example.subtrack.view.components.RefreshableFullContent
import com.example.subtrack.view.components.SearchField
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.animatedItem
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.group.GroupUiState
import com.example.subtrack.viewmodel.group.GroupViewModel

// Tab Patungan (user): cari nama grup atau layanan, daftar grup patungan dengan progres iuran.
// resultMessage = pesan dari detail/form setelah hapus/simpan berhasil (dikirim lewat navigasi).
// needsReload = grup diubah dari layar detail, daftar dimuat ulang tanpa pesan.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    onAdd: () -> Unit,
    onDetail: (Int) -> Unit,
    @StringRes resultMessage: Int?,
    onResultMessageHandled: () -> Unit,
    needsReload: Boolean,
    onReloadHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GroupViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Hasil dari detail/form -> tampilkan pesan dan muat ulang daftar
    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            viewModel.receiveResult(resultMessage)
            onResultMessageHandled()
        }
    }

    LaunchedEffect(needsReload) {
        if (needsReload) {
            viewModel.reload()
            onReloadHandled()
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
        topBar = { SubTrackTopAppBar(titleRes = R.string.menu_groups) },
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
                hintRes = R.string.hint_search_groups
            )
            PullToRefreshBox(
                isRefreshing = viewModel.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when (val state = viewModel.uiState) {
                    is GroupUiState.Loading -> ListSkeleton()
                    is GroupUiState.Error -> RefreshableFullContent {
                        ErrorView(message = state.message.text(), onRetry = viewModel::retry)
                    }
                    is GroupUiState.Success -> {
                        if (state.items.isEmpty()) {
                            RefreshableFullContent { EmptyGroups(isFiltered = state.isFiltered, onAdd = onAdd) }
                        } else {
                            GroupList(items = state.items, onDetail = onDetail)
                        }
                    }
                }
                // Indikator tipis saat memuat hasil pencarian, daftar lama tetap tampil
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
}

// Kosong karena hasil pencarian tidak ada, atau user memang belum punya grup
@Composable
private fun EmptyGroups(isFiltered: Boolean, onAdd: () -> Unit) {
    if (isFiltered) {
        EmptyView(messageRes = R.string.empty_search_result, icon = Icons.Filled.SearchOff)
    } else {
        EmptyView(
            messageRes = R.string.empty_groups,
            icon = Icons.Filled.Groups,
            actionRes = R.string.btn_add,
            onAction = onAdd
        )
    }
}

@Composable
private fun GroupList(
    items: List<Group>,
    onDetail: (Int) -> Unit,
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
        items(items, key = { it.id }) { group ->
            GroupCard(group = group, onClick = { onDetail(group.id) }, modifier = animatedItem())
        }
    }
}

// Kartu satu grup: nama, layanan, total biaya per siklus, jumlah anggota, kotak kuota anggota
@Composable
private fun GroupCard(
    group: Group,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val service = group.service
    val memberCount = stringResource(R.string.format_member_count, group.summary.memberCount, group.maxMembers)
    AppCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))
            ) {
                InitialAvatar(name = service?.name ?: group.name, category = service?.category)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = service?.let { stringResource(R.string.format_service_and_members, it.name, memberCount) }
                            ?: memberCount,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PriceColumn(price = group.totalCost, cycle = group.billingCycle)
            }
            QuotaStatus(group = group)
        }
    }
}
