package com.example.subtrack.view.subscription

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
import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.util.MIN_DATE
import com.example.subtrack.util.maxPlanDate
import com.example.subtrack.view.components.ChoiceField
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
import com.example.subtrack.viewmodel.subscription.SubscriptionField
import com.example.subtrack.viewmodel.subscription.SubscriptionFormLoadState
import com.example.subtrack.viewmodel.subscription.SubscriptionFormViewModel

// Form tambah/ubah langganan (user). Status hanya bisa diubah di mode ubah;
// saat tambah, langganan baru selalu berstatus aktif.
// onDone menerima pesan (@StringRes) untuk ditampilkan di layar sebelumnya.
@Composable
fun SubscriptionFormScreen(
    onBack: () -> Unit,
    onDone: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SubscriptionFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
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
                titleRes = if (viewModel.isEditMode) R.string.title_edit_subscription else R.string.title_add_subscription,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (val load = viewModel.loadState) {
            is SubscriptionFormLoadState.Loading -> LoadingView(modifier = contentModifier)
            is SubscriptionFormLoadState.Error -> ErrorView(
                message = load.message.text(),
                onRetry = viewModel::loadData,
                modifier = contentModifier
            )
            is SubscriptionFormLoadState.Ready -> SubscriptionFormContent(viewModel = viewModel, modifier = contentModifier)
        }
    }
}

@Composable
private fun SubscriptionFormContent(viewModel: SubscriptionFormViewModel, modifier: Modifier = Modifier) {
    val uiState = viewModel.uiState
    val focusManager = LocalFocusManager.current
    val inputEnabled = !uiState.isSaving
    // Error yang ditampilkan per field: server didahulukan oleh komponen field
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
            ChoiceField(
                options = uiState.serviceList,
                selected = uiState.selectedService,
                onSelect = viewModel::onServiceChange,
                labelRes = R.string.label_service,
                optionText = { it.name },
                errorServer = errorServer[SubscriptionField.SERVICE],
                errorRes = errorLocal[SubscriptionField.SERVICE],
                supportingRes = if (uiState.serviceList.isEmpty()) R.string.hint_no_services else null,
                enabled = inputEnabled
            )
            FormTextField(
                value = uiState.planName,
                onValueChange = viewModel::onPlanNameChange,
                labelRes = R.string.label_plan_name,
                errorServer = errorServer[SubscriptionField.PLAN],
                errorRes = errorLocal[SubscriptionField.PLAN],
                enabled = inputEnabled
            )
            MoneyField(
                value = uiState.price,
                onValueChange = viewModel::onPriceChange,
                labelRes = R.string.label_price,
                errorServer = errorServer[SubscriptionField.PRICE],
                errorRes = errorLocal[SubscriptionField.PRICE],
                supportingRes = R.string.hint_price,
                enabled = inputEnabled
            )
            EnumChoiceField<BillingCycle>(
                selected = uiState.cycle,
                onSelect = viewModel::onCycleChange,
                labelRes = R.string.label_cycle,
                errorServer = errorServer[SubscriptionField.CYCLE],
                errorRes = errorLocal[SubscriptionField.CYCLE],
                enabled = inputEnabled
            )
            DateField(
                value = uiState.startDate,
                onValueChange = viewModel::onStartDateChange,
                labelRes = R.string.label_start_date,
                maxDate = maxPlanDate(),
                errorServer = errorServer[SubscriptionField.START_DATE],
                errorRes = errorLocal[SubscriptionField.START_DATE],
                enabled = inputEnabled
            )
            val billingRange = viewModel.billingRange()
            // Saat tambah boleh dikosongkan (dihitung server). Saat ubah server tidak menghitung ulang,
            // jadi tanggal lama wajib tetap ada dan tidak bisa dikosongkan.
            DateField(
                value = uiState.nextBilling,
                onValueChange = viewModel::onNextBillingChange,
                labelRes = R.string.label_next_bill,
                // Hanya tanggal di sekitar jadwal siklusnya yang bisa dipilih
                minDate = billingRange?.start ?: MIN_DATE,
                maxDate = billingRange?.endInclusive ?: maxPlanDate(),
                errorServer = errorServer[SubscriptionField.NEXT_BILLING],
                errorRes = errorLocal[SubscriptionField.NEXT_BILLING],
                supportingRes = if (viewModel.isEditMode) null else R.string.hint_next_bill,
                enabled = inputEnabled,
                allowEmpty = !viewModel.isEditMode
            )
            FormTextField(
                value = uiState.paymentMethod,
                onValueChange = viewModel::onPaymentMethodChange,
                labelRes = R.string.label_payment_method,
                errorServer = errorServer[SubscriptionField.METHOD],
                errorRes = errorLocal[SubscriptionField.METHOD],
                supportingRes = R.string.hint_payment_method,
                enabled = inputEnabled
            )
            if (viewModel.isEditMode) {
                EnumChoiceField<SubscriptionStatus>(
                    selected = uiState.status,
                    onSelect = viewModel::onStatusChange,
                    labelRes = R.string.label_status,
                    errorServer = errorServer[SubscriptionField.STATUS],
                    errorRes = errorLocal[SubscriptionField.STATUS],
                    enabled = inputEnabled
                )
            }
            FormTextField(
                value = uiState.notes,
                onValueChange = viewModel::onNotesChange,
                labelRes = R.string.label_notes,
                errorServer = errorServer[SubscriptionField.NOTES],
                errorRes = errorLocal[SubscriptionField.NOTES],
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
