package com.example.subtrack.viewmodel.auth

import android.util.Patterns
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.AuthRepository
import com.example.subtrack.viewmodel.mapFieldErrors
import kotlinx.coroutines.launch

// State form register.
// errorXxx       = error validasi lokal (@StringRes)
// errorXxxServer = error field dari errors[] backend (teks apa adanya), diutamakan saat ditampilkan
data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    @param:StringRes val errorName: Int? = null,
    @param:StringRes val errorEmail: Int? = null,
    @param:StringRes val errorPassword: Int? = null,
    @param:StringRes val errorConfirmation: Int? = null,
    val errorNameServer: String? = null,
    val errorEmailServer: String? = null,
    val errorPasswordServer: String? = null,
    val isLoading: Boolean = false,
    val serverErrorMessage: String? = null,
    @param:StringRes val errorMessageRes: Int? = null,
    val succeeded: Boolean = false
)

class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf(RegisterUiState())
        private set

    fun onNameChange(value: String) {
        uiState = uiState.copy(name = value, errorName = null, errorNameServer = null)
    }

    fun onEmailChange(value: String) {
        uiState = uiState.copy(email = value, errorEmail = null, errorEmailServer = null)
    }

    fun onPasswordChange(value: String) {
        uiState = uiState.copy(password = value, errorPassword = null, errorPasswordServer = null)
    }

    fun onConfirmationChange(value: String) {
        uiState = uiState.copy(confirmPassword = value, errorConfirmation = null)
    }

    fun clearErrorMessage() {
        uiState = uiState.copy(serverErrorMessage = null, errorMessageRes = null)
    }

    fun register() {
        if (uiState.isLoading || !validate()) return

        uiState = uiState.copy(isLoading = true, serverErrorMessage = null, errorMessageRes = null)
        viewModelScope.launch {
            val result = authRepository.register(
                name = uiState.name.trim(),
                email = uiState.email.trim(),
                password = uiState.password
            )
            uiState = when (result) {
                is ApiResult.Success -> uiState.copy(isLoading = false, succeeded = true)
                is ApiResult.Failure -> applyErrors(result)
            }
        }
    }

    // errors[] dipetakan ke field; error yang tidak cocok jadi pesan umum.
    // Jika tidak ada error field sama sekali, pakai message server / pesan lokal.
    private fun applyErrors(result: ApiResult.Failure): RegisterUiState {
        val errorMap = result.mapFieldErrors(FORM_FIELDS)
        val hasFieldError = errorMap.perField.isNotEmpty() || errorMap.generalMessage != null
        return uiState.copy(
            isLoading = false,
            errorNameServer = errorMap.perField[FIELD_NAME],
            errorEmailServer = errorMap.perField[FIELD_EMAIL],
            errorPasswordServer = errorMap.perField[FIELD_PASSWORD],
            serverErrorMessage = if (hasFieldError) errorMap.generalMessage else result.serverMessage,
            errorMessageRes = if (hasFieldError) null else result.messageRes
        )
    }

    // Validasi lokal sebelum request dikirim, mengikuti aturan backend
    private fun validate(): Boolean {
        val name = uiState.name.trim()
        val email = uiState.email.trim()
        val password = uiState.password

        val errorName = when {
            name.isEmpty() -> R.string.error_required
            name.length < NAME_MIN -> R.string.error_name_too_short
            name.length > NAME_MAX -> R.string.error_name_too_long
            else -> null
        }
        val errorEmail = when {
            email.isEmpty() -> R.string.error_required
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> R.string.error_invalid_email
            else -> null
        }
        val errorPassword = when {
            password.isEmpty() -> R.string.error_required
            password.length < PASSWORD_MIN -> R.string.error_password_too_short
            password.none { it.isLetter() } || password.none { it.isDigit() } ->
                R.string.error_password_letters_digits
            else -> null
        }
        val errorConfirmation = when {
            uiState.confirmPassword.isEmpty() -> R.string.error_required
            uiState.confirmPassword != password -> R.string.error_password_mismatch
            else -> null
        }

        uiState = uiState.copy(
            errorName = errorName,
            errorEmail = errorEmail,
            errorPassword = errorPassword,
            errorConfirmation = errorConfirmation,
            errorNameServer = null,
            errorEmailServer = null,
            errorPasswordServer = null
        )
        return listOf(errorName, errorEmail, errorPassword, errorConfirmation).all { it == null }
    }

    private companion object {
        // Batas sama dengan validasi backend dan teks error di strings.xml
        const val NAME_MIN = 3
        const val NAME_MAX = 50
        const val PASSWORD_MIN = 8

        // Nama field sesuai JSON backend
        const val FIELD_NAME = "name"
        const val FIELD_EMAIL = "email"
        const val FIELD_PASSWORD = "password"
        val FORM_FIELDS = setOf(FIELD_NAME, FIELD_EMAIL, FIELD_PASSWORD)
    }
}
