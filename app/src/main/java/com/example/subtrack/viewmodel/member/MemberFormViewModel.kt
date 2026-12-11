package com.example.subtrack.viewmodel.member

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.model.dto.MemberRequest
import com.example.subtrack.model.dto.UpdateMemberRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.MemberRepository
import com.example.subtrack.util.todayApi
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.mapFieldErrors
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.launch

// Field form anggota beserta nama field JSON-nya di backend (untuk memetakan errors[])
enum class MemberField(val api: String) {
    NAME("member_name"),
    CONTACT("contact"),
    DUES("share_amount"),
    STATUS("dues_status"),
    DATE("paid_at"),
    NOTES("note")
}

// State form tambah/ubah anggota.
// iuran berupa angka murni tanpa titik; kosong saat tambah = dibagi rata oleh server.
// paymentDate hanya dipakai jika status LUNAS; kosong = diisi tanggal hari ini.
data class MemberFormUiState(
    val name: String = "",
    val contact: String = "",
    val dues: String = "",
    val status: DuesStatus = DuesStatus.BELUM_LUNAS,
    val paymentDate: String = "",
    val notes: String = "",
    val errorLocal: Map<MemberField, Int> = emptyMap(),
    val errorServer: Map<MemberField, String> = emptyMap(),
    val isSaving: Boolean = false,
    // Pesan Snackbar sekali tampil (contoh error 409 grup penuh)
    val message: ScreenMessage? = null,
    // Terisi saat simpan berhasil: pesan untuk layar detail grup, lalu form ditutup
    @param:StringRes val doneMessage: Int? = null
)

// Status memuat data lama (hanya mode ubah)
sealed interface MemberFormLoadState {
    data object Loading : MemberFormLoadState
    data object Ready : MemberFormLoadState
    data class Error(val message: ScreenMessage) : MemberFormLoadState
}

class MemberFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val memberRepository: MemberRepository
) : ViewModel() {

    private val groupId: Int = checkNotNull(savedStateHandle.get<Int>(ARG_GROUP_ID))

    // null = mode tambah
    private val memberId: Int? = savedStateHandle.get<Int>(ARG_MEMBER_ID)?.takeIf { it > 0 }
    val isEditMode: Boolean get() = memberId != null

    var uiState by mutableStateOf(MemberFormUiState())
        private set

    var loadState by mutableStateOf<MemberFormLoadState>(
        if (isEditMode) MemberFormLoadState.Loading else MemberFormLoadState.Ready
    )
        private set

    // Data asli saat mode ubah (untuk mencari field yang berubah)
    private var original: Member? = null

    init {
        if (isEditMode) loadData()
    }

    fun loadData() {
        val id = memberId ?: return
        loadState = MemberFormLoadState.Loading
        viewModelScope.launch {
            loadState = when (val result = memberRepository.memberDetail(groupId, id)) {
                is ApiResult.Success -> {
                    fromMember(result.data)
                    MemberFormLoadState.Ready
                }
                is ApiResult.Failure -> MemberFormLoadState.Error(result.toScreenMessage())
            }
        }
    }

    fun onNameChange(value: String) = edit(MemberField.NAME) { copy(name = value) }

    fun onContactChange(value: String) = edit(MemberField.CONTACT) { copy(contact = value) }

    // Hanya angka; panjang dibatasi sesuai kolom DECIMAL(12,0) di backend
    fun onDuesChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= DUES_MAX_DIGITS) {
            edit(MemberField.DUES) { copy(dues = value) }
        }
    }

    // Belum lunas tidak punya tanggal bayar (server juga mengosongkannya)
    fun onStatusChange(value: DuesStatus) = edit(MemberField.STATUS, MemberField.DATE) {
        copy(status = value, paymentDate = if (value == DuesStatus.LUNAS) paymentDate else "")
    }

    fun onPaymentDateChange(value: String) = edit(MemberField.DATE) { copy(paymentDate = value) }

    fun onNotesChange(value: String) = edit(MemberField.NOTES) { copy(notes = value) }

    fun clearMessage() {
        uiState = uiState.copy(message = null)
    }

    fun save() {
        if (uiState.isSaving || !validate()) return
        val form = uiState

        val id = memberId
        val sourceData = original
        val updateRequest = if (id != null && sourceData != null) buildUpdateRequest(form, sourceData) else null
        // Mode ubah tanpa perubahan: langsung tutup form
        if (id != null && updateRequest == null) {
            uiState = form.copy(doneMessage = R.string.msg_no_changes)
            return
        }

        uiState = form.copy(isSaving = true, message = null)
        viewModelScope.launch {
            val result = if (id != null && updateRequest != null) {
                memberRepository.updateMember(groupId, id, updateRequest)
            } else {
                memberRepository.addMember(
                    groupId,
                    MemberRequest(
                        memberName = form.name.trim(),
                        contact = form.contact.trim().ifEmpty { null },
                        // null = dibagi rata oleh server
                        shareAmount = form.dues.toLongOrNull(),
                        duesStatus = form.status,
                        paidAt = form.paymentDate.takeIf { form.status == DuesStatus.LUNAS && it.isNotEmpty() },
                        note = form.notes.trim().ifEmpty { null }
                    )
                )
            }
            uiState = when (result) {
                is ApiResult.Success -> uiState.copy(isSaving = false, doneMessage = R.string.msg_saved)
                is ApiResult.Failure -> applyErrors(result).copy(isSaving = false)
            }
        }
    }

    private fun fromMember(member: Member) {
        original = member
        uiState = uiState.copy(
            name = member.memberName,
            contact = member.contact.orEmpty(),
            dues = member.shareAmount.takeIf { it > 0 }?.toString().orEmpty(),
            status = member.duesStatus,
            paymentDate = member.paidAt?.take(DATE_LENGTH).orEmpty(),
            notes = member.note.orEmpty()
        )
    }

    // Hanya field yang berubah yang diisi. Teks yang dikosongkan dikirim "" (aturan PUT backend).
    // Lunas dengan tanggal kosong dikirim tanggal hari ini; belum lunas tidak mengirim tanggal.
    private fun buildUpdateRequest(form: MemberFormUiState, original: Member): UpdateMemberRequest? {
        val name = form.name.trim()
        val contact = form.contact.trim()
        val notes = form.notes.trim()
        val originalDate = original.paidAt?.take(DATE_LENGTH)
        val date = if (form.status == DuesStatus.LUNAS) form.paymentDate.ifEmpty { todayApi() } else null
        val request = UpdateMemberRequest(
            memberName = name.takeIf { it != original.memberName },
            contact = contact.takeIf { it != original.contact.orEmpty() },
            shareAmount = form.dues.toLongOrNull()?.takeIf { it != original.shareAmount },
            duesStatus = form.status.takeIf { it != original.duesStatus },
            paidAt = date?.takeIf { it != originalDate },
            note = notes.takeIf { it != original.note.orEmpty() }
        )
        return request.takeIf { it != UpdateMemberRequest() }
    }

    // Ubah state dan hapus error (lokal dan server) milik field yang diedit
    private fun edit(vararg field: MemberField, changes: MemberFormUiState.() -> MemberFormUiState) {
        val updated = uiState.changes()
        uiState = updated.copy(
            errorLocal = updated.errorLocal - field.toSet(),
            errorServer = updated.errorServer - field.toSet()
        )
    }

    // errors[] dipetakan ke field form; sisanya (atau message umum) jadi Snackbar.
    // 409 = grup sudah penuh: pesan server ditampilkan di Snackbar.
    private fun applyErrors(result: ApiResult.Failure): MemberFormUiState {
        val errorMap = result.mapFieldErrors(MemberField.entries.map { it.api }.toSet())
        val perField = MemberField.entries
            .mapNotNull { field -> errorMap.perField[field.api]?.let { field to it } }
            .toMap()
        val failureMessage = when {
            result.httpCode == GROUP_FULL_CODE ->
                ScreenMessage(serverText = result.serverMessage, textRes = R.string.error_group_full)
            errorMap.generalMessage != null -> ScreenMessage(serverText = errorMap.generalMessage)
            perField.isNotEmpty() -> null
            else -> result.toScreenMessage()
        }
        return uiState.copy(errorServer = perField, message = failureMessage)
    }

    // Validasi lokal, disamakan dengan member.validation.js di backend
    private fun validate(): Boolean {
        val form = uiState
        val error = mutableMapOf<MemberField, Int>()

        val name = form.name.trim()
        when {
            name.isEmpty() -> error[MemberField.NAME] = R.string.error_required
            name.length !in NAME_MIN..NAME_MAX -> error[MemberField.NAME] = R.string.error_member_name_range
        }

        if (form.contact.trim().length > CONTACT_MAX) error[MemberField.CONTACT] = R.string.error_contact_too_long

        // Iuran opsional saat tambah (dibagi rata), wajib saat ubah karena server tidak bisa mengosongkannya
        val dues = form.dues.toLongOrNull()
        when {
            form.dues.isEmpty() -> if (isEditMode) error[MemberField.DUES] = R.string.error_required
            dues == null -> error[MemberField.DUES] = R.string.error_invalid_number
            dues <= 0 -> error[MemberField.DUES] = R.string.error_must_be_positive
        }

        if (form.notes.trim().length > NOTES_MAX) error[MemberField.NOTES] = R.string.error_notes_too_long

        uiState = form.copy(errorLocal = error, errorServer = emptyMap())
        return error.isEmpty()
    }

    companion object {
        // Nama argumen navigasi, dipakai juga oleh Destinasi
        const val ARG_GROUP_ID = "idGrup"
        const val ARG_MEMBER_ID = "idAnggota"

        private const val NAME_MIN = 2
        private const val NAME_MAX = 50
        private const val CONTACT_MAX = 100
        private const val NOTES_MAX = 255
        private const val DUES_MAX_DIGITS = 12
        private const val DATE_LENGTH = 10
        private const val GROUP_FULL_CODE = 409
    }
}
