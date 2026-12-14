package com.example.subtrack.viewmodel.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.model.dto.Role
import com.example.subtrack.model.repository.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Status sesi yang dipakai NavGraph untuk menentukan layar
sealed interface SessionStatus {
    // Sesi masih dibaca dari DataStore (saat aplikasi baru dibuka)
    data object Loading : SessionStatus

    // Tidak ada sesi: belum login, logout, atau refresh token gagal
    data object LoggedOut : SessionStatus

    data class LoggedIn(val role: Role, val name: String) : SessionStatus
}

// Mengamati sesi dari AuthRepository. Setiap perubahan sesi (login, logout,
// sesi dihapus TokenAuthenticator) langsung terlihat di sini.
class SessionViewModel(authRepository: AuthRepository) : ViewModel() {

    val status: StateFlow<SessionStatus> = authRepository.session
        .map { session ->
            if (session == null) SessionStatus.LoggedOut
            else SessionStatus.LoggedIn(role = session.role, name = session.name)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SessionStatus.Loading
        )
}
