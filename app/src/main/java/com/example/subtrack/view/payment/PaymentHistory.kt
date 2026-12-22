package com.example.subtrack.view.payment

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.example.subtrack.R
import com.example.subtrack.model.dto.Payment
import com.example.subtrack.model.dto.PaymentList
import com.example.subtrack.util.displayDate
import com.example.subtrack.util.displayMonth
import com.example.subtrack.util.rupiahText
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.ChoiceField
import com.example.subtrack.view.components.ConfirmDialog
import com.example.subtrack.view.components.SearchField
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.payment.PaymentHistoryUiState
import com.example.subtrack.viewmodel.payment.PaymentHistoryViewModel
import java.io.File

// Bagian riwayat pembayaran di layar detail langganan: tombol catat, pencarian, filter bulan, total, dan daftar.
// Daftar memakai Column biasa (bukan LazyColumn) karena berada di dalam layar detail yang sudah bisa di-scroll.
// onEdit menerima id pembayaran.
@Composable
fun PaymentHistorySection(
    viewModel: PaymentHistoryViewModel,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.title_payments),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(shape = MaterialTheme.shapes.small, onClick = onAdd) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(dimensionResource(R.dimen.icon_small))
                )
                Text(
                    text = stringResource(R.string.btn_add),
                    modifier = Modifier.padding(start = dimensionResource(R.dimen.padding_small))
                )
            }
        }

        val state = viewModel.uiState
        // Pencarian disembunyikan selama memang belum ada pembayaran
        val hasFilter = viewModel.keyword.isNotEmpty() || viewModel.month != null
        val success = state as? PaymentHistoryUiState.Success
        if (hasFilter || (success != null && (success.isFiltered || success.history.payments.isNotEmpty()))) {
            SearchField(
                value = viewModel.keyword,
                onValueChange = viewModel::onKeywordChange,
                hintRes = R.string.hint_search_payments,
                horizontalPadding = dimensionResource(R.dimen.padding_none)
            )
            ChoiceField(
                options = viewModel.monthOptions,
                selected = viewModel.month,
                onSelect = viewModel::onMonthChange,
                labelRes = R.string.label_month,
                optionText = { displayMonth(it) },
                emptyOptionRes = R.string.label_all_months,
                onSelectNone = { viewModel.onMonthChange(null) }
            )
        }

        when (state) {
            is PaymentHistoryUiState.Loading -> StatusBox {
                CircularProgressIndicator()
            }
            is PaymentHistoryUiState.Error -> StatusBox {
                Text(
                    text = state.message.text(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(shape = MaterialTheme.shapes.small, onClick = viewModel::retry) {
                    Text(stringResource(R.string.btn_retry))
                }
            }
            is PaymentHistoryUiState.Success -> Box {
                HistoryContent(
                    history = state.history,
                    isFiltered = state.isFiltered,
                    deletingId = viewModel.deletingId,
                    onViewPhoto = viewModel::viewPhoto,
                    onEdit = { onEdit(it.id) },
                    onDelete = viewModel::requestDelete
                )
                // Indikator tipis di atas daftar lama, supaya daftar tidak berkedip atau bergeser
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

    if (viewModel.pendingDelete != null) {
        ConfirmDialog(
            message = stringResource(R.string.confirm_delete_payment),
            onConfirm = viewModel::delete,
            onCancel = viewModel::cancelDelete
        )
    }

    viewModel.viewedPhoto?.let { name ->
        ProofPhotoDialog(
            file = remember(name) { viewModel.proofFile(name) },
            onDismiss = viewModel::closePhoto
        )
    }
}

@Composable
private fun HistoryContent(
    history: PaymentList,
    isFiltered: Boolean,
    deletingId: Int?,
    onViewPhoto: (Payment) -> Unit,
    onEdit: (Payment) -> Unit,
    onDelete: (Payment) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small))) {
        val isEmpty = history.payments.isEmpty()
        // Total tetap tampil saat hasil pencarian kosong, karena berasal dari semua pembayaran
        if (!isEmpty || isFiltered) TotalCard(history = history, isFiltered = isFiltered)

        if (isEmpty) {
            StatusBox {
                Icon(
                    imageVector = if (isFiltered) Icons.Filled.SearchOff else Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(dimensionResource(R.dimen.icon_large))
                )
                Text(
                    text = stringResource(if (isFiltered) R.string.empty_search_result else R.string.empty_payments),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                history.payments.forEachIndexed { index, payment ->
                    PaymentItem(
                        payment = payment,
                        beingDeleted = payment.id == deletingId,
                        onViewPhoto = { onViewPhoto(payment) },
                        onEdit = { onEdit(payment) },
                        onDelete = { onDelete(payment) }
                    )
                    if (index < history.payments.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}

// Total dari server (jumlah semua nominal pembayaran langganan ini, tidak ikut terfilter)
@Composable
private fun TotalCard(history: PaymentList, isFiltered: Boolean) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.label_total_paid),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    // Saat difilter, jumlah item di daftar bukan jumlah pembayaran yang ditotal
                    text = if (isFiltered) stringResource(R.string.label_from_all_payments)
                    else stringResource(R.string.format_payment_count, history.payments.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = rupiahText(history.total),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

// Satu baris pembayaran. Baris yang punya foto bukti bisa diketuk untuk melihat fotonya.
@Composable
private fun PaymentItem(
    payment: Payment,
    beingDeleted: Boolean,
    onViewPhoto: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val hasProof = payment.validProofFileName != null
    val date = displayDate(payment.paidAt)
    val method = payment.method?.takeIf { it.isNotBlank() }

    ListItem(
        headlineContent = { Text(rupiahText(payment.amount)) },
        supportingContent = {
            Column {
                Text(
                    if (method != null) stringResource(R.string.format_date_and_method, date, method) else date
                )
                payment.note?.takeIf { it.isNotBlank() }?.let { notes ->
                    Text(text = notes, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        leadingContent = {
            if (hasProof) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = stringResource(R.string.cd_has_proof),
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        },
        trailingContent = {
            if (beingDeleted) {
                CircularProgressIndicator(
                    strokeWidth = dimensionResource(R.dimen.progress_stroke),
                    modifier = Modifier.size(dimensionResource(R.dimen.icon_medium))
                )
            } else {
                PaymentMenu(onEdit = onEdit, onDelete = onDelete)
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (hasProof && !beingDeleted) {
            Modifier.clickable(onClickLabel = stringResource(R.string.cd_view_proof), onClick = onViewPhoto)
        } else {
            Modifier
        }
    )
}

// Menu titik tiga: ubah atau hapus pembayaran
@Composable
private fun PaymentMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.cd_more_menu))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.btn_edit)) },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.btn_delete), color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = {
                    expanded = false
                    onDelete()
                }
            )
        }
    }
}

// Kotak berbingkai untuk loading, error, dan kosong
@Composable
private fun StatusBox(content: @Composable () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.padding_large))
        ) {
            content()
        }
    }
}

// Foto bukti ukuran besar (layar penuh). file null = foto tidak ada di perangkat ini.
@Composable
private fun ProofPhotoDialog(file: File?, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .clickable(onClick = onDismiss)
        ) {
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = stringResource(R.string.cd_payment_proof),
                    contentScale = ContentScale.Fit,
                    error = rememberVectorPainter(Icons.Filled.BrokenImage),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(dimensionResource(R.dimen.padding_medium))
                )
            } else {
                Text(
                    text = stringResource(R.string.msg_proof_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(dimensionResource(R.dimen.padding_large))
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(dimensionResource(R.dimen.padding_small))
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        }
    }
}
