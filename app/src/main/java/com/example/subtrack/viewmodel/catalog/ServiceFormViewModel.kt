package com.example.subtrack.viewmodel.catalog

import android.util.Patterns
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.Service
import com.example.subtrack.model.dto.ServiceRequest
import com.example.subtrack.model.dto.UpdateServiceRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.ServiceRepository
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.mapFieldErrors
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.launch

// State form tambah/ubah layanan.
// errorXxx       = error validasi lokal (@StringRes)
// errorXxxServer = error field dari errors[] backend (teks apa adanya)
data class ServiceFormUiState(
    val name: String = "",
    val category: Category? = null,
    val description: String = "",
    val website: String = "",
    val inputEnabled: Boolean = true,
    @param:StringRes val errorName: Int? = null,
    @param:StringRes val errorCategory: Int? = null,
    @param:StringRes val errorDescription: Int? = null,
    @param:StringRes val errorWebsite: Int? = null,
    val errorNameServer: String? = null,
    val errorCategoryServer: String? = null,
    val errorDescriptionServer: String? = null,
    val errorWebsiteServer: String? = null,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val showDeleteDialog: Boolean = false,
    // Pesan Snackbar sekali tampil (error simpan/hapus)
    val message: ScreenMessage? = null,
    // Terisi saat simpan/hapus berhasil: pesan untuk layar katalog, lalu form ditutup
    @param:StringRes val doneMessage: Int? = null
) {
    val inProgress: Boolean get() = isSaving || isDeleting
}

// Status memuat data lama saat mode ubah
sealed interface ServiceLoadState {
    data object Loading : ServiceLoadState
    data object Ready : ServiceLoadState
    data class Error(val message: ScreenMessage) : ServiceLoadState
}

class ServiceFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val serviceRepository: ServiceRepository
) : ViewModel() {

    // id dari argumen navigasi; null = mode tambah
    val serviceId: Int? = savedStateHandle.get<Int>(ARG_ID)?.takeIf { it > 0 }
    val isEditMode: Boolean get() = serviceId != null

    var uiState by mutableStateOf(ServiceFormUiState())
        private set

    var loadState by mutableStateOf<ServiceLoadState>(
        if (serviceId != null) ServiceLoadState.Loading else ServiceLoadState.Ready
    )
        private set

    init {
        if (serviceId != null) loadDetail()
    }

    fun loadDetail() {
        val id = serviceId ?: return
        loadState = ServiceLoadState.Loading
        viewModelScope.launch {
            loadState = when (val result = serviceRepository.serviceDetail(id)) {
                is ApiResult.Success -> {
                    fillForm(result.data)
                    ServiceLoadState.Ready
                }
                is ApiResult.Failure -> ServiceLoadState.Error(result.toScreenMessage())
            }
        }
    }

    fun onNameChange(value: String) {
        uiState = uiState.copy(name = value, errorName = null, errorNameServer = null)
    }

    fun onCategoryChange(value: Category) {
        uiState = uiState.copy(category = value, errorCategory = null, errorCategoryServer = null)
    }

    fun onDescriptionChange(value: String) {
        uiState = uiState.copy(description = value, errorDescription = null, errorDescriptionServer = null)
    }

    fun onWebsiteChange(value: String) {
        uiState = uiState.copy(website = value, errorWebsite = null, errorWebsiteServer = null)
    }

    fun onActiveChange(value: Boolean) {
        uiState = uiState.copy(inputEnabled = value)
    }

    fun clearMessage() {
        uiState = uiState.copy(message = null)
    }

    fun openDeleteDialog() {
        uiState = uiState.copy(showDeleteDialog = true)
    }

    fun closeDeleteDialog() {
        uiState = uiState.copy(showDeleteDialog = false)
    }

    fun save() {
        if (uiState.inProgress || !validate()) return
        val category = uiState.category ?: return
        val name = uiState.name.trim()
        val description = uiState.description.trim()
        val website = normalizeUrl(uiState.website)

        uiState = uiState.copy(isSaving = true, message = null)
        viewModelScope.launch {
            val id = serviceId
            val result = if (id == null) {
                // Tambah: field kosong tidak dikirim (null)
                serviceRepository.addService(
                    ServiceRequest(
                        name = name,
                        category = category,
                        description = description.ifEmpty { null },
                        websiteUrl = website.ifEmpty { null },
                        isActive = uiState.inputEnabled
                    )
                )
            } else {
                // Ubah: "" berarti dikosongkan (repository mengurus website_url)
                serviceRepository.updateService(
                    id,
                    UpdateServiceRequest(
                        name = name,
                        category = category,
                        description = description,
                        websiteUrl = website,
                        isActive = uiState.inputEnabled
                    )
                )
            }
            uiState = when (result) {
                is ApiResult.Success -> uiState.copy(isSaving = false, doneMessage = R.string.msg_saved)
                is ApiResult.Failure -> applyErrors(result).copy(isSaving = false)
            }
        }
    }

    fun delete() {
        val id = serviceId ?: return
        if (uiState.inProgress) return
        uiState = uiState.copy(isDeleting = true, showDeleteDialog = false, message = null)
        viewModelScope.launch {
            uiState = when (val result = serviceRepository.deleteService(id)) {
                is ApiResult.Success -> uiState.copy(isDeleting = false, doneMessage = R.string.msg_deleted)
                // Contoh 409: layanan masih dipakai langganan/grup -> pesan server apa adanya
                is ApiResult.Failure -> uiState.copy(isDeleting = false, message = result.toScreenMessage())
            }
        }
    }

    private fun fillForm(service: Service) {
        uiState = uiState.copy(
            name = service.name,
            category = service.category,
            description = service.description.orEmpty(),
            website = service.websiteUrl.orEmpty(),
            inputEnabled = service.isActive
        )
    }

    // errors[] dipetakan ke field form; sisanya (atau message umum) jadi Snackbar
    private fun applyErrors(result: ApiResult.Failure): ServiceFormUiState {
        val errorMap = result.mapFieldErrors(FORM_FIELDS)
        val hasFieldError = errorMap.perField.isNotEmpty()
        return uiState.copy(
            errorNameServer = errorMap.perField[FIELD_NAME],
            errorCategoryServer = errorMap.perField[FIELD_CATEGORY],
            errorDescriptionServer = errorMap.perField[FIELD_DESCRIPTION],
            errorWebsiteServer = errorMap.perField[FIELD_WEBSITE],
            message = when {
                errorMap.generalMessage != null -> ScreenMessage(serverText = errorMap.generalMessage)
                hasFieldError -> null
                else -> result.toScreenMessage()
            }
        )
    }

    // Validasi lokal, disamakan dengan aturan backend (service.validation.js)
    private fun validate(): Boolean {
        val name = uiState.name.trim()
        val errorName = when {
            name.isEmpty() -> R.string.error_required
            name.length !in NAME_MIN..NAME_MAX -> R.string.error_service_name_range
            else -> null
        }
        val errorCategory = if (uiState.category == null) R.string.error_category_required else null
        val errorDescription =
            if (uiState.description.trim().length > TEXT_MAX) R.string.error_description_too_long else null
        val website = normalizeUrl(uiState.website)
        val errorWebsite = when {
            website.isEmpty() -> null
            website.length > TEXT_MAX || !Patterns.WEB_URL.matcher(website).matches() ->
                R.string.error_invalid_url
            else -> null
        }

        uiState = uiState.copy(
            errorName = errorName,
            errorCategory = errorCategory,
            errorDescription = errorDescription,
            errorWebsite = errorWebsite,
            errorNameServer = null,
            errorCategoryServer = null,
            errorDescriptionServer = null,
            errorWebsiteServer = null
        )
        return listOf(errorName, errorCategory, errorDescription, errorWebsite).all { it == null }
    }

    // Server mewajibkan URL lengkap dengan skema, jadi "netflix.com" dilengkapi menjadi "https://netflix.com"
    private fun normalizeUrl(text: String): String {
        val url = text.trim()
        return when {
            url.isEmpty() -> ""
            url.contains("://") -> url
            else -> "https://$url"
        }
    }

    companion object {
        // Nama argumen navigasi, dipakai juga oleh NavGraph
        const val ARG_ID = "id"

        private const val NAME_MIN = 2
        private const val NAME_MAX = 50
        private const val TEXT_MAX = 255

        // Nama field sesuai JSON backend
        private const val FIELD_NAME = "name"
        private const val FIELD_CATEGORY = "category"
        private const val FIELD_DESCRIPTION = "description"
        private const val FIELD_WEBSITE = "website_url"
        private val FORM_FIELDS = setOf(FIELD_NAME, FIELD_CATEGORY, FIELD_DESCRIPTION, FIELD_WEBSITE)
    }
}
