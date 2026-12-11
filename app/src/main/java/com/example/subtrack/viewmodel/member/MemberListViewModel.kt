package com.example.subtrack.viewmodel.member

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.model.dto.UpdateMemberRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.MemberRepository
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.searchDebounceMs
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// State daftar anggota satu grup
sealed interface MemberListUiState {
    data object Loading : MemberListUiState
    // isFiltered = member adalah hasil pencarian/filter, bukan semua anggota grup
    data class Success(val member: List<Member>, val isFiltered: Boolean = false) : MemberListUiState
    data class Error(val message: ScreenMessage) : MemberListUiState
}

// Daftar anggota yang tampil di layar detail grup: cari, filter status, ubah status iuran langsung dan hapus anggota
class MemberListViewModel(
    savedStateHandle: SavedStateHandle,
    private val memberRepository: MemberRepository
) : ViewModel() {

    // id grup dari argumen rute detail grup
    private val groupId: Int = checkNotNull(savedStateHandle.get<Int>(ARG_GROUP_ID))

    var uiState by mutableStateOf<MemberListUiState>(MemberListUiState.Loading)
        private set

    // Input pencarian (nama anggota) dan filter status iuran (null = semua)
    var keyword by mutableStateOf("")
        private set
    var statusFilter by mutableStateOf<DuesStatus?>(null)
        private set

    // true saat daftar dimuat ulang sementara daftar lama tetap tampil
    var isLoadingList by mutableStateOf(false)
        private set

    // Anggota yang menunggu konfirmasi hapus (dialog tampil jika tidak null)
    var pendingDelete by mutableStateOf<Member?>(null)
        private set

    // id anggota yang sedang diproses (ubah status atau hapus), untuk indikator di item
    var processingId by mutableStateOf<Int?>(null)
        private set

    // Pesan Snackbar sekali tampil
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    // true setelah data anggota berubah di layar ini (status iuran / hapus).
    // Layar detail memantaunya untuk memuat ulang ringkasan iuran grup, lalu memanggil changesHandled().
    var hasChanges by mutableStateOf(false)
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

    fun onStatusFilterChange(value: DuesStatus?) {
        statusFilter = value
        load()
    }

    // Dipanggil tombol "Coba Lagi"
    fun retry() {
        uiState = MemberListUiState.Loading
        load()
    }

    // Muat ulang dengan pencarian dan filter yang sedang aktif (setelah form anggota ditutup
    // atau periode baru dimulai), daftar lama tetap tampil
    fun reload() {
        load()
    }

    private fun load(debounceMs: Long = 0L) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            delay(debounceMs)
            val q = keyword.trim()
            val status = statusFilter
            isLoadingList = uiState is MemberListUiState.Success
            when (val result = memberRepository.memberList(groupId, q = q, status = status)) {
                is ApiResult.Success -> uiState = MemberListUiState.Success(
                    member = result.data,
                    isFiltered = q.isNotEmpty() || status != null
                )
                is ApiResult.Failure -> {
                    // Jika data sudah tampil, cukup Snackbar; jika belum, tampilkan pesan error
                    if (uiState is MemberListUiState.Success) message = result.toScreenMessage()
                    else uiState = MemberListUiState.Error(result.toScreenMessage())
                }
            }
            isLoadingList = false
        }
    }

    // Data berubah saat daftar masih dimuat: ulangi, karena hasil yang ditunggu bisa berisi data lama
    private fun restartActiveLoad() {
        if (loadJob?.isActive == true) load()
    }

    fun clearMessage() {
        message = null
    }

    fun changesHandled() {
        hasChanges = false
    }

    // Tandai lunas <-> belum lunas. Tanggal bayar diatur server (hari ini saat lunas, kosong saat belum lunas).
    fun changeStatus(member: Member) {
        if (processingId != null) return
        val newStatus = if (member.duesStatus == DuesStatus.LUNAS) DuesStatus.BELUM_LUNAS else DuesStatus.LUNAS
        processingId = member.id
        viewModelScope.launch {
            val result = memberRepository.updateMember(groupId, member.id, UpdateMemberRequest(duesStatus = newStatus))
            when (result) {
                is ApiResult.Success -> {
                    replaceMember(result.data)
                    restartActiveLoad()
                    message = ScreenMessage(
                        textRes = if (newStatus == DuesStatus.LUNAS) R.string.msg_marked_paid
                        else R.string.msg_marked_unpaid
                    )
                    hasChanges = true
                }
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
            processingId = null
        }
    }

    fun requestDelete(member: Member) {
        if (processingId == null) pendingDelete = member
    }

    fun cancelDelete() {
        pendingDelete = null
    }

    fun delete() {
        val member = pendingDelete ?: return
        pendingDelete = null
        processingId = member.id
        viewModelScope.launch {
            when (val result = memberRepository.deleteMember(groupId, member.id)) {
                is ApiResult.Success -> {
                    val state = uiState
                    if (state is MemberListUiState.Success) {
                        uiState = state.copy(member = state.member.filterNot { it.id == member.id })
                    }
                    restartActiveLoad()
                    message = ScreenMessage(textRes = R.string.msg_deleted)
                    hasChanges = true
                }
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
            processingId = null
        }
    }

    // Ganti satu anggota di daftar dengan data terbaru dari server.
    // Anggota yang statusnya tidak lagi cocok dengan filter keluar dari daftar.
    private fun replaceMember(updated: Member) {
        val state = uiState
        if (state is MemberListUiState.Success) {
            uiState = state.copy(
                member = state.member
                    .map { if (it.id == updated.id) updated else it }
                    .filter { it.id != updated.id || statusFilter == null || it.duesStatus == statusFilter }
            )
        }
    }

    companion object {
        // Sama dengan argumen id di rute detail grup (layar tempat daftar ini tampil)
        const val ARG_GROUP_ID = "id"
    }
}
