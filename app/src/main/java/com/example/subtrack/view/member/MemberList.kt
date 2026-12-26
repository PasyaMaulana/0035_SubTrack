package com.example.subtrack.view.member

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.example.subtrack.R
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.util.displayDate
import com.example.subtrack.util.rupiahText
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.ConfirmDialog
import com.example.subtrack.view.components.DuesStatusChip
import com.example.subtrack.view.components.FilterChipRow
import com.example.subtrack.view.components.InitialAvatar
import com.example.subtrack.view.components.SearchField
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.member.MemberListUiState
import com.example.subtrack.viewmodel.member.MemberListViewModel

// Bagian anggota di layar detail grup: tombol tambah, keterangan grup penuh, pencarian, filter, dan daftar anggota.
// Daftar memakai Column biasa (bukan LazyColumn) karena berada di dalam layar detail yang sudah bisa di-scroll.
// memberCount dan maxMembers dipakai untuk menonaktifkan tombol tambah saat grup penuh.
// onEdit menerima id anggota.
@Composable
fun MemberSection(
    viewModel: MemberListViewModel,
    memberCount: Int,
    maxMembers: Int,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFull = memberCount >= maxMembers
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.title_members),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.format_member_count, memberCount, maxMembers),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(shape = MaterialTheme.shapes.small, onClick = onAdd, enabled = !isFull) {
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

        // Keterangan kenapa tombol tambah nonaktif
        if (isFull) GroupFullNotice(memberCount = memberCount, maxMembers = maxMembers)

        val state = viewModel.uiState
        // Pencarian disembunyikan selama grup memang belum punya anggota
        val hasFilter = viewModel.keyword.isNotEmpty() || viewModel.statusFilter != null
        val success = state as? MemberListUiState.Success
        if (hasFilter || (success != null && (success.isFiltered || success.member.isNotEmpty()))) {
            val noPadding = dimensionResource(R.dimen.padding_none)
            SearchField(
                value = viewModel.keyword,
                onValueChange = viewModel::onKeywordChange,
                hintRes = R.string.hint_search_members,
                horizontalPadding = noPadding
            )
            FilterChipRow(
                options = DuesStatus.entries,
                selected = viewModel.statusFilter,
                onSelect = viewModel::onStatusFilterChange,
                horizontalPadding = noPadding
            )
        }

        when (state) {
            is MemberListUiState.Loading -> StatusBox {
                CircularProgressIndicator()
            }
            is MemberListUiState.Error -> StatusBox {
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
            is MemberListUiState.Success -> Box {
                MemberListContent(
                    member = state.member,
                    isFiltered = state.isFiltered,
                    processingId = viewModel.processingId,
                    onChangeStatus = viewModel::changeStatus,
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

    viewModel.pendingDelete?.let { member ->
        ConfirmDialog(
            message = stringResource(R.string.confirm_delete_member, member.memberName),
            onConfirm = viewModel::delete,
            onCancel = viewModel::cancelDelete
        )
    }
}

@Composable
private fun GroupFullNotice(memberCount: Int, maxMembers: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small))
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(dimensionResource(R.dimen.icon_small))
        )
        Text(
            text = stringResource(R.string.msg_group_full_cannot_add, memberCount, maxMembers),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MemberListContent(
    member: List<Member>,
    isFiltered: Boolean,
    processingId: Int?,
    onChangeStatus: (Member) -> Unit,
    onEdit: (Member) -> Unit,
    onDelete: (Member) -> Unit
) {
    if (member.isEmpty()) {
        StatusBox {
            Icon(
                imageVector = if (isFiltered) Icons.Filled.SearchOff else Icons.Filled.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(dimensionResource(R.dimen.icon_large))
            )
            Text(
                text = stringResource(if (isFiltered) R.string.empty_search_result else R.string.empty_members),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        member.forEachIndexed { index, item ->
            MemberItem(
                member = item,
                beingProcessed = item.id == processingId,
                // Selama satu anggota diproses, aksi anggota lain ikut dinonaktifkan
                actionsEnabled = processingId == null,
                onChangeStatus = { onChangeStatus(item) },
                onEdit = { onEdit(item) },
                onDelete = { onDelete(item) }
            )
            if (index < member.lastIndex) HorizontalDivider()
        }
    }
}

// Satu anggota: nama, kontak, catatan, iuran, status, tombol tandai/batal lunas, dan menu ubah/hapus
@Composable
private fun MemberItem(
    member: Member,
    beingProcessed: Boolean,
    actionsEnabled: Boolean,
    onChangeStatus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isPaid = member.duesStatus == DuesStatus.LUNAS
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = dimensionResource(R.dimen.padding_medium),
                top = dimensionResource(R.dimen.padding_small),
                bottom = dimensionResource(R.dimen.padding_small)
            )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(
                name = member.memberName,
                shape = CircleShape,
                modifier = Modifier.padding(end = dimensionResource(R.dimen.spacing_medium))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = member.memberName, style = MaterialTheme.typography.titleSmall)
                member.contact?.takeIf { it.isNotBlank() }?.let { contact ->
                    Text(
                        text = contact,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            MemberMenu(enabled = actionsEnabled, onEdit = onEdit, onDelete = onDelete)
        }

        // Iuran dan status di kiri, tombol tandai/batal lunas di kanan
        Row(verticalAlignment = Alignment.CenterVertically) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = rupiahText(member.shareAmount),
                    style = MaterialTheme.typography.titleMedium
                )
                DuesStatusChip(status = member.duesStatus)
            }
            Box(modifier = Modifier.padding(end = dimensionResource(R.dimen.padding_small))) {
                if (beingProcessed) {
                    CircularProgressIndicator(
                        strokeWidth = dimensionResource(R.dimen.progress_stroke),
                        modifier = Modifier
                            .padding(dimensionResource(R.dimen.padding_small))
                            .size(dimensionResource(R.dimen.icon_medium))
                    )
                } else if (isPaid) {
                    StatusButton(Icons.AutoMirrored.Filled.Undo, R.string.btn_unmark_paid, actionsEnabled, onChangeStatus)
                } else {
                    StatusButton(Icons.Filled.CheckCircle, R.string.btn_mark_paid, actionsEnabled, onChangeStatus)
                }
            }
        }

        if (isPaid && member.paidAt != null) {
            Text(
                text = stringResource(R.string.format_paid_on_date, displayDate(member.paidAt)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        member.note?.takeIf { it.isNotBlank() }?.let { notes ->
            Text(
                text = notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = dimensionResource(R.dimen.padding_medium))
            )
        }
    }
}

// Tombol teks kecil untuk tandai lunas / batal lunas
@Composable
private fun StatusButton(icon: ImageVector, @StringRes textRes: Int, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(end = dimensionResource(R.dimen.padding_small))
                .size(dimensionResource(R.dimen.icon_small))
        )
        Text(stringResource(textRes))
    }
}

// Menu titik tiga: ubah atau hapus anggota
@Composable
private fun MemberMenu(enabled: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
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
