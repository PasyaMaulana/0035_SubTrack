package com.example.subtrack.view.group

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.Group
import com.example.subtrack.util.rupiahText
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.ConfirmDialog
import com.example.subtrack.view.components.DetailSkeleton
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.InfoRow
import com.example.subtrack.view.components.InitialAvatar
import com.example.subtrack.view.components.KeyFigure
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.TopAppBarAction
import com.example.subtrack.view.components.text
import com.example.subtrack.view.member.MemberSection
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.group.GroupDetailUiState
import com.example.subtrack.viewmodel.group.GroupDetailViewModel
import com.example.subtrack.viewmodel.member.MemberListUiState
import com.example.subtrack.viewmodel.member.MemberListViewModel

// Detail satu grup patungan: ringkasan iuran, informasi grup, dan daftar anggota.
// onEdit dan onAddMember menerima id grup; onEditMember menerima id grup dan id anggota.
// onMemberChanged dipanggil saat status iuran diubah, anggota dihapus, atau periode baru dimulai di layar ini.
// onDone menerima pesan (@StringRes) setelah hapus grup berhasil.
// resultMessage = pesan dari form (grup/anggota) yang baru ditutup; detail dan anggota dimuat ulang lalu pesan ditampilkan.
@Composable
fun GroupDetailScreen(
    onBack: () -> Unit,
    onEdit: (Int) -> Unit,
    onAddMember: (Int) -> Unit,
    onEditMember: (Int, Int) -> Unit,
    onMemberChanged: () -> Unit,
    onDone: (Int) -> Unit,
    @StringRes resultMessage: Int?,
    onResultMessageHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GroupDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
    memberViewModel: MemberListViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val state = viewModel.uiState

    // Hapus berhasil -> tutup detail dan kirim pesan ke daftar
    LaunchedEffect(viewModel.doneMessage) {
        viewModel.doneMessage?.let(onDone)
    }

    // Kembali dari form ubah grup atau form anggota -> tampilkan pesan, muat ulang detail dan anggota
    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            viewModel.receiveResult(resultMessage)
            memberViewModel.reload()
            onResultMessageHandled()
        }
    }

    // Anggota berubah di layar ini (status iuran / hapus) -> muat ulang summary supaya progres iuran ikut berubah
    LaunchedEffect(memberViewModel.hasChanges) {
        if (memberViewModel.hasChanges) {
            viewModel.reload()
            onMemberChanged()
            memberViewModel.changesHandled()
        }
    }

    // Periode baru dimulai -> status semua anggota berubah di server, muat ulang daftar anggota
    LaunchedEffect(viewModel.newPeriodStarted) {
        if (viewModel.newPeriodStarted) {
            memberViewModel.reload()
            onMemberChanged()
            viewModel.newPeriodHandled()
        }
    }

    val messageText = viewModel.message?.text()
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.clearMessage()
        }
    }

    // Pesan dari daftar anggota (ubah status atau hapus)
    val memberMessageText = memberViewModel.message?.text()
    LaunchedEffect(memberMessageText) {
        if (memberMessageText != null) {
            snackbarHostState.showSnackbar(memberMessageText)
            memberViewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            SubTrackTopAppBar(
                titleRes = R.string.title_group_detail,
                onBack = onBack,
                actions = {
                    // Tombol aksi hanya muncul setelah data berhasil dimuat
                    if (state is GroupDetailUiState.Success) {
                        TopAppBarAction(
                            icon = Icons.Filled.Edit,
                            contentDescriptionRes = R.string.cd_edit,
                            onClick = { onEdit(state.group.id) },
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
            is GroupDetailUiState.Loading -> DetailSkeleton(modifier = contentModifier)
            is GroupDetailUiState.Error -> ErrorView(
                message = state.message.text(),
                onRetry = viewModel::load,
                modifier = contentModifier
            )
            is GroupDetailUiState.Success -> GroupDetailContent(
                group = state.group,
                isStartingPeriod = viewModel.isStartingPeriod,
                // Nonaktif jika belum ada anggota atau masih ada request lain yang berjalan
                canStartPeriod = state.group.summary.memberCount > 0 && !viewModel.isStartingPeriod &&
                    !viewModel.isDeleting && memberViewModel.processingId == null,
                onStartPeriod = viewModel::openNewPeriodDialog,
                memberSection = {
                    // Jumlah anggota dari daftar terbaru; selama daftar belum termuat atau sedang
                    // difilter pakai summary grup, supaya jumlahnya tidak ikut terfilter
                    val items = (memberViewModel.uiState as? MemberListUiState.Success)?.takeIf { !it.isFiltered }
                    MemberSection(
                        viewModel = memberViewModel,
                        memberCount = items?.member?.size ?: state.group.summary.memberCount,
                        maxMembers = state.group.maxMembers,
                        onAdd = { onAddMember(state.group.id) },
                        onEdit = { memberId -> onEditMember(state.group.id, memberId) }
                    )
                },
                modifier = contentModifier
            )
        }
    }

    val group = (state as? GroupDetailUiState.Success)?.group
    if (viewModel.showDeleteDialog && group != null) {
        ConfirmDialog(
            message = stringResource(R.string.confirm_delete_group, group.name),
            onConfirm = viewModel::delete,
            onCancel = viewModel::closeDeleteDialog
        )
    }
    if (viewModel.showNewPeriodDialog) {
        ConfirmDialog(
            message = stringResource(R.string.confirm_new_period_message),
            onConfirm = viewModel::startNewPeriod,
            onCancel = viewModel::closeNewPeriodDialog,
            titleRes = R.string.confirm_new_period_title,
            confirmRes = R.string.btn_start,
            icon = Icons.Filled.Autorenew,
            // Merah hanya untuk hapus dan keluar
            dangerous = false
        )
    }
}

@Composable
private fun GroupDetailContent(
    group: Group,
    isStartingPeriod: Boolean,
    canStartPeriod: Boolean,
    onStartPeriod: () -> Unit,
    memberSection: @Composable () -> Unit,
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
            DuesSummaryCard(group) {
                NewPeriodButton(isLoading = isStartingPeriod, enabled = canStartPeriod, onClick = onStartPeriod)
            }
            GroupInfoCard(group)
            memberSection()
        }
    }
}

// Aksi sekunder: mulai periode iuran baru. Selama request berjalan ikonnya diganti indikator loading
@Composable
private fun NewPeriodButton(isLoading: Boolean, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = dimensionResource(R.dimen.progress_stroke),
                modifier = Modifier.size(dimensionResource(R.dimen.icon_small))
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Autorenew,
                contentDescription = null,
                modifier = Modifier.size(dimensionResource(R.dimen.icon_small))
            )
        }
        Text(
            text = stringResource(R.string.btn_new_period),
            modifier = Modifier.padding(start = dimensionResource(R.dimen.padding_small))
        )
    }
}

// Ringkasan di atas: grup dan layanannya, lalu terkumpul dan sisa sebagai angka utama beserta bar progres.
// Data pendukung dari summary ditulis sebagai baris di bawahnya. action = tombol di bagian bawah kartu.
@Composable
private fun DuesSummaryCard(group: Group, action: @Composable () -> Unit) {
    val summary = group.summary
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large)),
            modifier = Modifier.padding(
                start = dimensionResource(R.dimen.padding_medium),
                end = dimensionResource(R.dimen.padding_medium),
                top = dimensionResource(R.dimen.padding_medium),
                bottom = dimensionResource(R.dimen.padding_small)
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))
            ) {
                InitialAvatar(name = group.service?.name ?: group.name, category = group.service?.category)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = group.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = group.service?.name ?: stringResource(R.string.empty_value),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))) {
                Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))) {
                    KeyFigure(R.string.label_collected, rupiahText(summary.collected), Modifier.weight(1f))
                    KeyFigure(R.string.label_remaining, rupiahText(summary.remaining), Modifier.weight(1f))
                }
                DuesProgress(group = group)
            }
            Column {
                InfoRow(
                    R.string.label_member_count,
                    stringResource(R.string.format_member_count, summary.memberCount, group.maxMembers)
                )
                InfoRow(
                    R.string.label_paid_members,
                    stringResource(R.string.format_paid_count, summary.paidCount, summary.memberCount)
                )
                InfoRow(R.string.label_suggested_dues, rupiahText(summary.suggestedShare), showDivider = false)
                Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxWidth()) { action() }
            }
        }
    }
}

// Data grup lain yang belum tampil di ringkasan, dalam bentuk baris label: nilai
@Composable
private fun GroupInfoCard(group: Group) {
    val emptyValue = stringResource(R.string.empty_value)
    // Langganan terkait ditampilkan nama paketnya (response grup tidak menyertakan harga)
    val subscription = group.subscription?.let { it.planName ?: emptyValue } ?: stringResource(R.string.label_no_subscription)
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))) {
            Text(
                text = stringResource(R.string.label_group_info),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = dimensionResource(R.dimen.padding_small))
            )
            InfoRow(R.string.label_total_cost, rupiahText(group.totalCost))
            InfoRow(R.string.label_cycle, stringResource(group.billingCycle.label))
            InfoRow(
                R.string.label_due_date,
                stringResource(R.string.format_day_of_month, group.dueDay)
            )
            InfoRow(R.string.label_linked_subscription_short, subscription)
            InfoRow(
                R.string.label_description,
                group.description?.takeIf { it.isNotBlank() } ?: emptyValue,
                showDivider = false
            )
        }
    }
}
