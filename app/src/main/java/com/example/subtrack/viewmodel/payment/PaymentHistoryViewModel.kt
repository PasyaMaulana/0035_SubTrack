package com.example.subtrack.viewmodel.payment

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.Payment
import com.example.subtrack.model.dto.PaymentList
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.PaymentRepository
import com.example.subtrack.util.ProofPhotoStorage
import com.example.subtrack.util.lastMonths
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.searchDebounceMs
import com.example.subtrack.viewmodel.toScreenMessage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// State riwayat pembayaran satu langganan
sealed interface PaymentHistoryUiState {
    data object Loading : PaymentHistoryUiState
    // isFiltered = daftar pembayaran adalah hasil pencarian/filter; total tetap dari semua pembayaran
    data class Success(val history: PaymentList, val isFiltered: Boolean = false) : PaymentHistoryUiState
    data class Error(val message: ScreenMessage) : PaymentHistoryUiState
}

// Riwayat pembayaran yang tampil di layar detail langganan
class PaymentHistoryViewModel(
    savedStateHandle: SavedStateHandle,
    private val paymentRepository: PaymentRepository,
    private val proofPhotoStorage: ProofPhotoStorage
) : ViewModel() {

    // id langganan dari argumen rute detail langganan
    val subscriptionId: Int = checkNotNull(savedStateHandle.get<Int>(ARG_SUBSCRIPTION_ID))

    var uiState by mutableStateOf<PaymentHistoryUiState>(PaymentHistoryUiState.Loading)
        private set

    // Input pencarian (metode dan catatan) dan filter bulan YYYY-MM (null = semua bulan)
    var keyword by mutableStateOf("")
        private set
    var month by mutableStateOf<String?>(null)
        private set

    // Pilihan bulan: 12 bulan terakhir
    val monthOptions: List<String> = lastMonths()

    // true saat daftar dimuat ulang sementara daftar lama tetap tampil
    var isLoadingList by mutableStateOf(false)
        private set

    // Pembayaran yang menunggu konfirmasi hapus (dialog tampil jika tidak null)
    var pendingDelete by mutableStateOf<Payment?>(null)
        private set

    // id pembayaran yang sedang dihapus (untuk indikator proses di item)
    var deletingId by mutableStateOf<Int?>(null)
        private set

    // Nama file foto bukti yang sedang dilihat ukuran besar
    var viewedPhoto by mutableStateOf<String?>(null)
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

    // null = semua bulan
    fun onMonthChange(value: String?) {
        month = value
        load()
    }

    // Dipanggil tombol "Coba Lagi"
    fun retry() {
        uiState = PaymentHistoryUiState.Loading
        load()
    }

    // Muat ulang dengan pencarian dan filter yang sedang aktif (setelah form pembayaran ditutup
    // atau setelah hapus), daftar lama tetap tampil
    fun reload() {
        load()
    }

    private fun load(debounceMs: Long = 0L) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            delay(debounceMs)
            val q = keyword.trim()
            val selectedMonth = month
            isLoadingList = uiState is PaymentHistoryUiState.Success
            when (val result = paymentRepository.paymentList(subscriptionId, q = q, month = selectedMonth)) {
                is ApiResult.Success -> uiState = PaymentHistoryUiState.Success(
                    history = result.data,
                    isFiltered = q.isNotEmpty() || selectedMonth != null
                )
                is ApiResult.Failure -> {
                    // Jika data sudah tampil, cukup Snackbar; jika belum, tampilkan pesan error
                    if (uiState is PaymentHistoryUiState.Success) message = result.toScreenMessage()
                    else uiState = PaymentHistoryUiState.Error(result.toScreenMessage())
                }
            }
            isLoadingList = false
        }
    }

    fun clearMessage() {
        message = null
    }

    fun requestDelete(payment: Payment) {
        if (deletingId == null) pendingDelete = payment
    }

    fun cancelDelete() {
        pendingDelete = null
    }

    // Hapus di server; jika berhasil, file foto buktinya di perangkat juga dihapus
    fun delete() {
        val payment = pendingDelete ?: return
        pendingDelete = null
        deletingId = payment.id
        viewModelScope.launch {
            when (val result = paymentRepository.deletePayment(subscriptionId, payment.id)) {
                is ApiResult.Success -> {
                    withContext(Dispatchers.IO) { proofPhotoStorage.delete(payment.validProofFileName) }
                    message = ScreenMessage(textRes = R.string.msg_deleted)
                    reload()
                }
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
            deletingId = null
        }
    }

    fun viewPhoto(payment: Payment) {
        viewedPhoto = payment.validProofFileName
    }

    fun closePhoto() {
        viewedPhoto = null
    }

    // File foto di perangkat; null jika tidak ditemukan
    fun proofFile(name: String): File? = proofPhotoStorage.getFile(name)

    companion object {
        // Sama dengan argumen id di rute detail langganan (layar tempat riwayat ini tampil)
        const val ARG_SUBSCRIPTION_ID = "id"
    }
}
