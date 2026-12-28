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
import com.example.subtrack.viewmodel.auth.LoginViewModel

// Layar masuk: email dan password
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onGoToRegister: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState = viewModel.uiState
    val focusManager = LocalFocusManager.current

    // Login sukses -> lanjut ke layar berikutnya (diatur navigasi)
    LaunchedEffect(uiState.succeeded) {
        if (uiState.succeeded) onLoginSuccess()
    }

    AuthScaffold(
        titleRes = R.string.login_title,
        subtitleRes = R.string.login_subtitle,
        errorMessage = uiState.serverErrorMessage ?: uiState.errorMessageRes?.let { stringResource(it) },
        onErrorMessageShown = viewModel::clearErrorMessage,
        modifier = modifier
    ) {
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
            enabled = !uiState.isLoading,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                viewModel.login()
            })
        )
        PrimaryButton(
            textRes = R.string.login_button,
            isLoading = uiState.isLoading,
            onClick = {
                focusManager.clearFocus()
                viewModel.login()
            }
        )
        AuthLink(
            textRes = R.string.login_no_account,
            enabled = !uiState.isLoading,
            onClick = onGoToRegister
        )
    }
}
