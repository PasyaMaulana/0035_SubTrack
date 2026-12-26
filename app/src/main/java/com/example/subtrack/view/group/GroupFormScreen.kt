package com.example.subtrack.view.group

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.view.components.ChoiceField
import com.example.subtrack.view.components.EnumChoiceField
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.FormTextField
import com.example.subtrack.view.components.LoadingView
import com.example.subtrack.view.components.MoneyField
import com.example.subtrack.view.components.PrimaryButton
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.group.GroupField
import com.example.subtrack.viewmodel.group.GroupFormLoadState
import com.example.subtrack.viewmodel.group.GroupFormViewModel

// Form tambah/ubah grup patungan.
// onDone menerima pesan (@StringRes) untuk ditampilkan di layar sebelumnya.
@Composable
fun GroupFormScreen(
    onBack: () -> Unit,
    onDone: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GroupFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }

    // Simpan berhasil -> tutup form dan kirim pesan ke layar sebelumnya
    LaunchedEffect(uiState.doneMessage) {
        uiState.doneMessage?.let(onDone)
    }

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
                titleRes = if (viewModel.isEditMode) R.string.title_edit_group else R.string.title_add_group,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (val load = viewModel.loadState) {
            is GroupFormLoadState.Loading -> LoadingView(modifier = contentModifier)
            is GroupFormLoadState.Error -> ErrorView(
                message = load.message.text(),
                onRetry = viewModel::loadData,
                modifier = contentModifier
            )
            is GroupFormLoadState.Ready -> GroupFormContent(viewModel = viewModel, modifier = contentModifier)
        }
    }
}

@Composable
private fun GroupFormContent(viewModel: GroupFormViewModel, modifier: Modifier = Modifier) {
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
            // Langganan di atas: memilihnya mengisi layanan dan total biaya otomatis
            ChoiceField(
                options = uiState.subscriptionList,
                selected = uiState.selectedSubscription,
                onSelect = viewModel::onSubscriptionChange,
                labelRes = R.string.label_linked_subscription,
                optionText = { subscription ->
                    stringResource(
                        R.string.format_subscription_option,
                        subscription.service?.name ?: stringResource(R.string.empty_value),
                        subscription.planName
                    )
                },
                errorServer = errorServer[GroupField.SUBSCRIPTION],
                errorRes = errorLocal[GroupField.SUBSCRIPTION],
                supportingRes = R.string.hint_linked_subscription,
                enabled = inputEnabled,
                emptyOptionRes = R.string.label_no_subscription,
                onSelectNone = viewModel::onWithoutSubscription
            )
            ChoiceField(
                options = uiState.serviceList,
                selected = uiState.selectedService,
                onSelect = viewModel::onServiceChange,
                labelRes = R.string.label_service,
                optionText = { it.name },
                errorServer = errorServer[GroupField.SERVICE],
                errorRes = errorLocal[GroupField.SERVICE],
                supportingRes = if (uiState.serviceList.isEmpty()) R.string.hint_no_services else null,
                enabled = inputEnabled
            )
            FormTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                labelRes = R.string.label_group_name,
                errorServer = errorServer[GroupField.NAME],
                errorRes = errorLocal[GroupField.NAME],
                enabled = inputEnabled
            )
            MoneyField(
                value = uiState.totalCost,
                onValueChange = viewModel::onTotalCostChange,
                labelRes = R.string.label_total_cost,
                errorServer = errorServer[GroupField.TOTAL],
                errorRes = errorLocal[GroupField.TOTAL],
                enabled = inputEnabled
            )
            EnumChoiceField<BillingCycle>(
                selected = uiState.cycle,
                onSelect = viewModel::onCycleChange,
                labelRes = R.string.label_cycle,
                errorServer = errorServer[GroupField.CYCLE],
                errorRes = errorLocal[GroupField.CYCLE],
                enabled = inputEnabled
            )
            FormTextField(
                value = uiState.dueDay,
                onValueChange = viewModel::onDueDayChange,
                labelRes = R.string.label_due_day,
                errorServer = errorServer[GroupField.DUE_DAY],
                errorRes = errorLocal[GroupField.DUE_DAY],
                supportingRes = R.string.hint_due_day,
                enabled = inputEnabled,
                keyboardType = KeyboardType.Number
            )
            FormTextField(
                value = uiState.maxMembers,
                onValueChange = viewModel::onMaxMembersChange,
                labelRes = R.string.label_max_members,
                errorServer = errorServer[GroupField.MAX_MEMBERS],
                errorRes = errorLocal[GroupField.MAX_MEMBERS],
                supportingRes = R.string.hint_max_members,
                enabled = inputEnabled,
                keyboardType = KeyboardType.Number
            )
            FormTextField(
                value = uiState.description,
                onValueChange = viewModel::onDescriptionChange,
                labelRes = R.string.label_description,
                errorServer = errorServer[GroupField.DESCRIPTION],
                errorRes = errorLocal[GroupField.DESCRIPTION],
                enabled = inputEnabled,
                singleLine = false,
                minLines = DESCRIPTION_LINES,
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

// Tinggi awal field deskripsi (jumlah baris)
private const val DESCRIPTION_LINES = 3
