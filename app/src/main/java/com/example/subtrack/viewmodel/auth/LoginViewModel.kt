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

// State form login.
// errorXxx       = error validasi lokal (@StringRes)
// errorXxxServer = error field dari errors[] backend (teks apa adanya), diutamakan saat ditampilkan
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    @param:StringRes val errorEmail: Int? = null,
    @param:StringRes val errorPassword: Int? = null,
    val errorEmailServer: String? = null,
    val errorPasswordServer: String? = null,
    val isLoading: Boolean = false,
    val serverErrorMessage: String? = null,
    @param:StringRes val errorMessageRes: Int? = null,
    val succeeded: Boolean = false
)

class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf(LoginUiState())
        private set

    fun onEmailChange(value: String) {
        uiState = uiState.copy(email = value, errorEmail = null, errorEmailServer = null)
    }

    fun onPasswordChange(value: String) {
        uiState = uiState.copy(password = value, errorPassword = null, errorPasswordServer = null)
    }

    // Dipanggil layar setelah pesan error ditampilkan (mis. lewat Snackbar)
    fun clearErrorMessage() {
        uiState = uiState.copy(serverErrorMessage = null, errorMessageRes = null)
    }

    fun login() {
        if (uiState.isLoading || !validate()) return

        uiState = uiState.copy(isLoading = true, serverErrorMessage = null, errorMessageRes = null)
        viewModelScope.launch {
            val result = authRepository.login(uiState.email.trim(), uiState.password)
            uiState = when (result) {
                is ApiResult.Success -> uiState.copy(isLoading = false, succeeded = true)
                is ApiResult.Failure -> applyErrors(result)
            }
        }
    }

    // errors[] dipetakan ke field; error yang tidak cocok jadi pesan umum.
    // Jika tidak ada error field sama sekali (mis. password salah), pakai message server.
    private fun applyErrors(result: ApiResult.Failure): LoginUiState {
        val errorMap = result.mapFieldErrors(FORM_FIELDS)
        val hasFieldError = errorMap.perField.isNotEmpty() || errorMap.generalMessage != null
        return uiState.copy(
            isLoading = false,
            errorEmailServer = errorMap.perField[FIELD_EMAIL],
            errorPasswordServer = errorMap.perField[FIELD_PASSWORD],
            serverErrorMessage = if (hasFieldError) errorMap.generalMessage else result.serverMessage,
            errorMessageRes = if (hasFieldError) null else result.messageRes
        )
    }

    // Validasi lokal sebelum request dikirim
    private fun validate(): Boolean {
        val email = uiState.email.trim()
        val errorEmail = when {
            email.isEmpty() -> R.string.error_required
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> R.string.error_invalid_email
            else -> null
        }
        val errorPassword = if (uiState.password.isEmpty()) R.string.error_required else null

        uiState = uiState.copy(
            errorEmail = errorEmail,
            errorPassword = errorPassword,
            errorEmailServer = null,
            errorPasswordServer = null
        )
        return errorEmail == null && errorPassword == null
    }

    private companion object {
        // Nama field sesuai JSON backend
        const val FIELD_EMAIL = "email"
        const val FIELD_PASSWORD = "password"
        val FORM_FIELDS = setOf(FIELD_EMAIL, FIELD_PASSWORD)
    }
}
