package com.example.subtrack.viewmodel.subscription

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.PaymentRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import com.example.subtrack.util.ProofPhotoStorage
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// State detail langganan
sealed interface SubscriptionDetailUiState {
    data object Loading : SubscriptionDetailUiState
    data class Success(val subscription: Subscription) : SubscriptionDetailUiState
    data class Error(val message: ScreenMessage) : SubscriptionDetailUiState
}

class SubscriptionDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val subscriptionRepository: SubscriptionRepository,
    private val paymentRepository: PaymentRepository,
    private val proofPhotoStorage: ProofPhotoStorage
) : ViewModel() {

    // id dari argumen navigasi (wajib ada di rute detail)
    private val subscriptionId: Int = checkNotNull(savedStateHandle.get<Int>(ARG_ID))

    var uiState by mutableStateOf<SubscriptionDetailUiState>(SubscriptionDetailUiState.Loading)
        private set

    var showDeleteDialog by mutableStateOf(false)
        private set
    var isDeleting by mutableStateOf(false)
        private set

    // Pesan Snackbar sekali tampil (mis. gagal hapus)
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    // Terisi saat hapus berhasil: pesan untuk layar daftar, lalu detail ditutup
    @get:StringRes
    var doneMessage by mutableStateOf<Int?>(null)
        private set

    init {
        load()
    }

    fun load() {
        uiState = SubscriptionDetailUiState.Loading
        viewModelScope.launch {
            uiState = when (val result = subscriptionRepository.subscriptionDetail(subscriptionId)) {
                is ApiResult.Success -> SubscriptionDetailUiState.Success(result.data)
                is ApiResult.Failure -> SubscriptionDetailUiState.Error(result.toScreenMessage())
            }
        }
    }

    // Kembali dari form ubah: tampilkan pesan lalu muat ulang tanpa layar loading penuh
    fun receiveResult(@StringRes messageRes: Int) {
        message = ScreenMessage(textRes = messageRes)
        viewModelScope.launch {
            when (val result = subscriptionRepository.subscriptionDetail(subscriptionId)) {
                is ApiResult.Success -> uiState = SubscriptionDetailUiState.Success(result.data)
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
        }
    }

    fun clearMessage() {
        message = null
    }

    fun openDeleteDialog() {
        if (!isDeleting) showDeleteDialog = true
    }

    fun closeDeleteDialog() {
        showDeleteDialog = false
    }

    fun delete() {
        if (isDeleting) return
        showDeleteDialog = false
        isDeleting = true
        viewModelScope.launch {
            // Server ikut menghapus semua pembayaran (CASCADE), tetapi foto bukti ada di perangkat.
            // Jadi nama fotonya dicatat dulu, sebelum datanya hilang dari server.
            val proofPhoto = proofPhotoList()
            when (val result = subscriptionRepository.deleteSubscription(subscriptionId)) {
                is ApiResult.Success -> {
                    // Foto baru dihapus setelah langganan benar-benar terhapus di server
                    withContext(Dispatchers.IO) { proofPhoto.forEach(proofPhotoStorage::delete) }
                    doneMessage = R.string.msg_deleted
                }
                // Gagal hapus -> data dan foto tetap ada, tidak ada file yang dihapus
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
            isDeleting = false
        }
    }

    // Nama file foto bukti semua pembayaran langganan ini ("" dan null dilewati).
    // Jika daftar gagal diambil, langganan tetap dihapus; fotonya saja yang tidak ikut terhapus.
    private suspend fun proofPhotoList(): List<String> =
        when (val result = paymentRepository.paymentList(subscriptionId)) {
            is ApiResult.Success -> result.data.payments.mapNotNull { it.validProofFileName }.distinct()
            is ApiResult.Failure -> emptyList()
        }

    companion object {
        // Nama argumen navigasi, dipakai juga oleh Destinasi
        const val ARG_ID = "id"
    }
}
