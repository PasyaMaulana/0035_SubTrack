package com.example.subtrack.viewmodel.group

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.model.dto.Group
import com.example.subtrack.model.dto.GroupRequest
import com.example.subtrack.model.dto.ServiceSummary
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.dto.UpdateGroupRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.GroupRepository
import com.example.subtrack.model.repository.ServiceRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import com.example.subtrack.util.MONEY_MAX_DIGITS
import com.example.subtrack.util.cleanName
import com.example.subtrack.util.itemNameError
import com.example.subtrack.util.moneyError
import com.example.subtrack.util.optionalTextError
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.mapFieldErrors
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

// Field form grup beserta nama field JSON-nya di backend (untuk memetakan errors[])
enum class GroupField(val api: String) {
    SERVICE("service_id"),
    SUBSCRIPTION("subscription_id"),
    NAME("name"),
    TOTAL("total_cost"),
    CYCLE("billing_cycle"),
    DUE_DAY("due_day"),
    MAX_MEMBERS("max_members"),
    DESCRIPTION("description")
}

// State form tambah/ubah grup.
// Angka (total biaya, jatuh tempo, maks anggota) disimpan sebagai teks input berisi angka saja.
data class GroupFormUiState(
    val serviceList: List<ServiceSummary> = emptyList(),
    val subscriptionList: List<Subscription> = emptyList(),
    val serviceId: Int? = null,
    // null = tanpa langganan terkait
    val subscriptionId: Int? = null,
    val name: String = "",
    val totalCost: String = "",
    val cycle: BillingCycle = BillingCycle.BULANAN,
    val dueDay: String = "",
    val maxMembers: String = "",
    val description: String = "",
    val errorLocal: Map<GroupField, Int> = emptyMap(),
    val errorServer: Map<GroupField, String> = emptyMap(),
    val isSaving: Boolean = false,
    // Pesan Snackbar sekali tampil (error simpan)
    val message: ScreenMessage? = null,
    // Terisi saat simpan berhasil: pesan untuk layar sebelumnya, lalu form ditutup
    @param:StringRes val doneMessage: Int? = null
) {
    val selectedService: ServiceSummary? get() = serviceList.find { it.id == serviceId }
    val selectedSubscription: Subscription? get() = subscriptionList.find { it.id == subscriptionId }
}

// Status memuat data awal (layanan, langganan user, dan data lama saat mode ubah)
sealed interface GroupFormLoadState {
    data object Loading : GroupFormLoadState
    data object Ready : GroupFormLoadState
    data class Error(val message: ScreenMessage) : GroupFormLoadState
}

class GroupFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val groupRepository: GroupRepository,
    private val serviceRepository: ServiceRepository,
    private val subscriptionRepository: SubscriptionRepository
) : ViewModel() {

    // id dari argumen navigasi; null = mode tambah
    private val groupId: Int? = savedStateHandle.get<Int>(ARG_ID)?.takeIf { it > 0 }
    val isEditMode: Boolean get() = groupId != null

    var uiState by mutableStateOf(GroupFormUiState())
        private set

    var loadState by mutableStateOf<GroupFormLoadState>(GroupFormLoadState.Loading)
        private set

    // Data asli saat mode ubah, dipakai untuk mencari field yang berubah
    private var original: Group? = null

    // Isi form saat data lama selesai dimuat; null = mode tambah
    private var initialForm: GroupFormUiState? = null

    init {
        loadData()
    }

    // Layanan aktif, langganan milik user, dan detail grup (mode ubah) dimuat bersamaan
    fun loadData() {
        loadState = GroupFormLoadState.Loading
        viewModelScope.launch {
            val serviceJob = async { serviceRepository.serviceList() }
            val subscriptionJob = async { subscriptionRepository.subscriptionList() }
            val detailJob = groupId?.let { id -> async { groupRepository.groupDetail(id) } }
            val serviceResult = serviceJob.await()
            val subscriptionResult = subscriptionJob.await()
            val detailResult = detailJob?.await()

            loadState = when {
                detailResult is ApiResult.Failure -> GroupFormLoadState.Error(detailResult.toScreenMessage())
                serviceResult is ApiResult.Failure -> GroupFormLoadState.Error(serviceResult.toScreenMessage())
                subscriptionResult is ApiResult.Failure -> GroupFormLoadState.Error(subscriptionResult.toScreenMessage())
                serviceResult is ApiResult.Success && subscriptionResult is ApiResult.Success -> {
                    val service = serviceResult.data.map { ServiceSummary(it.id, it.name, it.category) }
                    fillForm(service, subscriptionResult.data, (detailResult as? ApiResult.Success)?.data)
                    GroupFormLoadState.Ready
                }
                else -> GroupFormLoadState.Error(ScreenMessage())
            }
        }
    }

    fun onServiceChange(value: ServiceSummary) = edit(GroupField.SERVICE) { copy(serviceId = value.id) }

    // Memilih langganan -> layanan dan total biaya diisi otomatis dari langganan itu.
    // Layanan langganan yang tidak ada di daftar (mis. sudah nonaktif) dimasukkan supaya tetap tampil.
    fun onSubscriptionChange(value: Subscription) =
        edit(GroupField.SUBSCRIPTION, GroupField.SERVICE, GroupField.TOTAL) {
            val service = value.service
            val serviceOptions = if (service != null && serviceList.none { it.id == service.id }) {
                listOf(service) + serviceList
            } else {
                serviceList
            }
            copy(
                subscriptionId = value.id,
                serviceList = serviceOptions,
                serviceId = value.serviceId,
                totalCost = value.price.toString()
            )
        }

    // Error "layanan harus sama" tidak berlaku lagi jika langganannya dilepas
    fun onWithoutSubscription() = edit(GroupField.SUBSCRIPTION, GroupField.SERVICE) { copy(subscriptionId = null) }

    fun onNameChange(value: String) = edit(GroupField.NAME) { copy(name = value) }

    fun onTotalCostChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= MONEY_MAX_DIGITS) {
            edit(GroupField.TOTAL) { copy(totalCost = value) }
        }
    }

    fun onCycleChange(value: BillingCycle) = edit(GroupField.CYCLE) { copy(cycle = value) }

    // Jatuh tempo dan maks anggota: angka maksimal 2 digit
    fun onDueDayChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= SMALL_NUMBER_MAX_DIGITS) {
            edit(GroupField.DUE_DAY) { copy(dueDay = value) }
        }
    }

    fun onMaxMembersChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= SMALL_NUMBER_MAX_DIGITS) {
            edit(GroupField.MAX_MEMBERS) { copy(maxMembers = value) }
        }
    }

    fun onDescriptionChange(value: String) = edit(GroupField.DESCRIPTION) { copy(description = value) }

    fun clearMessage() {
        uiState = uiState.copy(message = null)
    }

    fun save() {
        if (uiState.isSaving || uiState.doneMessage != null || !validate()) return
        val form = uiState
        val serviceId = form.serviceId ?: return
        val total = form.totalCost.toLongOrNull() ?: return
        val dueDay = form.dueDay.toIntOrNull() ?: return
        val maxMembers = form.maxMembers.toIntOrNull() ?: return

        val id = groupId
        val sourceData = original
        val updateRequest = if (id != null && sourceData != null) {
            buildUpdateRequest(form, sourceData, serviceId, total, dueDay, maxMembers)
        } else {
            null
        }
        // Mode ubah tanpa perubahan apa pun: tidak perlu request, langsung tutup form
        if (id != null && updateRequest == null) {
            uiState = form.copy(doneMessage = R.string.msg_no_changes)
            return
        }

        uiState = form.copy(isSaving = true, message = null)
        viewModelScope.launch {
            val result = if (id != null && updateRequest != null) {
                groupRepository.updateGroup(id, updateRequest)
            } else {
                groupRepository.addGroup(
                    GroupRequest(
                        serviceId = serviceId,
                        subscriptionId = form.subscriptionId,
                        name = cleanName(form.name),
                        totalCost = total,
                        billingCycle = form.cycle,
                        dueDay = dueDay,
                        maxMembers = maxMembers,
                        description = form.description.trim().ifEmpty { null }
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
    // Langganan yang dilepas dikirim JsonNull, deskripsi yang dikosongkan dikirim "".
    private fun buildUpdateRequest(
        form: GroupFormUiState,
        original: Group,
        serviceId: Int,
        total: Long,
        dueDay: Int,
        maxMembers: Int
    ): UpdateGroupRequest? {
        val name = cleanName(form.name)
        val description = form.description.trim()
        val subscription: JsonElement? = when {
            form.subscriptionId == original.subscriptionId -> null
            form.subscriptionId == null -> JsonNull
            else -> JsonPrimitive(form.subscriptionId)
        }
        val request = UpdateGroupRequest(
            serviceId = serviceId.takeIf { it != original.serviceId },
            subscriptionId = subscription,
            name = name.takeIf { it != original.name },
            totalCost = total.takeIf { it != original.totalCost },
            billingCycle = form.cycle.takeIf { it != original.billingCycle },
            dueDay = dueDay.takeIf { it != original.dueDay },
            maxMembers = maxMembers.takeIf { it != original.maxMembers },
            description = description.takeIf { it != original.description.orEmpty() }
        )
        return request.takeIf { it != UpdateGroupRequest() }
    }

    // Isi form: mode ubah memakai data lama.
    // Layanan lama yang sudah nonaktif tetap dimasukkan ke pilihan supaya tetap tampil.
    private fun fillForm(service: List<ServiceSummary>, subscription: List<Subscription>, group: Group?) {
        original = group
        if (group == null) {
            uiState = uiState.copy(serviceList = service, subscriptionList = subscription)
            return
        }
        val oldService = group.service
        val serviceOptions = if (oldService != null && service.none { it.id == oldService.id }) {
            listOf(oldService) + service
        } else {
            service
        }
        uiState = uiState.copy(
            serviceList = serviceOptions,
            subscriptionList = subscription,
            serviceId = group.serviceId,
            subscriptionId = group.subscriptionId,
            name = group.name,
            totalCost = group.totalCost.toString(),
            cycle = group.billingCycle,
            dueDay = group.dueDay.toString(),
            maxMembers = group.maxMembers.toString(),
            description = group.description.orEmpty()
        )
        initialForm = uiState
    }

    // Ubah state dan hapus error (lokal dan server) milik field yang diedit
    private fun edit(vararg field: GroupField, changes: GroupFormUiState.() -> GroupFormUiState) {
        val updated = uiState.changes()
        uiState = updated.copy(
            errorLocal = updated.errorLocal - field.toSet(),
            errorServer = updated.errorServer - field.toSet()
        )
    }

    // errors[] dipetakan ke field form; sisanya (atau message umum) jadi Snackbar
    private fun applyErrors(result: ApiResult.Failure): GroupFormUiState {
        val errorMap = result.mapFieldErrors(GroupField.entries.map { it.api }.toSet())
        val perField = GroupField.entries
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

    // Validasi lokal, disamakan dengan aturan backend (group.validation.js)
    private fun validate(): Boolean {
        val form = uiState
        val error = mutableMapOf<GroupField, Int>()

        val linkedServiceId = form.selectedSubscription?.serviceId
        when {
            form.serviceId == null -> error[GroupField.SERVICE] = R.string.error_service_required
            linkedServiceId != null && linkedServiceId != form.serviceId ->
                error[GroupField.SERVICE] = R.string.error_service_mismatch
        }

        itemNameError(form.name, NAME_MIN..NAME_MAX, R.string.error_group_name_range)
            ?.let { error[GroupField.NAME] = it }
        moneyError(form.totalCost)?.let { error[GroupField.TOTAL] = it }

        val dueDay = form.dueDay.toIntOrNull()
        when {
            form.dueDay.isEmpty() -> error[GroupField.DUE_DAY] = R.string.error_required
            dueDay == null || dueDay !in DUE_DAY_MIN..DUE_DAY_MAX ->
                error[GroupField.DUE_DAY] = R.string.error_due_day_range
        }

        val maxAmount = form.maxMembers.toIntOrNull()
        when {
            form.maxMembers.isEmpty() -> error[GroupField.MAX_MEMBERS] = R.string.error_required
            maxAmount == null || maxAmount !in MEMBERS_MIN..MEMBERS_MAX ->
                error[GroupField.MAX_MEMBERS] = R.string.error_max_members_range
            // Mode ubah: kuota tidak boleh di bawah jumlah anggota yang sudah ada
            maxAmount < (original?.summary?.memberCount ?: 0) ->
                error[GroupField.MAX_MEMBERS] = R.string.error_max_members_below_count
        }

        optionalTextError(form.description, R.string.error_description_too_long)
            ?.let { error[GroupField.DESCRIPTION] = it }

        val errorLocal = error.filter { (field, res) -> res == R.string.error_required || !isUnchanged(field, form) }
        uiState = form.copy(errorLocal = errorLocal, errorServer = emptyMap())
        return errorLocal.isEmpty()
    }

    // Mode ubah: field yang tidak diubah tidak dikirim, jadi data lama tidak ikut divalidasi (sama dengan backend).
    // Field wajib yang kosong tetap ditandai.
    private fun isUnchanged(field: GroupField, form: GroupFormUiState): Boolean {
        val initial = initialForm ?: return false
        return form.valueOf(field) == initial.valueOf(field)
    }

    private fun GroupFormUiState.valueOf(field: GroupField): Any? = when (field) {
        GroupField.SERVICE -> serviceId to subscriptionId // bergantung pada langganan terkait
        GroupField.SUBSCRIPTION -> subscriptionId
        GroupField.NAME -> name
        GroupField.TOTAL -> totalCost
        GroupField.CYCLE -> cycle
        GroupField.DUE_DAY -> dueDay
        GroupField.MAX_MEMBERS -> maxMembers
        GroupField.DESCRIPTION -> description
    }

    companion object {
        // Nama argumen navigasi, dipakai juga oleh Destinasi
        const val ARG_ID = "id"

        private const val NAME_MIN = 3
        private const val NAME_MAX = 50
        private const val SMALL_NUMBER_MAX_DIGITS = 2
        private const val DUE_DAY_MIN = 1
        private const val DUE_DAY_MAX = 28
        private const val MEMBERS_MIN = 2
        private const val MEMBERS_MAX = 20
    }
}
