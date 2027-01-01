package com.example.subtrack.viewmodel.payment

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtrack.R
import com.example.subtrack.model.dto.Payment
import com.example.subtrack.model.dto.PaymentRequest
import com.example.subtrack.model.dto.UpdatePaymentRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.PaymentRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import com.example.subtrack.util.MONEY_MAX_DIGITS
import com.example.subtrack.util.ProofPhotoStorage
import com.example.subtrack.util.moneyError
import com.example.subtrack.util.optionalTextError
import com.example.subtrack.util.paidDateError
import com.example.subtrack.util.paymentMethodError
import com.example.subtrack.util.todayApi
import com.example.subtrack.viewmodel.ScreenMessage
import com.example.subtrack.viewmodel.mapFieldErrors
import com.example.subtrack.viewmodel.toScreenMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Field form pembayaran beserta nama field JSON-nya di backend (untuk memetakan errors[])
enum class PaymentField(val api: String) {
    AMOUNT("amount"),
    DATE("paid_at"),
    METHOD("method"),
    PROOF("proof_file_name"),
    NOTES("note")
}

// State form tambah/ubah pembayaran.
// nominal berupa angka murni tanpa titik (titik hanya tampilan di MoneyField).
// proofPhoto = nama file di filesDir/bukti/ yang sedang dipakai form (null = tanpa bukti).
data class PaymentFormUiState(
    val amount: String = "",
    val paymentDate: String = "",
    val method: String = "",
    val notes: String = "",
    val proofPhoto: String? = null,
    val isProcessingPhoto: Boolean = false,
    val errorLocal: Map<PaymentField, Int> = emptyMap(),
    val errorServer: Map<PaymentField, String> = emptyMap(),
    val isSaving: Boolean = false,
    // Pesan Snackbar sekali tampil (error simpan atau gagal menyalin foto)
    val message: ScreenMessage? = null,
    // Terisi saat simpan berhasil: pesan untuk layar sebelumnya, lalu form ditutup
    @param:StringRes val doneMessage: Int? = null
)

// Status memuat data awal (harga langganan saat tambah, data lama saat ubah)
sealed interface PaymentFormLoadState {
    data object Loading : PaymentFormLoadState
    data object Ready : PaymentFormLoadState
    data class Error(val message: ScreenMessage) : PaymentFormLoadState
}

class PaymentFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val paymentRepository: PaymentRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val proofPhotoStorage: ProofPhotoStorage
) : ViewModel() {

    private val subscriptionId: Int = checkNotNull(savedStateHandle.get<Int>(ARG_SUBSCRIPTION_ID))

    // null = mode tambah
    private val paymentId: Int? = savedStateHandle.get<Int>(ARG_PAYMENT_ID)?.takeIf { it > 0 }
    val isEditMode: Boolean get() = paymentId != null

    var uiState by mutableStateOf(PaymentFormUiState())
        private set

    var loadState by mutableStateOf<PaymentFormLoadState>(PaymentFormLoadState.Loading)
        private set

    // Data asli saat mode ubah (untuk mencari field yang berubah dan foto lama)
    private var original: Payment? = null

    // Isi form saat data lama selesai dimuat; null = mode tambah
    private var initialForm: PaymentFormUiState? = null

    // Foto yang baru disalin di form ini dan belum tersimpan ke server.
    // Dihapus jika diganti, dihapus, atau form ditutup tanpa menyimpan.
    private var newPhoto: String? = null

    init {
        loadData()
    }

    fun loadData() {
        loadState = PaymentFormLoadState.Loading
        viewModelScope.launch {
            val id = paymentId
            loadState = if (id != null) {
                when (val result = paymentRepository.paymentDetail(subscriptionId, id)) {
                    is ApiResult.Success -> {
                        fromPayment(result.data)
                        PaymentFormLoadState.Ready
                    }
                    is ApiResult.Failure -> PaymentFormLoadState.Error(result.toScreenMessage())
                }
            } else {
                // Tambah: nominal dan metode default dari data langganan
                when (val result = subscriptionRepository.subscriptionDetail(subscriptionId)) {
                    is ApiResult.Success -> {
                        uiState = uiState.copy(
                            amount = result.data.price.takeIf { it > 0 }?.toString().orEmpty(),
                            paymentDate = todayApi(),
                            method = result.data.paymentMethod.orEmpty()
                        )
                        PaymentFormLoadState.Ready
                    }
                    is ApiResult.Failure -> PaymentFormLoadState.Error(result.toScreenMessage())
                }
            }
        }
    }

    // Hanya angka; panjang dibatasi sesuai kolom DECIMAL(12,0) di backend
    fun onAmountChange(value: String) {
        if (value.all { it.isDigit() } && value.length <= MONEY_MAX_DIGITS) {
            edit(PaymentField.AMOUNT) { copy(amount = value) }
        }
    }

    fun onPaymentDateChange(value: String) = edit(PaymentField.DATE) { copy(paymentDate = value) }

    fun onMethodChange(value: String) = edit(PaymentField.METHOD) { copy(method = value) }

    fun onNotesChange(value: String) = edit(PaymentField.NOTES) { copy(notes = value) }

    // Hasil Photo Picker: salin ke filesDir/bukti/. uri null = pengguna batal memilih.
    fun onPhotoSelected(uri: Uri?) {
        if (uri == null || uiState.isProcessingPhoto) return
        uiState = uiState.copy(isProcessingPhoto = true)
        viewModelScope.launch {
            val name = proofPhotoStorage.save(uri)
            if (name == null) {
                uiState = uiState.copy(isProcessingPhoto = false, message = ScreenMessage(textRes = R.string.error_photo_failed))
                return@launch
            }
            // Foto baru sebelumnya (belum tersimpan) sudah tidak dipakai -> hapus.
            // Foto lama dari server baru dihapus setelah simpan berhasil.
            deleteNewPhoto()
            newPhoto = name
            edit(PaymentField.PROOF) { copy(proofPhoto = name, isProcessingPhoto = false) }
        }
    }

    fun deletePhoto() {
        deleteNewPhoto()
        edit(PaymentField.PROOF) { copy(proofPhoto = null) }
    }

    // File untuk pratinjau; null jika tidak ada di perangkat ini
    fun proofFile(name: String): File? = proofPhotoStorage.getFile(name)

    fun clearMessage() {
        uiState = uiState.copy(message = null)
    }

    fun save() {
        val isBusy = uiState.isSaving || uiState.isProcessingPhoto || uiState.doneMessage != null
        if (isBusy || !validate()) return
        val form = uiState
        val amount = form.amount.toLongOrNull() ?: return

        val id = paymentId
        val sourceData = original
        val updateRequest = if (id != null && sourceData != null) buildUpdateRequest(form, sourceData, amount) else null
        // Mode ubah tanpa perubahan: langsung tutup form
        if (id != null && updateRequest == null) {
            uiState = form.copy(doneMessage = R.string.msg_no_changes)
            return
        }

        uiState = form.copy(isSaving = true, message = null)
        viewModelScope.launch {
            val result = if (id != null && updateRequest != null) {
                paymentRepository.updatePayment(subscriptionId, id, updateRequest)
            } else {
                paymentRepository.addPayment(
                    subscriptionId,
                    PaymentRequest(
                        amount = amount,
                        paidAt = form.paymentDate,
                        method = form.method.trim().ifEmpty { null },
                        proofFileName = form.proofPhoto,
                        note = form.notes.trim().ifEmpty { null }
                    )
                )
            }
            uiState = when (result) {
                is ApiResult.Success -> {
                    // Foto baru sekarang milik data di server; foto lama yang diganti/dihapus dibuang
                    newPhoto = null
                    val oldPhoto = sourceData?.validProofFileName
                    if (oldPhoto != null && oldPhoto != form.proofPhoto) {
                        withContext(Dispatchers.IO) { proofPhotoStorage.delete(oldPhoto) }
                    }
                    uiState.copy(isSaving = false, doneMessage = R.string.msg_saved)
                }
                is ApiResult.Failure -> applyErrors(result).copy(isSaving = false)
            }
        }
    }

    // Form ditutup tanpa menyimpan -> foto yang sempat disalin tidak dipakai, hapus
    override fun onCleared() {
        deleteNewPhoto()
    }

    private fun deleteNewPhoto() {
        proofPhotoStorage.delete(newPhoto)
        newPhoto = null
    }

    private fun fromPayment(payment: Payment) {
        original = payment
        uiState = uiState.copy(
            amount = payment.amount.toString(),
            paymentDate = payment.paidAt.take(DATE_LENGTH),
            method = payment.method.orEmpty(),
            notes = payment.note.orEmpty(),
            proofPhoto = payment.validProofFileName
        )
        initialForm = uiState
    }

    // Hanya field yang berubah yang diisi. Teks yang dikosongkan dikirim "" (aturan PUT backend).
    private fun buildUpdateRequest(form: PaymentFormUiState, original: Payment, amount: Long): UpdatePaymentRequest? {
        val method = form.method.trim()
        val notes = form.notes.trim()
        val photo = form.proofPhoto.orEmpty()
        val request = UpdatePaymentRequest(
            amount = amount.takeIf { it != original.amount },
            paidAt = form.paymentDate.takeIf { it != original.paidAt.take(DATE_LENGTH) },
            method = method.takeIf { it != original.method.orEmpty() },
            proofFileName = photo.takeIf { it != original.validProofFileName.orEmpty() },
            note = notes.takeIf { it != original.note.orEmpty() }
        )
        return request.takeIf { it != UpdatePaymentRequest() }
    }

    // Ubah state dan hapus error (lokal dan server) milik field yang diedit
    private fun edit(vararg field: PaymentField, changes: PaymentFormUiState.() -> PaymentFormUiState) {
        val updated = uiState.changes()
        uiState = updated.copy(
            errorLocal = updated.errorLocal - field.toSet(),
            errorServer = updated.errorServer - field.toSet()
        )
    }

    // errors[] dipetakan ke field form; sisanya (atau message umum) jadi Snackbar
    private fun applyErrors(result: ApiResult.Failure): PaymentFormUiState {
        val errorMap = result.mapFieldErrors(PaymentField.entries.map { it.api }.toSet())
        val perField = PaymentField.entries
            .mapNotNull { field -> errorMap.perField[field.api]?.let { field to it } }
            .toMap()
        // Error foto tidak punya field teks, jadi tampil sebagai Snackbar
        val errorProof = perField[PaymentField.PROOF]
        return uiState.copy(
            errorServer = perField,
            message = when {
                errorMap.generalMessage != null -> ScreenMessage(serverText = errorMap.generalMessage)
                errorProof != null -> ScreenMessage(serverText = errorProof)
                perField.isNotEmpty() -> null
                else -> result.toScreenMessage()
            }
        )
    }

    // Validasi lokal, disamakan dengan payment.validation.js di backend
    private fun validate(): Boolean {
        val form = uiState
        val error = mutableMapOf<PaymentField, Int>()

        moneyError(form.amount)?.let { error[PaymentField.AMOUNT] = it }
        paidDateError(form.paymentDate)?.let { error[PaymentField.DATE] = it }
        paymentMethodError(form.method)?.let { error[PaymentField.METHOD] = it }
        optionalTextError(form.notes, R.string.error_notes_too_long)?.let { error[PaymentField.NOTES] = it }

        val errorLocal = error.filter { (field, res) -> res == R.string.error_required || !isUnchanged(field, form) }
        uiState = form.copy(errorLocal = errorLocal, errorServer = emptyMap())
        return errorLocal.isEmpty()
    }

    // Mode ubah: field yang tidak diubah tidak dikirim, jadi data lama tidak ikut divalidasi (sama dengan backend).
    // Field wajib yang kosong tetap ditandai.
    private fun isUnchanged(field: PaymentField, form: PaymentFormUiState): Boolean {
        val initial = initialForm ?: return false
        return form.valueOf(field) == initial.valueOf(field)
    }

    private fun PaymentFormUiState.valueOf(field: PaymentField): Any? = when (field) {
        PaymentField.AMOUNT -> amount
        PaymentField.DATE -> paymentDate
        PaymentField.METHOD -> method
        PaymentField.PROOF -> proofPhoto
        PaymentField.NOTES -> notes
    }

    companion object {
        // Nama argumen navigasi, dipakai juga oleh Destinasi
        const val ARG_SUBSCRIPTION_ID = "idLangganan"
        const val ARG_PAYMENT_ID = "idPembayaran"

        private const val DATE_LENGTH = 10
    }
}
