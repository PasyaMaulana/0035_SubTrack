package com.example.subtrack.view.subscription

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.util.billMark
import com.example.subtrack.util.displayDate
import com.example.subtrack.util.rupiahText
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.BillMarkChip
import com.example.subtrack.view.components.ConfirmDialog
import com.example.subtrack.view.components.DetailSkeleton
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.InfoRow
import com.example.subtrack.view.components.InitialAvatar
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.SubscriptionStatusChip
import com.example.subtrack.view.components.TopAppBarAction
import com.example.subtrack.view.components.text
import com.example.subtrack.view.payment.PaymentHistorySection
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.payment.PaymentHistoryViewModel
import com.example.subtrack.viewmodel.subscription.SubscriptionDetailUiState
import com.example.subtrack.viewmodel.subscription.SubscriptionDetailViewModel

// Detail satu langganan: ringkasan, informasi lengkap, dan riwayat pembayaran.
// onEdit menerima id langganan; onDone menerima pesan (@StringRes) setelah hapus berhasil.
// onAddPayment menerima id langganan; onEditPayment menerima id langganan dan id pembayaran.
// resultMessage = pesan dari form (langganan/pembayaran) yang baru ditutup; data dimuat ulang lalu pesan ditampilkan.
@Composable
fun SubscriptionDetailScreen(
    onBack: () -> Unit,
    onEdit: (Int) -> Unit,
    onAddPayment: (Int) -> Unit,
    onEditPayment: (Int, Int) -> Unit,
    onDone: (Int) -> Unit,
    @StringRes resultMessage: Int?,
    onResultMessageHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SubscriptionDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
    historyViewModel: PaymentHistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val state = viewModel.uiState

    // Hapus berhasil -> tutup detail dan kirim pesan ke daftar
    LaunchedEffect(viewModel.doneMessage) {
        viewModel.doneMessage?.let(onDone)
    }

    // Kembali dari form ubah langganan atau form pembayaran -> tampilkan pesan, muat ulang detail dan riwayat
    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            viewModel.receiveResult(resultMessage)
            historyViewModel.reload()
            onResultMessageHandled()
        }
    }

    val messageText = viewModel.message?.text()
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.clearMessage()
        }
    }

    // Pesan dari riwayat pembayaran (hapus berhasil/gagal)
    val historyMessageText = historyViewModel.message?.text()
    LaunchedEffect(historyMessageText) {
        if (historyMessageText != null) {
            snackbarHostState.showSnackbar(historyMessageText)
            historyViewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            SubTrackTopAppBar(
                titleRes = R.string.title_subscription_detail,
                onBack = onBack,
                actions = {
                    // Tombol aksi hanya muncul setelah data berhasil dimuat
                    if (state is SubscriptionDetailUiState.Success) {
                        TopAppBarAction(
                            icon = Icons.Filled.Edit,
                            contentDescriptionRes = R.string.cd_edit,
                            onClick = { onEdit(state.subscription.id) },
                            enabled = !viewModel.isDeleting
                        )
                        if (viewModel.isDeleting) {
                            CircularProgressIndicator(
                                strokeWidth = dimensionResource(R.dimen.progress_stroke),
                                modifier = Modifier
                                    .padding(dimensionResource(R.dimen.padding_medium))
                                    .size(dimensionResource(R.dimen.icon_small))
                            )
                        } else {
                            TopAppBarAction(
                                icon = Icons.Filled.DeleteOutline,
                                contentDescriptionRes = R.string.cd_delete,
                                onClick = viewModel::openDeleteDialog
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (state) {
            is SubscriptionDetailUiState.Loading -> DetailSkeleton(modifier = contentModifier)
            is SubscriptionDetailUiState.Error -> ErrorView(
                message = state.message.text(),
                onRetry = viewModel::load,
                modifier = contentModifier
            )
            is SubscriptionDetailUiState.Success -> DetailContent(
                subscription = state.subscription,
                paymentHistory = {
                    PaymentHistorySection(
                        viewModel = historyViewModel,
                        onAdd = { onAddPayment(state.subscription.id) },
                        onEdit = { paymentId -> onEditPayment(state.subscription.id, paymentId) }
                    )
                },
                modifier = contentModifier
            )
        }
    }

    val subscription = (state as? SubscriptionDetailUiState.Success)?.subscription
    if (viewModel.showDeleteDialog && subscription != null) {
        ConfirmDialog(
            message = stringResource(R.string.confirm_delete_subscription, subscription.service?.name ?: subscription.planName),
            onConfirm = viewModel::delete,
            onCancel = viewModel::closeDeleteDialog
        )
    }
}

@Composable
private fun DetailContent(
    subscription: Subscription,
    paymentHistory: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(R.dimen.padding_medium))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large)),
            modifier = Modifier.widthIn(max = dimensionResource(R.dimen.form_max_width))
        ) {
            SummaryCard(subscription)
            InfoCard(subscription)
            paymentHistory()
        }
    }
}

// Ringkasan di atas: layanan, status, harga per siklus, lalu tagihan berikutnya dan penandanya
@Composable
private fun SummaryCard(subscription: Subscription) {
    val service = subscription.service
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large)),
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
                        style = MaterialTheme.typography.titleLarge
                    )
                    service?.let {
                        Text(
                            text = stringResource(it.category.label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SubscriptionStatusChip(status = subscription.status)
            }
            Column {
                Text(text = rupiahText(subscription.price), style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = stringResource(subscription.billingCycle.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_next_bill),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = subscription.nextBillingDate?.let { displayDate(it) }
                            ?: stringResource(R.string.empty_value),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                billMark(subscription.status, subscription.nextBillingDate)?.let { BillMarkChip(mark = it) }
            }
        }
    }
}

// Field lain yang belum tampil di ringkasan, dalam bentuk baris label: nilai
@Composable
private fun InfoCard(subscription: Subscription) {
    val emptyValue = stringResource(R.string.empty_value)
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))) {
            Text(
                text = stringResource(R.string.label_subscription_info),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = dimensionResource(R.dimen.padding_small))
            )
            InfoRow(R.string.label_plan_name, subscription.planName)
            InfoRow(R.string.label_start_date, displayDate(subscription.startDate))
            InfoRow(
                R.string.label_payment_method,
                subscription.paymentMethod?.takeIf { it.isNotBlank() } ?: emptyValue
            )
            InfoRow(
                R.string.label_notes,
                subscription.notes?.takeIf { it.isNotBlank() } ?: emptyValue,
                showDivider = false
            )
        }
    }
}
