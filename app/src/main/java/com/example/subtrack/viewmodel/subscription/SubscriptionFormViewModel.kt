package com.example.subtrack.viewmodel.subscription

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.model.dto.ServiceSummary
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.dto.SubscriptionRequest
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.model.dto.UpdateSubscriptionRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.ServiceRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import com.example.subtrack.util.MONEY_MAX_DIGITS
import com.example.subtrack.util.cleanName
import com.example.subtrack.util.itemNameError
import com.example.subtrack.util.moneyError
import com.example.subtrack.util.nextBillingRange
import com.example.subtrack.util.optionalTextError
import com.example.subtrack.util.parseApiDate
import com.example.subtrack.util.paymentMethodError
import com.example.subtrack.util.planDateError
import com.example.subtrack.util.todayApi
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.mapFieldErrors
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDate

// Field form langganan beserta nama field JSON-nya di backend (untuk memetakan errors[])
enum class SubscriptionField(val api: String) {
    SERVICE("service_id"),
    PLAN("plan_name"),
    PRICE("price"),
    CYCLE("billing_cycle"),
    START_DATE("start_date"),
    NEXT_BILLING("next_billing_date"),
    METHOD("payment_method"),
    STATUS("status"),
    NOTES("notes")
}

// State form tambah/ubah langganan.
// Harga disimpan sebagai teks input (hanya angka), diubah ke Long saat simpan.
// errorLocal  = error validasi lokal per field (@StringRes)
// errorServer = error per field dari errors[] backend (teks apa adanya)
data class SubscriptionFormUiState(
    val serviceList: List<ServiceSummary> = emptyList(),
    val serviceId: Int? = null,
    val planName: String = "",
    val price: String = "",
    val cycle: BillingCycle = BillingCycle.BULANAN,
    val startDate: String = "",
    val nextBilling: String = "",
    val paymentMethod: String = "",
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val notes: String = "",
    val errorLocal: Map<SubscriptionField, Int> = emptyMap(),
    val errorServer: Map<SubscriptionField, String> = emptyMap(),
    val isSaving: Boolean = false,
    // Pesan Snackbar sekali tampil (error simpan)
    val message: ScreenMessage? = null,
    // Terisi saat simpan berhasil: pesan untuk layar sebelumnya, lalu form ditutup
    @param:StringRes val doneMessage: Int? = null
) {
    val selectedService: ServiceSummary? get() = serviceList.find { it.id == serviceId }
}

// Status memuat data awal (daftar layanan, dan data lama saat mode ubah)
sealed interface SubscriptionFormLoadState {
    data object Loading : SubscriptionFormLoadState
    data object Ready : SubscriptionFormLoadState
    data class Error(val message: ScreenMessage) : SubscriptionFormLoadState
}

class SubscriptionFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val subscriptionRepository: SubscriptionRepository,
    private val serviceRepository: ServiceRepository
) : ViewModel() {

    // id dari argumen navigasi; null = mode tambah
    private val subscriptionId: Int? = savedStateHandle.get<Int>(ARG_ID)?.takeIf { it > 0 }
    val isEditMode: Boolean get() = subscriptionId != null

    var uiState by mutableStateOf(SubscriptionFormUiState())
        private set

    var loadState by mutableStateOf<SubscriptionFormLoadState>(SubscriptionFormLoadState.Loading)
        private set

    // Data asli saat mode ubah, dipakai untuk mencari field yang berubah
    private var original: Subscription? = null

    // Isi form saat data lama selesai dimuat; null = mode tambah
    private var initialForm: SubscriptionFormUiState? = null

    init {
        loadData()
    }

    // Daftar layanan aktif dan detail langganan (mode ubah) dimuat bersamaan
    fun loadData() {
        loadState = SubscriptionFormLoadState.Loading
        viewModelScope.launch {
            val serviceJob = async { serviceRepository.serviceList() }
            val detailJob = subscriptionId?.let { id -> async { subscriptionRepository.subscriptionDetail(id) } }
            val serviceResult = serviceJob.await()
            val detailResult = detailJob?.await()

            loadState = when {
                detailResult is ApiResult.Failure -> SubscriptionFormLoadState.Error(detailResult.toScreenMessage())
                serviceResult is ApiResult.Failure -> SubscriptionFormLoadState.Error(serviceResult.toScreenMessage())
                serviceResult is ApiResult.Success -> {
                    val items = serviceResult.data.map { ServiceSummary(it.id, it.name, it.category) }
                    fillForm(items, (detailResult as? ApiResult.Success)?.data)
                    SubscriptionFormLoadState.Ready
                }
                else -> SubscriptionFormLoadState.Error(ScreenMessage())
            }
        }
    }

    fun onServiceChange(value: ServiceSummary) = edit(SubscriptionField.SERVICE) { copy(serviceId = value.id) }

    fun onPlanNameChange(value: String) = edit(SubscriptionField.PLAN) { copy(planName = value) }

    // Input harga hanya menerima angka; panjang dibatasi supaya tidak melebihi batas Long
    fun onPriceChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= MONEY_MAX_DIGITS) {
            edit(SubscriptionField.PRICE) { copy(price = value) }
        }
    }

    // Siklus berubah -> error tagihan berikutnya ikut dihapus karena rentangnya ikut berubah
    fun onCycleChange(value: BillingCycle) = edit(SubscriptionField.CYCLE, SubscriptionField.NEXT_BILLING) {
        copy(cycle = value)
    }

    // Tanggal mulai berubah -> error urutan tanggal di tagihan berikutnya ikut dihapus
    fun onStartDateChange(value: String) = edit(SubscriptionField.START_DATE, SubscriptionField.NEXT_BILLING) {
        copy(startDate = value)
    }

    fun onNextBillingChange(value: String) = edit(SubscriptionField.NEXT_BILLING) { copy(nextBilling = value) }

    fun onPaymentMethodChange(value: String) = edit(SubscriptionField.METHOD) { copy(paymentMethod = value) }

    fun onStatusChange(value: SubscriptionStatus) = edit(SubscriptionField.STATUS) { copy(status = value) }

    fun onNotesChange(value: String) = edit(SubscriptionField.NOTES) { copy(notes = value) }

    fun clearMessage() {
        uiState = uiState.copy(message = null)
    }

    fun save() {
        if (uiState.isSaving || uiState.doneMessage != null || !validate()) return
        val form = uiState
        val serviceId = form.serviceId ?: return
        val price = form.price.toLongOrNull() ?: return

        val id = subscriptionId
        val sourceData = original
        // Mode ubah tanpa perubahan apa pun: tidak perlu request, langsung tutup form
        val updateRequest = if (id != null && sourceData != null) buildUpdateRequest(form, sourceData, serviceId, price) else null
        if (id != null && updateRequest == null) {
            uiState = form.copy(doneMessage = R.string.msg_no_changes)
            return
        }

        uiState = form.copy(isSaving = true, message = null)
        viewModelScope.launch {
            val result = if (id != null && updateRequest != null) {
                subscriptionRepository.updateSubscription(id, updateRequest)
            } else {
                // Tambah: field opsional yang kosong tidak dikirim (null),
                // next_billing_date kosong -> dihitung server dari tanggal mulai + 1 siklus
                subscriptionRepository.addSubscription(
                    SubscriptionRequest(
                        serviceId = serviceId,
                        planName = cleanName(form.planName),
                        price = price,
                        billingCycle = form.cycle,
                        startDate = form.startDate,
                        nextBillingDate = form.nextBilling.ifEmpty { null },
                        paymentMethod = form.paymentMethod.trim().ifEmpty { null },
                        notes = form.notes.trim().ifEmpty { null }
                    )
                )
            }
            uiState = when (result) {
                is ApiResult.Success -> uiState.copy(isSaving = false, doneMessage = R.string.msg_saved)
                is ApiResult.Failure -> applyErrors(result).copy(isSaving = false)
            }
        }
    }

    // Hanya field yang berubah yang diisi; field lain null sehingga tidak ikut dikirim.
    // Teks opsional yang dikosongkan dikirim "" (aturan PUT backend). Null = tidak ada perubahan.
    private fun buildUpdateRequest(
        form: SubscriptionFormUiState,
        original: Subscription,
        serviceId: Int,
        price: Long
    ): UpdateSubscriptionRequest? {
        val plan = cleanName(form.planName)
        val method = form.paymentMethod.trim()
        val notes = form.notes.trim()
        val request = UpdateSubscriptionRequest(
            serviceId = serviceId.takeIf { it != original.serviceId },
            planName = plan.takeIf { it != original.planName },
            price = price.takeIf { it != original.price },
            billingCycle = form.cycle.takeIf { it != original.billingCycle },
            startDate = form.startDate.takeIf { it != original.startDate },
            nextBillingDate = form.nextBilling.takeIf { it.isNotEmpty() && it != original.nextBillingDate },
            paymentMethod = method.takeIf { it != original.paymentMethod.orEmpty() },
            status = form.status.takeIf { it != original.status },
            notes = notes.takeIf { it != original.notes.orEmpty() }
        )
        return request.takeIf { it != UpdateSubscriptionRequest() }
    }

    // Isi form: mode tambah memakai tanggal hari ini, mode ubah memakai data lama.
    // Layanan lama yang sudah nonaktif tetap dimasukkan ke pilihan supaya tetap tampil.
    private fun fillForm(items: List<ServiceSummary>, subscription: Subscription?) {
        original = subscription
        if (subscription == null) {
            uiState = uiState.copy(serviceList = items, startDate = todayApi())
            return
        }
        val oldService = subscription.service
        val options = if (oldService != null && items.none { it.id == oldService.id }) {
            listOf(oldService) + items
        } else {
            items
        }
        uiState = uiState.copy(
            serviceList = options,
            serviceId = subscription.serviceId,
            planName = subscription.planName,
            price = subscription.price.toString(),
            cycle = subscription.billingCycle,
            startDate = subscription.startDate.take(DATE_LENGTH),
            nextBilling = subscription.nextBillingDate?.take(DATE_LENGTH).orEmpty(),
            paymentMethod = subscription.paymentMethod.orEmpty(),
            status = subscription.status,
            notes = subscription.notes.orEmpty()
        )
        initialForm = uiState
    }

    // Ubah state dan hapus error (lokal dan server) milik field yang diedit
    private fun edit(vararg field: SubscriptionField, changes: SubscriptionFormUiState.() -> SubscriptionFormUiState) {
        val updated = uiState.changes()
        uiState = updated.copy(
            errorLocal = updated.errorLocal - field.toSet(),
            errorServer = updated.errorServer - field.toSet()
        )
    }

    // errors[] dipetakan ke field form; sisanya (atau message umum) jadi Snackbar
    private fun applyErrors(result: ApiResult.Failure): SubscriptionFormUiState {
        val errorMap = result.mapFieldErrors(SubscriptionField.entries.map { it.api }.toSet())
        val perField = SubscriptionField.entries
            .mapNotNull { field -> errorMap.perField[field.api]?.let { field to it } }
            .toMap()
        return uiState.copy(
            errorServer = perField,
            message = when {
                errorMap.generalMessage != null -> ScreenMessage(serverText = errorMap.generalMessage)
                perField.isNotEmpty() -> null
                else -> result.toScreenMessage()
            }
        )
    }

    // Validasi lokal, disamakan dengan aturan backend (subscription.validation.js)
    private fun validate(): Boolean {
        val form = uiState
        val error = mutableMapOf<SubscriptionField, Int>()

        if (form.serviceId == null) error[SubscriptionField.SERVICE] = R.string.error_service_required

        itemNameError(form.planName, PLAN_MIN..PLAN_MAX, R.string.error_plan_name_too_long)
            ?.let { error[SubscriptionField.PLAN] = it }
        moneyError(form.price, allowZero = true)?.let { error[SubscriptionField.PRICE] = it }
        planDateError(form.startDate)?.let { error[SubscriptionField.START_DATE] = it }
        nextBillingError(form)?.let { error[SubscriptionField.NEXT_BILLING] = it }
        paymentMethodError(form.paymentMethod)?.let { error[SubscriptionField.METHOD] = it }
        optionalTextError(form.notes, R.string.error_notes_too_long)?.let { error[SubscriptionField.NOTES] = it }

        val errorLocal = error.filter { (field, res) -> res == R.string.error_required || !isUnchanged(field, form) }
        uiState = form.copy(errorLocal = errorLocal, errorServer = emptyMap())
        return errorLocal.isEmpty()
    }

    // Mode ubah: field yang tidak diubah tidak dikirim, jadi data lama tidak ikut divalidasi (sama dengan backend).
    // Field wajib yang kosong tetap ditandai.
    private fun isUnchanged(field: SubscriptionField, form: SubscriptionFormUiState): Boolean {
        val initial = initialForm ?: return false
        return form.valueOf(field) == initial.valueOf(field)
    }

    private fun SubscriptionFormUiState.valueOf(field: SubscriptionField): Any? = when (field) {
        SubscriptionField.SERVICE -> serviceId
        SubscriptionField.PLAN -> planName
        SubscriptionField.PRICE -> price
        SubscriptionField.CYCLE -> cycle
        SubscriptionField.START_DATE -> startDate
        SubscriptionField.NEXT_BILLING -> Triple(startDate, cycle, nextBilling) // rentangnya ikut tanggal mulai dan siklus
        SubscriptionField.METHOD -> paymentMethod
        SubscriptionField.STATUS -> status
        SubscriptionField.NOTES -> notes
    }

    // Rentang tagihan berikutnya untuk tanggal mulai dan siklus yang sedang dipilih; null = tanggal mulai kosong
    fun billingRange(): ClosedRange<LocalDate>? = parseApiDate(uiState.startDate)
        ?.let { nextBillingRange(it, uiState.cycle, allowFollowing = isEditMode) }

    // Tagihan berikutnya opsional. Jika diisi, tidak boleh sebelum tanggal mulai dan harus sesuai siklus.
    private fun nextBillingError(form: SubscriptionFormUiState): Int? {
        if (form.nextBilling.isEmpty()) return null
        planDateError(form.nextBilling)?.let { return it }
        val start = parseApiDate(form.startDate) ?: return null
        val bill = parseApiDate(form.nextBilling) ?: return null
        val range = billingRange() ?: return null
        return when {
            bill < start -> R.string.error_bill_before_start
            bill !in range -> R.string.error_bill_cycle_mismatch
            else -> null
        }
    }

    companion object {
        // Nama argumen navigasi, dipakai juga oleh Destinasi
        const val ARG_ID = "id"

        private const val PLAN_MIN = 1
        private const val PLAN_MAX = 50
        private const val DATE_LENGTH = 10
    }
}
