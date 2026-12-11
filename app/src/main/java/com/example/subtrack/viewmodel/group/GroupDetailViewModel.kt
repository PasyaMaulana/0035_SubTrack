package com.example.subtrack.viewmodel.group

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.Group
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.GroupRepository
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// State detail grup
sealed interface GroupDetailUiState {
    data object Loading : GroupDetailUiState
    data class Success(val group: Group) : GroupDetailUiState
    data class Error(val message: ScreenMessage) : GroupDetailUiState
}

class GroupDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val groupRepository: GroupRepository
) : ViewModel() {

    // id dari argumen navigasi (wajib ada di rute detail)
    private val groupId: Int = checkNotNull(savedStateHandle.get<Int>(ARG_ID))

    var uiState by mutableStateOf<GroupDetailUiState>(GroupDetailUiState.Loading)
        private set

    var showDeleteDialog by mutableStateOf(false)
        private set
    var isDeleting by mutableStateOf(false)
        private set

    // Mulai periode baru: dialog konfirmasi dan status request
    var showNewPeriodDialog by mutableStateOf(false)
        private set
    var isStartingPeriod by mutableStateOf(false)
        private set

    // true setelah periode baru dimulai. Layar memantaunya untuk memuat ulang daftar anggota,
    // lalu memanggil newPeriodHandled().
    var newPeriodStarted by mutableStateOf(false)
        private set

    // Pesan Snackbar sekali tampil (mis. gagal hapus)
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    // Terisi saat hapus berhasil: pesan untuk layar daftar, lalu detail ditutup
    @get:StringRes
    var doneMessage by mutableStateOf<Int?>(null)
        private set

    private var reloadJob: Job? = null

    init {
        load()
    }

    fun load() {
        uiState = GroupDetailUiState.Loading
        viewModelScope.launch {
            uiState = when (val result = groupRepository.groupDetail(groupId)) {
                is ApiResult.Success -> GroupDetailUiState.Success(result.data)
                is ApiResult.Failure -> GroupDetailUiState.Error(result.toScreenMessage())
            }
        }
    }

    // Kembali dari form (ubah grup atau tambah/ubah anggota): tampilkan pesan lalu muat ulang
    fun receiveResult(@StringRes messageRes: Int) {
        message = ScreenMessage(textRes = messageRes)
        reload()
    }

    // Muat ulang tanpa layar loading penuh, contoh setelah anggota berubah supaya summary
    // (jumlah anggota, lunas, terkumpul, sisa) ikut berubah. Jika gagal, data lama tetap tampil.
    fun reload() {
        if (uiState !is GroupDetailUiState.Success) {
            load()
            return
        }
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            when (val result = groupRepository.groupDetail(groupId)) {
                is ApiResult.Success -> uiState = GroupDetailUiState.Success(result.data)
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
        }
    }

    fun clearMessage() {
        message = null
    }

    fun openNewPeriodDialog() {
        if (!isStartingPeriod && !isDeleting) showNewPeriodDialog = true
    }

    fun closeNewPeriodDialog() {
        showNewPeriodDialog = false
    }

    // Response sudah berisi summary terbaru, jadi ringkasan langsung diganti tanpa request tambahan
    fun startNewPeriod() {
        if (isStartingPeriod) return
        showNewPeriodDialog = false
        isStartingPeriod = true
        viewModelScope.launch {
            when (val result = groupRepository.startNewPeriod(groupId)) {
                is ApiResult.Success -> {
                    // Muat ulang yang masih berjalan dibatalkan supaya summary lama tidak menimpa yang baru
                    reloadJob?.cancel()
                    uiState = GroupDetailUiState.Success(result.data)
                    message = ScreenMessage(textRes = R.string.msg_new_period_started)
                    newPeriodStarted = true
                }
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
            isStartingPeriod = false
        }
    }

    fun newPeriodHandled() {
        newPeriodStarted = false
    }

    fun openDeleteDialog() {
        if (!isDeleting && !isStartingPeriod) showDeleteDialog = true
    }

    fun closeDeleteDialog() {
        showDeleteDialog = false
    }

    fun delete() {
        if (isDeleting) return
        showDeleteDialog = false
        isDeleting = true
        viewModelScope.launch {
            when (val result = groupRepository.deleteGroup(groupId)) {
                is ApiResult.Success -> doneMessage = R.string.msg_deleted
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
            isDeleting = false
        }
    }

    companion object {
        // Nama argumen navigasi, dipakai juga oleh Destinasi
        const val ARG_ID = "id"
    }
}
