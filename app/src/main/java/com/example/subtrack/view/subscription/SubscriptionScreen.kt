package com.example.subtrack.view.subscription

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.util.billMark
import com.example.subtrack.util.displayDate
import com.example.subtrack.util.todayApi
import com.example.subtrack.view.components.AddButton
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.BillMarkChip
import com.example.subtrack.view.components.EmptyView
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.FilterChipRow
import com.example.subtrack.view.components.InitialAvatar
import com.example.subtrack.view.components.ListSkeleton
import com.example.subtrack.view.components.PriceColumn
import com.example.subtrack.view.components.RefreshableFullContent
import com.example.subtrack.view.components.SearchField
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.SubscriptionStatusChip
import com.example.subtrack.view.components.TopAppBarAction
import com.example.subtrack.view.components.animatedItem
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.subscription.SubscriptionUiState
import com.example.subtrack.viewmodel.subscription.SubscriptionViewModel

// Tab Langganan (user): cari nama layanan, filter status, daftar langganan.
// resultMessage = pesan dari detail/form setelah hapus/simpan berhasil (dikirim lewat navigasi).
// needsReload = langganan diubah dari layar detail, daftar dimuat ulang tanpa pesan.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    onAdd: () -> Unit,
    onDetail: (Int) -> Unit,
    @StringRes resultMessage: Int?,
    onResultMessageHandled: () -> Unit,
    needsReload: Boolean,
    onReloadHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SubscriptionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Laporan CSV selesai dibuat -> buka chooser untuk dibagikan (WhatsApp, email, Drive, dll.)
    val reportReady = viewModel.reportReady
    LaunchedEffect(reportReady) {
        if (reportReady != null) {
            if (shareReport(context, reportReady)) viewModel.reportHandled()
            else viewModel.shareFailed()
        }
    }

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
        topBar = {
            SubTrackTopAppBar(
                titleRes = R.string.menu_subscriptions,
                actions = { ExportButton(isExporting = viewModel.isExporting, onExport = viewModel::export) }
            )
        },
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
                hintRes = R.string.hint_search_subscriptions
            )
            FilterChipRow(
                options = SubscriptionStatus.entries,
                selected = viewModel.status,
                onSelect = viewModel::onStatusChange
            )
            PullToRefreshBox(
                isRefreshing = viewModel.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when (val state = viewModel.uiState) {
                    is SubscriptionUiState.Loading -> ListSkeleton()
                    is SubscriptionUiState.Error -> RefreshableFullContent {
                        ErrorView(message = state.message.text(), onRetry = viewModel::retry)
                    }
                    is SubscriptionUiState.Success -> {
                        if (state.items.isEmpty()) {
                            RefreshableFullContent {
                                EmptySubscriptions(viewModel.keyword, viewModel.status, onAdd)
                            }
                        } else {
                            SubscriptionList(items = state.items, onDetail = onDetail)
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
}

// Tombol ekspor CSV di TopAppBar; selama laporan disiapkan diganti indikator loading
@Composable
private fun ExportButton(isExporting: Boolean, onExport: () -> Unit) {
    if (isExporting) {
        val loadingText = stringResource(R.string.msg_preparing_report)
        // Ukuran sama dengan IconButton supaya TopAppBar tidak bergeser
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(dimensionResource(R.dimen.button_height))
        ) {
            CircularProgressIndicator(
                strokeWidth = dimensionResource(R.dimen.progress_stroke),
                modifier = Modifier
                    .size(dimensionResource(R.dimen.icon_medium))
                    .semantics { contentDescription = loadingText }
            )
        }
    } else {
        TopAppBarAction(
            icon = Icons.Filled.FileDownload,
            contentDescriptionRes = R.string.cd_export,
            onClick = onExport
        )
    }
}

// Buka chooser Intent.ACTION_SEND untuk file CSV. false jika tidak ada aplikasi penerima.
private fun shareReport(context: Context, uri: Uri): Boolean {
    val submit = Intent(Intent.ACTION_SEND).apply {
        type = CSV_MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.format_report_subject, todayApi()))
        // Izin baca sementara untuk aplikasi penerima
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return try {
        context.startActivity(Intent.createChooser(submit, context.getString(R.string.title_share_report)))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

private const val CSV_MIME_TYPE = "text/csv"

@Composable
private fun SubscriptionList(
    items: List<Subscription>,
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
        items(items, key = { it.id }) { subscription ->
            SubscriptionCard(
                subscription = subscription,
                onClick = { onDetail(subscription.id) },
                modifier = animatedItem()
            )
        }
    }
}

// Kartu satu langganan: layanan, paket, harga/siklus, tagihan berikutnya, penanda tagihan, status
@Composable
private fun SubscriptionCard(
    subscription: Subscription,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val service = subscription.service
    AppCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))
            ) {
                InitialAvatar(name = service?.name, category = service?.category)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = service?.name ?: stringResource(R.string.empty_value),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subscription.planName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PriceColumn(price = subscription.price, cycle = subscription.billingCycle)
            }
            // Chip di kiri supaya tidak tertutup tombol tambah di pojok kanan bawah
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small))) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small))
                ) {
                    SubscriptionStatusChip(status = subscription.status)
                    billMark(subscription.status, subscription.nextBillingDate)?.let { BillMarkChip(mark = it) }
                }
                subscription.nextBillingDate?.let { date ->
                    Text(
                        text = stringResource(R.string.format_next_bill, displayDate(date)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Kosong karena hasil cari/filter tidak ada, atau user memang belum punya langganan
@Composable
private fun EmptySubscriptions(keyword: String, status: SubscriptionStatus?, onAdd: () -> Unit) {
    if (keyword.isNotBlank() || status != null) {
        EmptyView(messageRes = R.string.empty_search_result, icon = Icons.Filled.SearchOff)
    } else {
        EmptyView(
            messageRes = R.string.empty_subscriptions,
            icon = Icons.Filled.Subscriptions,
            actionRes = R.string.btn_add,
            onAction = onAdd
        )
    }
}
