package com.example.subtrack.view.payment

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.subtrack.R
import com.example.subtrack.util.todayDate
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.DateField
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.FormTextField
import com.example.subtrack.view.components.LoadingView
import com.example.subtrack.view.components.MoneyField
import com.example.subtrack.view.components.PrimaryButton
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.payment.PaymentField
import com.example.subtrack.viewmodel.payment.PaymentFormLoadState
import com.example.subtrack.viewmodel.payment.PaymentFormViewModel

// Form tambah/ubah catatan pembayaran satu langganan, termasuk foto bukti opsional.
// onDone menerima pesan (@StringRes) untuk ditampilkan di layar detail langganan.
@Composable
fun PaymentFormScreen(
    onBack: () -> Unit,
    onDone: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PaymentFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }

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
                titleRes = if (viewModel.isEditMode) R.string.title_edit_payment else R.string.title_add_payment,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (val load = viewModel.loadState) {
            is PaymentFormLoadState.Loading -> LoadingView(modifier = contentModifier)
            is PaymentFormLoadState.Error -> ErrorView(
                message = load.message.text(),
                onRetry = viewModel::loadData,
                modifier = contentModifier
            )
            is PaymentFormLoadState.Ready -> PaymentFormContent(viewModel = viewModel, modifier = contentModifier)
        }
    }
}

@Composable
private fun PaymentFormContent(viewModel: PaymentFormViewModel, modifier: Modifier = Modifier) {
    val uiState = viewModel.uiState
    val focusManager = LocalFocusManager.current
    val inputEnabled = !uiState.isSaving
    val errorServer = uiState.errorServer
    val errorLocal = uiState.errorLocal

    // Photo Picker sistem: tidak butuh izin baca penyimpanan
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onPhotoSelected(uri)
    }
    val openPhotoPicker = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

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
            MoneyField(
                value = uiState.amount,
                onValueChange = viewModel::onAmountChange,
                labelRes = R.string.label_amount,
                errorServer = errorServer[PaymentField.AMOUNT],
                errorRes = errorLocal[PaymentField.AMOUNT],
                supportingRes = if (viewModel.isEditMode) null else R.string.hint_default_amount,
                enabled = inputEnabled
            )
            DateField(
                value = uiState.paymentDate,
                onValueChange = viewModel::onPaymentDateChange,
                labelRes = R.string.label_payment_date,
                maxDate = todayDate(),
                errorServer = errorServer[PaymentField.DATE],
                errorRes = errorLocal[PaymentField.DATE],
                enabled = inputEnabled
            )
            FormTextField(
                value = uiState.method,
                onValueChange = viewModel::onMethodChange,
                labelRes = R.string.label_payment_method,
                errorServer = errorServer[PaymentField.METHOD],
                errorRes = errorLocal[PaymentField.METHOD],
                supportingRes = R.string.hint_payment_method,
                enabled = inputEnabled
            )
            FormTextField(
                value = uiState.notes,
                onValueChange = viewModel::onNotesChange,
                labelRes = R.string.label_notes,
                errorServer = errorServer[PaymentField.NOTES],
                errorRes = errorLocal[PaymentField.NOTES],
                enabled = inputEnabled,
                singleLine = false,
                minLines = NOTES_LINES,
                imeAction = ImeAction.Default
            )
            ProofPhotoSection(
                photoName = uiState.proofPhoto,
                photoFile = { viewModel.proofFile(it) },
                isProcessing = uiState.isProcessingPhoto,
                enabled = inputEnabled,
                onSelect = openPhotoPicker,
                onDelete = viewModel::deletePhoto
            )
            // Keterangan supaya pengguna tidak mengira pembayaran diproses di sini
            Text(
                text = stringResource(R.string.msg_record_only),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PrimaryButton(
                textRes = R.string.btn_save,
                isLoading = uiState.isSaving,
                // Simpan diabaikan ViewModel selama foto masih disalin
                onClick = {
                    focusManager.clearFocus()
                    viewModel.save()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// Foto bukti: tombol pilih jika belum ada, atau pratinjau dengan tombol ganti dan hapus
@Composable
private fun ProofPhotoSection(
    photoName: String?,
    photoFile: (String) -> java.io.File?,
    isProcessing: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small))) {
        Text(
            text = stringResource(R.string.label_proof),
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = stringResource(R.string.hint_proof),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        when {
            isProcessing -> AppCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimensionResource(R.dimen.proof_image_height))
                ) {
                    CircularProgressIndicator()
                }
            }
            photoName != null -> {
                val file = remember(photoName) { photoFile(photoName) }
                PhotoPreview(file = file)
                Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small))) {
                    OutlinedButton(shape = MaterialTheme.shapes.small, onClick = onSelect, enabled = enabled) {
                        ButtonIcon(Icons.Filled.Image)
                        Text(stringResource(R.string.btn_change_photo))
                    }
                    TextButton(
                        onClick = onDelete,
                        enabled = enabled,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        ButtonIcon(Icons.Filled.DeleteOutline)
                        Text(stringResource(R.string.btn_delete_photo))
                    }
                }
            }
            else -> OutlinedButton(shape = MaterialTheme.shapes.small, onClick = onSelect, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                ButtonIcon(Icons.Filled.AddPhotoAlternate)
                Text(stringResource(R.string.btn_pick_photo))
            }
        }
    }
}

// Pratinjau foto dari filesDir/bukti/. file null = foto lama tidak ada di perangkat ini.
@Composable
private fun PhotoPreview(file: java.io.File?) {
    val barShape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium))
    AppCard(shape = barShape, modifier = Modifier.fillMaxWidth()) {
        if (file != null) {
            AsyncImage(
                model = file,
                contentDescription = stringResource(R.string.cd_payment_proof),
                contentScale = ContentScale.Crop,
                error = rememberVectorPainter(Icons.Filled.BrokenImage),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimensionResource(R.dimen.proof_image_height))
                    .clip(barShape)
            )
        } else {
            Text(
                text = stringResource(R.string.msg_proof_not_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
            )
        }
    }
}

@Composable
private fun ButtonIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier
            .padding(end = dimensionResource(R.dimen.padding_small))
            .size(dimensionResource(R.dimen.icon_small))
    )
}

// Tinggi awal field catatan (jumlah baris)
private const val NOTES_LINES = 3
