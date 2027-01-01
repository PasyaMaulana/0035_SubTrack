package com.example.subtrack.view.member

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.util.todayDate
import com.example.subtrack.view.components.DateField
import com.example.subtrack.view.components.EnumChoiceField
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.FormTextField
import com.example.subtrack.view.components.LoadingView
import com.example.subtrack.view.components.MoneyField
import com.example.subtrack.view.components.PrimaryButton
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.member.MemberField
import com.example.subtrack.viewmodel.member.MemberFormLoadState
import com.example.subtrack.viewmodel.member.MemberFormViewModel

// Form tambah/ubah anggota grup patungan.
// onDone menerima pesan (@StringRes) untuk ditampilkan di layar detail grup.
@Composable
fun MemberFormScreen(
    onBack: () -> Unit,
    onDone: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MemberFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.doneMessage) {
        uiState.doneMessage?.let(onDone)
    }

    // Error simpan, termasuk 409 grup penuh dari server
    val messageText = uiState.message?.text()
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            SubTrackTopAppBar(
                titleRes = if (viewModel.isEditMode) R.string.title_edit_member else R.string.title_add_member,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (val load = viewModel.loadState) {
            is MemberFormLoadState.Loading -> LoadingView(modifier = contentModifier)
            is MemberFormLoadState.Error -> ErrorView(
                message = load.message.text(),
                onRetry = viewModel::loadData,
                modifier = contentModifier
            )
            is MemberFormLoadState.Ready -> MemberFormContent(viewModel = viewModel, modifier = contentModifier)
        }
    }
}

@Composable
private fun MemberFormContent(viewModel: MemberFormViewModel, modifier: Modifier = Modifier) {
    val uiState = viewModel.uiState
    val focusManager = LocalFocusManager.current
    val inputEnabled = !uiState.isSaving
    val errorServer = uiState.errorServer
    val errorLocal = uiState.errorLocal

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(R.dimen.padding_medium))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
            modifier = Modifier.widthIn(max = dimensionResource(R.dimen.form_max_width))
        ) {
            FormTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                labelRes = R.string.label_member_name,
                errorServer = errorServer[MemberField.NAME],
                errorRes = errorLocal[MemberField.NAME],
                enabled = inputEnabled
            )
            FormTextField(
                value = uiState.contact,
                onValueChange = viewModel::onContactChange,
                labelRes = R.string.label_contact,
                errorServer = errorServer[MemberField.CONTACT],
                errorRes = errorLocal[MemberField.CONTACT],
                supportingRes = R.string.hint_contact,
                enabled = inputEnabled
            )
            // Saat tambah boleh kosong: server memakai total biaya dibagi maksimal anggota
            MoneyField(
                value = uiState.dues,
                onValueChange = viewModel::onDuesChange,
                labelRes = R.string.label_dues,
                errorServer = errorServer[MemberField.DUES],
                errorRes = errorLocal[MemberField.DUES],
                supportingRes = if (viewModel.isEditMode) null else R.string.hint_dues,
                enabled = inputEnabled
            )
            EnumChoiceField(
                selected = uiState.status,
                onSelect = viewModel::onStatusChange,
                labelRes = R.string.label_dues_status,
                errorServer = errorServer[MemberField.STATUS],
                enabled = inputEnabled
            )
            // Tanggal bayar hanya berlaku untuk anggota yang sudah lunas
            if (uiState.status == DuesStatus.LUNAS) {
                DateField(
                    value = uiState.paymentDate,
                    onValueChange = viewModel::onPaymentDateChange,
                    labelRes = R.string.label_payment_date,
                    maxDate = todayDate(),
                    errorServer = errorServer[MemberField.DATE],
                    errorRes = errorLocal[MemberField.DATE],
                    supportingRes = R.string.hint_member_payment_date,
                    enabled = inputEnabled,
                    allowEmpty = true
                )
            }
            FormTextField(
                value = uiState.notes,
                onValueChange = viewModel::onNotesChange,
                labelRes = R.string.label_notes,
                errorServer = errorServer[MemberField.NOTES],
                errorRes = errorLocal[MemberField.NOTES],
                enabled = inputEnabled,
                singleLine = false,
                minLines = NOTES_LINES,
                imeAction = ImeAction.Default
            )
            PrimaryButton(
                textRes = R.string.btn_save,
                isLoading = uiState.isSaving,
                onClick = {
                    focusManager.clearFocus()
                    viewModel.save()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// Tinggi awal field catatan (jumlah baris)
private const val NOTES_LINES = 3
