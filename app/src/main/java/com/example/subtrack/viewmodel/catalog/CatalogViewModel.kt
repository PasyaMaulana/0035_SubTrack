package com.example.subtrack.viewmodel.catalog

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.Service
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.ServiceRepository
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// State daftar katalog
sealed interface CatalogUiState {
    data object Loading : CatalogUiState
    data class Success(val items: List<Service>) : CatalogUiState
    data class Error(val message: ScreenMessage) : CatalogUiState
}

@OptIn(FlowPreview::class)
class CatalogViewModel(private val serviceRepository: ServiceRepository) : ViewModel() {

    var uiState by mutableStateOf<CatalogUiState>(CatalogUiState.Loading)
        private set

    // Input pencarian dan filter kategori (null = semua kategori)
    var keyword by mutableStateOf("")
        private set
    var category by mutableStateOf<Category?>(null)
        private set

    // isRefreshing = pull to refresh; isLoadingList = muat ulang karena cari/filter (data lama tetap tampil)
    var isRefreshing by mutableStateOf(false)
        private set
    var isLoadingList by mutableStateOf(false)
        private set

    // Layanan yang menunggu konfirmasi hapus (dialog tampil jika tidak null)
    var deletedService by mutableStateOf<Service?>(null)
        private set
    var isDeleting by mutableStateOf(false)
        private set

    // Pesan Snackbar sekali tampil
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    private var loadJob: Job? = null

    init {
        // Pencarian di-debounce supaya request tidak dikirim di setiap ketikan.
        // Teks kosong (awal dibuka atau pencarian dihapus) langsung dimuat tanpa jeda.
        val keywordFlow = snapshotFlow { keyword.trim() }
            .debounce { if (it.isEmpty()) 0L else DEBOUNCE_MS }
            .distinctUntilChanged()
        val categoryFlow = snapshotFlow { category }

        viewModelScope.launch {
            combine(keywordFlow, categoryFlow) { q, k -> q to k }
                .distinctUntilChanged()
                .collect { (q, k) -> load(q, k) }
        }
    }

    fun onKeywordChange(value: String) {
        keyword = value
    }

    fun onCategoryChange(value: Category?) {
        category = value
    }

    // Dipanggil tombol "Coba Lagi"
    fun retry() {
        uiState = CatalogUiState.Loading
        load()
    }

    fun refresh() {
        isRefreshing = true
        load()
    }

    // Kembali dari form (simpan/hapus berhasil): tampilkan pesan lalu muat ulang daftar
    fun receiveFormResult(@StringRes messageRes: Int) {
        message = ScreenMessage(textRes = messageRes)
        load()
    }

    fun clearMessage() {
        message = null
    }

    fun confirmDelete(service: Service) {
        deletedService = service
    }

    fun cancelDelete() {
        if (!isDeleting) deletedService = null
    }

    fun delete() {
        val target = deletedService ?: return
        if (isDeleting) return
        isDeleting = true
        viewModelScope.launch {
            when (val result = serviceRepository.deleteService(target.id)) {
                is ApiResult.Success -> {
                    // Hapus dari daftar yang tampil tanpa memuat ulang semuanya
                    (uiState as? CatalogUiState.Success)?.let { state ->
                        uiState = state.copy(items = state.items.filterNot { it.id == target.id })
                    }
                    message = ScreenMessage(textRes = R.string.msg_deleted)
                }
                // Contoh 409: layanan masih dipakai langganan/grup -> pesan server apa adanya
                is ApiResult.Failure -> message = result.toScreenMessage()
            }
            isDeleting = false
            deletedService = null
        }
    }

    // Request sebelumnya dibatalkan supaya hasil lama tidak menimpa hasil pencarian terbaru
    private fun load(q: String = keyword.trim(), k: Category? = category) {
        loadJob?.cancel()
        isLoadingList = uiState is CatalogUiState.Success && !isRefreshing
        loadJob = viewModelScope.launch {
            val result = serviceRepository.serviceList(q = q, category = k)
            when (result) {
                is ApiResult.Success -> uiState = CatalogUiState.Success(result.data)
                is ApiResult.Failure -> {
                    // Jika data sudah tampil, cukup Snackbar; jika belum, tampilkan ErrorView
                    if (uiState is CatalogUiState.Success) message = result.toScreenMessage()
                    else uiState = CatalogUiState.Error(result.toScreenMessage())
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
