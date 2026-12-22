package com.example.subtrack.view.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.Category
import com.example.subtrack.view.components.ConfirmDialog
import com.example.subtrack.view.components.EnumChoiceField
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.FormTextField
import com.example.subtrack.view.components.LoadingView
import com.example.subtrack.view.components.PrimaryButton
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.catalog.ServiceFormUiState
import com.example.subtrack.viewmodel.catalog.ServiceFormViewModel
import com.example.subtrack.viewmodel.catalog.ServiceLoadState

// Form tambah/ubah layanan katalog (admin). Mode ubah punya tombol hapus dengan konfirmasi.
// onDone menerima pesan (@StringRes) untuk ditampilkan di layar katalog.
@Composable
fun ServiceFormScreen(
    onBack: () -> Unit,
    onDone: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServiceFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }

    // Simpan/hapus berhasil -> tutup form dan kirim pesan ke katalog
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
                titleRes = if (viewModel.isEditMode) R.string.title_edit_service else R.string.title_add_service,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (val load = viewModel.loadState) {
            is ServiceLoadState.Loading -> LoadingView(modifier = contentModifier)
            is ServiceLoadState.Error -> ErrorView(
                message = load.message.text(),
                onRetry = viewModel::loadDetail,
                modifier = contentModifier
            )
            is ServiceLoadState.Ready -> ServiceFormContent(
                uiState = uiState,
                isEditMode = viewModel.isEditMode,
                onNameChange = viewModel::onNameChange,
                onCategoryChange = viewModel::onCategoryChange,
                onDescriptionChange = viewModel::onDescriptionChange,
                onWebsiteChange = viewModel::onWebsiteChange,
                onActiveChange = viewModel::onActiveChange,
                onSave = viewModel::save,
                onDelete = viewModel::openDeleteDialog,
                modifier = contentModifier
            )
        }
    }

    if (uiState.showDeleteDialog) {
        ConfirmDialog(
            message = stringResource(R.string.confirm_delete_service, uiState.name),
            onConfirm = viewModel::delete,
            onCancel = viewModel::closeDeleteDialog
        )
    }
}

@Composable
private fun ServiceFormContent(
    uiState: ServiceFormUiState,
    isEditMode: Boolean,
    onNameChange: (String) -> Unit,
    onCategoryChange: (Category) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onWebsiteChange: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val inputEnabled = !uiState.inProgress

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
                onValueChange = onNameChange,
                labelRes = R.string.label_service_name,
                errorServer = uiState.errorNameServer,
                errorRes = uiState.errorName,
                enabled = inputEnabled
            )
            EnumChoiceField(
                selected = uiState.category,
                onSelect = onCategoryChange,
                labelRes = R.string.label_category,
                errorServer = uiState.errorCategoryServer,
                errorRes = uiState.errorCategory,
                enabled = inputEnabled
            )
            FormTextField(
                value = uiState.description,
                onValueChange = onDescriptionChange,
                labelRes = R.string.label_description,
                errorServer = uiState.errorDescriptionServer,
                errorRes = uiState.errorDescription,
                enabled = inputEnabled,
                singleLine = false,
                minLines = DESCRIPTION_LINES,
                imeAction = ImeAction.Default
            )
            FormTextField(
                value = uiState.website,
                onValueChange = onWebsiteChange,
                labelRes = R.string.label_website,
                errorServer = uiState.errorWebsiteServer,
                errorRes = uiState.errorWebsite,
                supportingRes = R.string.hint_website,
                enabled = inputEnabled,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done
            )
            ActiveRow(inputEnabled = uiState.inputEnabled, onActiveChange = onActiveChange, enabled = inputEnabled)
            PrimaryButton(
                textRes = R.string.btn_save,
                isLoading = uiState.isSaving,
                onClick = {
                    focusManager.clearFocus()
                    onSave()
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (isEditMode) {
                DeleteButton(
                    textRes = R.string.btn_delete,
                    isLoading = uiState.isDeleting,
                    enabled = inputEnabled,
                    onClick = onDelete
                )
            }
        }
    }
}

// Baris saklar status aktif; seluruh baris bisa diketuk
@Composable
private fun ActiveRow(inputEnabled: Boolean, onActiveChange: (Boolean) -> Unit, enabled: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = inputEnabled, enabled = enabled, role = Role.Switch, onValueChange = onActiveChange)
            .padding(vertical = dimensionResource(R.dimen.padding_small))
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.label_active), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.label_service_active_status),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // onCheckedChange null karena klik sudah ditangani toggleable di Row
        Switch(checked = inputEnabled, onCheckedChange = null, enabled = enabled)
    }
}

// Tombol hapus bergaris merah (aksi berbahaya)
@Composable
private fun DeleteButton(
    @StringRes textRes: Int,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        shape = MaterialTheme.shapes.small,
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        border = BorderStroke(dimensionResource(R.dimen.border_width), MaterialTheme.colorScheme.error),
        modifier = Modifier
            .fillMaxWidth()
            .height(dimensionResource(R.dimen.button_height))
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = dimensionResource(R.dimen.progress_stroke),
                modifier = Modifier.size(dimensionResource(R.dimen.icon_medium))
            )
        } else {
            Text(stringResource(textRes))
        }
    }
}

// Tinggi awal field deskripsi (jumlah baris)
private const val DESCRIPTION_LINES = 3
