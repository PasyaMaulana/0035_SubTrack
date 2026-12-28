package com.example.subtrack.view.auth

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.view.components.FormTextField
import com.example.subtrack.view.components.PasswordField
import com.example.subtrack.view.components.PrimaryButton
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.auth.RegisterViewModel

// Layar daftar akun: nama, email, password, dan konfirmasi password
@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onGoToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState = viewModel.uiState
    val focusManager = LocalFocusManager.current

    // Register sukses -> sesi sudah tersimpan, lanjut ke layar berikutnya (diatur navigasi)
    LaunchedEffect(uiState.succeeded) {
        if (uiState.succeeded) onRegisterSuccess()
    }

    AuthScaffold(
        titleRes = R.string.register_title,
        subtitleRes = R.string.register_subtitle,
        errorMessage = uiState.serverErrorMessage ?: uiState.errorMessageRes?.let { stringResource(it) },
        onErrorMessageShown = viewModel::clearErrorMessage,
        modifier = modifier
    ) {
        FormTextField(
            value = uiState.name,
            onValueChange = viewModel::onNameChange,
            labelRes = R.string.label_name,
            errorServer = uiState.errorNameServer,
            errorRes = uiState.errorName,
            enabled = !uiState.isLoading
        )
        FormTextField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            labelRes = R.string.label_email,
            errorServer = uiState.errorEmailServer,
            errorRes = uiState.errorEmail,
            enabled = !uiState.isLoading,
            keyboardType = KeyboardType.Email
        )
        PasswordField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            labelRes = R.string.label_password,
            errorServer = uiState.errorPasswordServer,
            errorRes = uiState.errorPassword,
            enabled = !uiState.isLoading
        )
        // Konfirmasi hanya divalidasi lokal, server tidak mengirim error untuk field ini
        PasswordField(
            value = uiState.confirmPassword,
            onValueChange = viewModel::onConfirmationChange,
            labelRes = R.string.label_confirm_password,
            errorRes = uiState.errorConfirmation,
            enabled = !uiState.isLoading,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                viewModel.register()
            })
        )
        PrimaryButton(
            textRes = R.string.register_button,
            isLoading = uiState.isLoading,
            onClick = {
                focusManager.clearFocus()
                viewModel.register()
            }
        )
        AuthLink(
            textRes = R.string.register_have_account,
            enabled = !uiState.isLoading,
            onClick = onGoToLogin
        )
    }
}
