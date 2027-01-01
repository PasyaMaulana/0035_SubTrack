package com.example.subtrack.viewmodel.payment

import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.R
import com.example.subtrack.model.dto.Payment
import com.example.subtrack.model.dto.PaymentList
import com.example.subtrack.model.dto.PaymentRequest
import com.example.subtrack.model.dto.UpdatePaymentRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.PaymentRepository
import com.example.subtrack.util.ProofPhotoStorage
import com.example.subtrack.util.todayDate
import com.example.subtrack.viewmodel.FakeSubscriptionRepository
import com.example.subtrack.viewmodel.MainDispatcherRule
import com.example.subtrack.viewmodel.failure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Validasi form pembayaran
@OptIn(ExperimentalCoroutinesApi::class)
class PaymentFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakePaymentRepository()

    private fun viewModel(paymentId: Int = -1) = PaymentFormViewModel(
        SavedStateHandle(
            mapOf(PaymentFormViewModel.ARG_SUBSCRIPTION_ID to 5, PaymentFormViewModel.ARG_PAYMENT_ID to paymentId)
        ),
        repository,
        FakeSubscriptionRepository(),
        ProofPhotoStorage(NoFileContext())
    )

    private fun save(change: PaymentFormViewModel.() -> Unit = {}) = viewModel().apply {
        change()
        save()
    }

    private fun errorOf(field: PaymentField, change: PaymentFormViewModel.() -> Unit) =
        save(change).uiState.errorLocal[field]

    @Test
    fun severalInvalidFields_areMarkedTogether() {
        val viewModel = save {
            onAmountChange("")
            onPaymentDateChange("")
            onMethodChange("12345")
            onNotesChange("a".repeat(256))
        }
        assertEquals(
            mapOf(
                PaymentField.AMOUNT to R.string.error_required,
                PaymentField.DATE to R.string.error_required,
                PaymentField.METHOD to R.string.error_method_is_number,
                PaymentField.NOTES to R.string.error_notes_too_long
            ),
            viewModel.uiState.errorLocal
        )
        assertTrue(repository.addRequests.isEmpty())
    }

    @Test
    fun amount() {
        assertEquals(R.string.error_must_be_positive, errorOf(PaymentField.AMOUNT) { onAmountChange("0") })
        assertNull(errorOf(PaymentField.AMOUNT) { onAmountChange("1") })
        val viewModel = save { onAmountChange("999999999999"); onAmountChange("1000000000000") }
        assertEquals("999999999999", viewModel.uiState.amount)
        assertTrue(viewModel.uiState.errorLocal.isEmpty())
    }

    @Test
    fun paymentDate() {
        fun error(date: String) = errorOf(PaymentField.DATE) { onPaymentDateChange(date) }
        assertNull(error(todayDate().toString()))
        assertEquals(R.string.error_paid_date_in_future, error(todayDate().plusDays(1).toString()))
        assertNull(error("2000-01-01"))
        assertEquals(R.string.error_date_too_early, error("1999-12-31"))
    }

    @Test
    fun method_andBlankTextIsNotSent() {
        fun error(method: String) = errorOf(PaymentField.METHOD) { onMethodChange(method) }
        listOf("GoPay", "BCA 1234", "a".repeat(30)).forEach { assertNull(error(it)) }
        assertEquals(R.string.error_method_is_number, error("BCA 1234567890"))
        assertEquals(R.string.error_method_too_long, error("a".repeat(31)))
        save { onMethodChange("   "); onNotesChange("   ") }
        assertNull(repository.addRequests.last().method)
        assertNull(repository.addRequests.last().note)
        assertNull(errorOf(PaymentField.NOTES) { onNotesChange("a".repeat(255)) })
    }

    @Test
    fun serverErrorsGoToFields_clearOnEdit_and409IsShown() {
        repository.result = failure("paid_at" to "Tanggal salah", "method" to "Metode salah")
        val viewModel = save()
        assertEquals(
            mapOf(PaymentField.DATE to "Tanggal salah", PaymentField.METHOD to "Metode salah"),
            viewModel.uiState.errorServer
        )
        viewModel.onMethodChange("OVO")
        assertEquals(setOf(PaymentField.DATE), viewModel.uiState.errorServer.keys)

        repository.result = ApiResult.Failure(serverMessage = "Data sudah terdaftar", httpCode = 409)
        assertEquals("Data sudah terdaftar", save().uiState.message?.serverText)
    }

    @Test
    fun editMode_sendsOnlyChangedFields() {
        val viewModel = viewModel(paymentId = 9)
        viewModel.onNotesChange("lunas")
        viewModel.save()
        assertEquals(listOf(UpdatePaymentRequest(note = "lunas")), repository.updateRequests)
    }

    @Test
    fun doubleTap_sendsOnce_evenAfterSuccess() = runTest {
        repository.delayMs = 100
        val viewModel = save()
        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(1, repository.addRequests.size)
    }

    // Test ini tidak menyentuh foto, jadi ProofPhotoStorage cukup diberi context kosong
    private class NoFileContext : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    private class FakePaymentRepository : PaymentRepository {
        var result: ApiResult<Payment> = ApiResult.Success(PAYMENT)
        var delayMs = 0L
        val addRequests = mutableListOf<PaymentRequest>()
        val updateRequests = mutableListOf<UpdatePaymentRequest>()

        override suspend fun paymentList(subscriptionId: Int, q: String?, month: String?): ApiResult<PaymentList> =
            ApiResult.Success(PaymentList())

        override suspend fun paymentDetail(subscriptionId: Int, paymentId: Int): ApiResult<Payment> =
            ApiResult.Success(PAYMENT)

        override suspend fun addPayment(subscriptionId: Int, request: PaymentRequest): ApiResult<Payment> {
            addRequests += request
            delay(delayMs)
            return result
        }

        override suspend fun updatePayment(
            subscriptionId: Int,
            paymentId: Int,
            request: UpdatePaymentRequest
        ): ApiResult<Payment> {
            updateRequests += request
            return result
        }

        override suspend fun deletePayment(subscriptionId: Int, paymentId: Int): ApiResult<Unit> =
            ApiResult.Success(Unit)
    }

    private companion object {
        val PAYMENT = Payment(id = 9, subscriptionId = 5, amount = 186_000, paidAt = "2026-12-01", method = "GoPay")
    }
}
