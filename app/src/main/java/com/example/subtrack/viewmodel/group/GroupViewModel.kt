package com.example.subtrack.viewmodel.group

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.model.dto.Group
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.GroupRepository
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.searchDebounceMs
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// State daftar grup patungan
sealed interface GroupUiState {
    data object Loading : GroupUiState
    // isFiltered = items adalah hasil pencarian, untuk membedakan "belum ada data" dan "hasil kosong"
    data class Success(val items: List<Group>, val isFiltered: Boolean = false) : GroupUiState
    data class Error(val message: ScreenMessage) : GroupUiState
}

// Tab Patungan: daftar grup milik user dan pencariannya
class GroupViewModel(private val groupRepository: GroupRepository) : ViewModel() {

    var uiState by mutableStateOf<GroupUiState>(GroupUiState.Loading)
        private set

    // Input pencarian (nama grup atau nama layanan)
    var keyword by mutableStateOf("")
        private set

    // isRefreshing = pull to refresh; isLoadingList = muat ulang karena pencarian (daftar lama tetap tampil)
    var isRefreshing by mutableStateOf(false)
        private set
    var isLoadingList by mutableStateOf(false)
        private set

    // Pesan Snackbar sekali tampil
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    private var loadJob: Job? = null

    init {
        load()
    }

    // Request lama langsung dibatalkan, request baru dikirim setelah jeda debounce
    fun onKeywordChange(value: String) {
        keyword = value
        load(debounceMs = searchDebounceMs(value))
    }

    // Dipanggil tombol "Coba Lagi"
    fun retry() {
        uiState = GroupUiState.Loading
        load()
    }

    fun refresh() {
        isRefreshing = true
        load()
    }

    // Kembali dari detail/form (hapus/simpan berhasil): tampilkan pesan lalu muat ulang
    fun receiveResult(@StringRes messageRes: Int) {
        message = ScreenMessage(textRes = messageRes)
        load()
    }

    // Data berubah di layar lain (ubah dari detail): muat ulang tanpa pesan
    fun reload() {
        load()
    }

    fun clearMessage() {
        message = null
    }

    // Request sebelumnya dibatalkan supaya hasil lama tidak menimpa yang terbaru
    private fun load(debounceMs: Long = 0L) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            delay(debounceMs)
            val q = keyword.trim()
            isLoadingList = uiState is GroupUiState.Success && !isRefreshing
            when (val result = groupRepository.groupList(q)) {
                is ApiResult.Success -> uiState = GroupUiState.Success(result.data, isFiltered = q.isNotEmpty())
                is ApiResult.Failure -> {
                    // Jika data sudah tampil, cukup Snackbar; jika belum, tampilkan ErrorView
                    if (uiState is GroupUiState.Success) message = result.toScreenMessage()
                    else uiState = GroupUiState.Error(result.toScreenMessage())
                }
            }
            isRefreshing = false
            isLoadingList = false
        }
    }
}
