package com.example.subtrack.viewmodel.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.model.dto.User
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.AuthRepository
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// State halaman profil
sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Success(val user: User) : ProfileUiState
    data class Error(val message: ScreenMessage) : ProfileUiState
}

// Tab Profil (USER dan ADMIN): data akun dari GET /auth/me dan logout
class ProfileViewModel(private val authRepository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf<ProfileUiState>(ProfileUiState.Loading)
        private set

    // Pull to refresh
    var isRefreshing by mutableStateOf(false)
        private set

    // true selama request logout berjalan (tombol Keluar menampilkan loading)
    var isLoggingOut by mutableStateOf(false)
        private set

    // Pesan Snackbar sekali tampil
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    private var loadJob: Job? = null

    init {
        load()
    }

    // Dipanggil tombol "Coba Lagi"
    fun retry() {
        uiState = ProfileUiState.Loading
        load()
    }

    fun refresh() {
        isRefreshing = true
        load()
    }

    fun clearMessage() {
        message = null
    }

    // Logout: repository memberi tahu server lalu menghapus sesi lokal.
    // Sesi terhapus -> NavGraph otomatis pindah ke login dengan back stack dikosongkan.
    fun logout() {
        if (isLoggingOut) return
        isLoggingOut = true
        viewModelScope.launch {
            authRepository.logout()
            isLoggingOut = false
        }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = authRepository.profile()) {
                is ApiResult.Success -> uiState = ProfileUiState.Success(result.data)
                is ApiResult.Failure -> {
                    // Jika data sudah tampil, cukup Snackbar; jika belum, tampilkan ErrorView
                    if (uiState is ProfileUiState.Success) message = result.toScreenMessage()
                    else uiState = ProfileUiState.Error(result.toScreenMessage())
                }
            }
            isRefreshing = false
        }
    }
}
