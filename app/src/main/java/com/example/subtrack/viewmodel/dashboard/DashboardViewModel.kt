package com.example.subtrack.viewmodel.dashboard

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.DashboardData
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.DashboardRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// State layar dashboard
sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    // categories: id langganan -> kategori layanan, untuk warna inisial di daftar tagihan
    data class Success(
        val data: DashboardData,
        val categories: Map<Int, Category> = emptyMap()
    ) : DashboardUiState
    data class Error(val message: ScreenMessage) : DashboardUiState
}

// Tab Dashboard: ringkasan langganan dan patungan (USER) atau statistik aplikasi (ADMIN)
class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val subscriptionRepository: SubscriptionRepository
) : ViewModel() {

    var uiState by mutableStateOf<DashboardUiState>(DashboardUiState.Loading)
        private set

    // Pull to refresh
    var isRefreshing by mutableStateOf(false)
        private set

    // Pesan Snackbar sekali tampil
    var message by mutableStateOf<ScreenMessage?>(null)
        private set

    private var loadJob: Job? = null

    // Dipanggil setiap kali tab Dashboard tampil (buka tab atau kembali dari layar lain),
    // supaya ringkasan selalu mengikuti perubahan data di tab lain. Data lama tetap tampil selama memuat.
    fun onScreenShown() {
        load()
    }

    // Dipanggil tombol "Coba Lagi"
    fun retry() {
        uiState = DashboardUiState.Loading
        load()
    }

    fun refresh() {
        isRefreshing = true
        load()
    }

    // Pesan dari layar lain (contoh langganan dihapus dari detail yang dibuka lewat dashboard)
    fun receiveResult(@StringRes messageRes: Int) {
        message = ScreenMessage(textRes = messageRes)
    }

    fun clearMessage() {
        message = null
    }

    // Request sebelumnya dibatalkan supaya hasil lama tidak menimpa yang terbaru
    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = dashboardRepository.summary(BILLING_DAYS)) {
                is ApiResult.Success -> {
                    // Kategori lama dipakai dulu supaya warna inisial tidak berkedip saat dimuat ulang
                    val oldCategories = (uiState as? DashboardUiState.Success)?.categories.orEmpty()
                    uiState = DashboardUiState.Success(result.data, oldCategories)
                    isRefreshing = false
                    loadCategories(result.data)
                }
                is ApiResult.Failure -> {
                    // Jika data sudah tampil, cukup Snackbar; jika belum, tampilkan ErrorView
                    if (uiState is DashboardUiState.Success) message = result.toScreenMessage()
                    else uiState = DashboardUiState.Error(result.toScreenMessage())
                }
            }
            isRefreshing = false
        }
    }

    // upcoming_bills tidak memuat kategori, jadi diambil dari daftar langganan aktif.
    // Jika gagal, inisial tetap tampil dengan warna biasa tanpa pesan error.
    private suspend fun loadCategories(data: DashboardData) {
        if (data.upcomingBills.isEmpty()) return
        val result = subscriptionRepository.subscriptionList(status = SubscriptionStatus.ACTIVE)
        if (result is ApiResult.Success) {
            val categories = result.data.mapNotNull { item -> item.service?.let { item.id to it.category } }.toMap()
            uiState = DashboardUiState.Success(data, categories)
        }
    }

    companion object {
        // Rentang hari daftar tagihan terdekat (parameter days di GET /dashboard)
        const val BILLING_DAYS = 14
    }
}
