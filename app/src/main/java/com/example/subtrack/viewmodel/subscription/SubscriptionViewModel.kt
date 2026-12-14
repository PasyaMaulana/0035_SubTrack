package com.example.subtrack.viewmodel.subscription

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.Payment
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.PaymentRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import com.example.subtrack.util.CsvExporter
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// State daftar langganan
sealed interface SubscriptionUiState {
    data object Loading : SubscriptionUiState
    data class Success(val items: List<Subscription>) : SubscriptionUiState
    data class Error(val message: ScreenMessage) : SubscriptionUiState
}

@OptIn(FlowPreview::class)
class SubscriptionViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    private val paymentRepository: PaymentRepository,
    private val csvExporter: CsvExporter
) : ViewModel() {

    var uiState by mutableStateOf<SubscriptionUiState>(SubscriptionUiState.Loading)
        private set

    // Input pencarian (nama layanan) dan filter status (null = semua status)
    var keyword by mutableStateOf("")
        private set
    var status by mutableStateOf<SubscriptionStatus?>(null)
        private set

    // isRefreshing = pull to refresh; isLoadingList = muat ulang karena cari/filter (data lama tetap tampil)
    var isRefreshing by mutableStateOf(false)
        private set
    var isLoadingList by mutableStateOf(false)
        private set

    // Pesan Snackbar sekali tampil
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    // Ekspor CSV: isExporting = indikator loading di TopAppBar.
    // reportReady = Uri file yang siap dibagikan (sekali pakai, dihapus setelah chooser dibuka).
    var isExporting by mutableStateOf(false)
        private set
    var reportReady by mutableStateOf<Uri?>(null)
        private set

    private var loadJob: Job? = null

    init {
        // Pencarian di-debounce supaya request tidak dikirim di setiap ketikan.
        // Teks kosong (awal dibuka atau pencarian dihapus) langsung dimuat tanpa jeda.
        val keywordFlow = snapshotFlow { keyword.trim() }
            .debounce { if (it.isEmpty()) 0L else DEBOUNCE_MS }
            .distinctUntilChanged()
        val statusFlow = snapshotFlow { status }

        viewModelScope.launch {
            combine(keywordFlow, statusFlow) { q, s -> q to s }
                .distinctUntilChanged()
                .collect { (q, s) -> load(q, s) }
        }
    }

    fun onKeywordChange(value: String) {
        keyword = value
    }

    fun onStatusChange(value: SubscriptionStatus?) {
        status = value
    }

    // Dipanggil tombol "Coba Lagi"
    fun retry() {
        uiState = SubscriptionUiState.Loading
        load()
    }

    fun refresh() {
        isRefreshing = true
        load()
    }

    // Kembali dari detail/form (hapus/simpan berhasil): tampilkan pesan lalu muat ulang daftar
    fun receiveResult(@StringRes messageRes: Int) {
        message = ScreenMessage(textRes = messageRes)
        load()
    }

    // Data berubah di layar lain (ubah dari detail): muat ulang tanpa pesan, daftar lama tetap tampil
    fun reload() {
        load()
    }

    fun clearMessage() {
        message = null
    }

    // Ekspor semua langganan (tanpa filter cari/status) beserta riwayat pembayarannya ke CSV
    fun export() {
        if (isExporting) return
        isExporting = true
        viewModelScope.launch {
            when (val result = fetchReportData()) {
                is ApiResult.Failure -> message = result.toScreenMessage()
                is ApiResult.Success -> {
                    val (items, payment) = result.data
                    if (items.isEmpty()) {
                        message = ScreenMessage(textRes = R.string.msg_nothing_to_export)
                    } else {
                        val uri = csvExporter.createReport(items, payment)
                        if (uri == null) message = ScreenMessage(textRes = R.string.error_export_failed)
                        else reportReady = uri
                    }
                }
            }
            isExporting = false
        }
    }

    // Dipanggil layar setelah chooser dibuka
    fun reportHandled() {
        reportReady = null
    }

    // Dipanggil layar jika tidak ada aplikasi yang bisa menerima file
    fun shareFailed() {
        reportReady = null
        message = ScreenMessage(textRes = R.string.error_no_share_app)
    }

    // Ambil semua langganan, lalu riwayat pembayaran tiap langganan secara paralel.
    // Satu request gagal -> seluruh ekspor gagal, supaya laporan tidak setengah jadi.
    private suspend fun fetchReportData(): ApiResult<Pair<List<Subscription>, Map<Int, List<Payment>>>> {
        val items = when (val result = subscriptionRepository.subscriptionList()) {
            is ApiResult.Failure -> return result
            is ApiResult.Success -> result.data
        }
        val paymentResult = coroutineScope {
            items.map { subscription ->
                async { subscription.id to paymentRepository.paymentList(subscription.id) }
            }.awaitAll()
        }
        val payment = mutableMapOf<Int, List<Payment>>()
        paymentResult.forEach { (id, result) ->
            when (result) {
                is ApiResult.Failure -> return result
                is ApiResult.Success -> payment[id] = result.data.payments
            }
        }
        return ApiResult.Success(items to payment)
    }

    // Request sebelumnya dibatalkan supaya hasil lama tidak menimpa hasil pencarian terbaru
    private fun load(q: String = keyword.trim(), s: SubscriptionStatus? = status) {
        loadJob?.cancel()
        isLoadingList = uiState is SubscriptionUiState.Success && !isRefreshing
        loadJob = viewModelScope.launch {
            when (val result = subscriptionRepository.subscriptionList(status = s, q = q)) {
                is ApiResult.Success -> uiState = SubscriptionUiState.Success(result.data)
                is ApiResult.Failure -> {
                    // Jika data sudah tampil, cukup Snackbar; jika belum, tampilkan ErrorView
                    if (uiState is SubscriptionUiState.Success) message = result.toScreenMessage()
                    else uiState = SubscriptionUiState.Error(result.toScreenMessage())
                }
            }
            isRefreshing = false
            isLoadingList = false
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 400L
    }
}
