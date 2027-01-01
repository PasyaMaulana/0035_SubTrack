package com.example.subtrack.viewmodel.subscription

import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.R
import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.model.dto.ServiceSummary
import com.example.subtrack.model.dto.UpdateSubscriptionRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.util.maxPlanDate
import com.example.subtrack.util.todayDate
import com.example.subtrack.viewmodel.FakeServiceRepository
import com.example.subtrack.viewmodel.FakeSubscriptionRepository
import com.example.subtrack.viewmodel.MainDispatcherRule
import com.example.subtrack.viewmodel.failure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// Validasi form langganan
@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeSubscriptionRepository()

    private fun viewModel(id: Int? = null) = SubscriptionFormViewModel(
        SavedStateHandle(if (id == null) emptyMap() else mapOf(SubscriptionFormViewModel.ARG_ID to id)),
        repository,
        FakeServiceRepository()
    )

    private fun save(change: SubscriptionFormViewModel.() -> Unit = {}) = viewModel().apply {
        onServiceChange(SERVICE)
        onPlanNameChange("Premium")
        onPriceChange("186000")
        onStartDateChange("2026-01-31")
        change()
        save()
    }

    private fun errorOf(field: SubscriptionField, change: SubscriptionFormViewModel.() -> Unit) =
        save(change).uiState.errorLocal[field]

    @Test
    fun emptyForm_marksAllRequiredFields() {
        val viewModel = viewModel()
        viewModel.onStartDateChange("")
        viewModel.onPlanNameChange("   ")
        viewModel.save()
        assertEquals(
            mapOf(
                SubscriptionField.SERVICE to R.string.error_service_required,
                SubscriptionField.PLAN to R.string.error_required,
                SubscriptionField.PRICE to R.string.error_required,
                SubscriptionField.START_DATE to R.string.error_required
            ),
            viewModel.uiState.errorLocal
        )
        assertTrue(repository.addRequests.isEmpty())
    }

    @Test
    fun planName() {
        fun error(name: String) = errorOf(SubscriptionField.PLAN) { onPlanNameChange(name) }
        listOf("a", "100", "a".repeat(50)).forEach { assertNull(error(it)) }
        assertEquals(R.string.error_plan_name_too_long, error("a".repeat(51)))
        assertEquals(R.string.error_name_needs_letter_or_digit, error("---"))
    }

    @Test
    fun price_zeroAndMaximumAllowed_thirteenDigitsIgnored() {
        assertNull(errorOf(SubscriptionField.PRICE) { onPriceChange("0") })
        val viewModel = save { onPriceChange("999999999999"); onPriceChange("1000000000000") }
        assertEquals("999999999999", viewModel.uiState.price)
        assertTrue(viewModel.uiState.errorLocal.isEmpty())
    }

    @Test
    fun startDate() {
        fun error(date: String) = errorOf(SubscriptionField.START_DATE) { onStartDateChange(date) }
        assertNull(error("2000-01-01"))
        assertEquals(R.string.error_date_too_early, error("1999-12-31"))
        assertNull(error(maxPlanDate().toString()))
        assertEquals(R.string.error_date_too_far, error(maxPlanDate().plusDays(1).toString()))
    }

    // Mulai hari ini dan bulanan: jadwalnya sebulan lagi, longgar 7 hari
    @Test
    fun nextBilling_mustFollowCycle() {
        val today = todayDate()
        val due = today.plusMonths(1)
        fun error(date: LocalDate?, cycle: BillingCycle = BillingCycle.BULANAN) = errorOf(SubscriptionField.NEXT_BILLING) {
            onStartDateChange(today.toString())
            onCycleChange(cycle)
            onNextBillingChange(date?.toString().orEmpty())
        }
        listOf(null, due, due.minusDays(7), due.plusDays(7)).forEach { assertNull("$it", error(it)) }
        listOf(due.minusDays(8), due.plusDays(8), today.plusYears(1))
            .forEach { assertEquals("$it", R.string.error_bill_cycle_mismatch, error(it)) }
        assertEquals(R.string.error_bill_before_start, error(today.minusDays(1)))
        assertNull(error(today.plusYears(1), BillingCycle.TAHUNAN))
        assertNull(error(today.plusMonths(3), BillingCycle.TRIWULAN))
        assertEquals(R.string.error_bill_cycle_mismatch, error(due, BillingCycle.TAHUNAN))
    }

    @Test
    fun nextBilling_changingCycle_clearsOldError() {
        val viewModel = save {
            onStartDateChange(todayDate().toString())
            onNextBillingChange(todayDate().plusYears(1).toString())
        }
        assertEquals(setOf(SubscriptionField.NEXT_BILLING), viewModel.uiState.errorLocal.keys)
        assertTrue(repository.addRequests.isEmpty())
        viewModel.onCycleChange(BillingCycle.TAHUNAN)
        assertTrue(viewModel.uiState.errorLocal.isEmpty())
        viewModel.save()
        assertEquals(1, repository.addRequests.size)
    }

    @Test
    fun nextBilling_emptyIsNotSent_filledIsSent() {
        val bill = todayDate().plusMonths(1).toString()
        save()
        save {
            onStartDateChange(todayDate().toString())
            onNextBillingChange(bill)
        }
        assertEquals(listOf(null, bill), repository.addRequests.map { it.nextBillingDate })
    }

    @Test
    fun methodAndNotes() {
        fun error(method: String) = errorOf(SubscriptionField.METHOD) { onPaymentMethodChange(method) }
        listOf("", "  ", "GoPay", "BCA 1234", "a".repeat(30)).forEach { assertNull(error(it)) }
        listOf("12345", "BCA 1234567890").forEach { assertEquals(R.string.error_method_is_number, error(it)) }
        assertEquals(R.string.error_method_too_long, error("a".repeat(31)))
        assertNull(errorOf(SubscriptionField.NOTES) { onNotesChange("a".repeat(255)) })
        assertEquals(R.string.error_notes_too_long, errorOf(SubscriptionField.NOTES) { onNotesChange("a".repeat(256)) })
    }

    @Test
    fun serverErrorsGoToFields_clearOnEdit_and409IsShown() {
        repository.saveResult = failure(
            "next_billing_date" to "Tanggal salah", "service_id" to "Layanan salah", "payment_method" to "Metode salah"
        )
        val viewModel = save()
        assertEquals(
            mapOf(
                SubscriptionField.NEXT_BILLING to "Tanggal salah",
                SubscriptionField.SERVICE to "Layanan salah",
                SubscriptionField.METHOD to "Metode salah"
            ),
            viewModel.uiState.errorServer
        )
        assertNull(viewModel.uiState.message)
        viewModel.onNextBillingChange("2026-03-15")
        assertTrue(SubscriptionField.NEXT_BILLING !in viewModel.uiState.errorServer)

        repository.saveResult = ApiResult.Failure(messageRes = R.string.error_conflict, httpCode = 409)
        assertEquals(R.string.error_conflict, save().uiState.message?.textRes)
    }

    @Test
    fun editMode_movingStartPastNextBilling_isRejected_andOnlyChangesAreSent() {
        val viewModel = viewModel(id = 5)
        viewModel.onStartDateChange("2026-03-01")
        viewModel.save()
        assertEquals(mapOf(SubscriptionField.NEXT_BILLING to R.string.error_bill_before_start), viewModel.uiState.errorLocal)
        assertTrue(repository.updateRequests.isEmpty())

        // Tanggal mulai dan tagihan dibetulkan bersamaan
        val today = todayDate()
        viewModel.onStartDateChange(today.toString())
        viewModel.onNextBillingChange(today.plusMonths(1).toString())
        viewModel.save()
        assertEquals(
            listOf(UpdateSubscriptionRequest(startDate = "$today", nextBillingDate = "${today.plusMonths(1)}")),
            repository.updateRequests
        )
    }

    // Tagihan lama yang sudah lewat tidak menghalangi perubahan field lain
    @Test
    fun editMode_overdueBillUntouched_doesNotBlockOtherChanges() {
        val viewModel = viewModel(id = 5)
        viewModel.onNotesChange("catatan")
        viewModel.save()
        assertEquals(listOf(UpdateSubscriptionRequest(notes = "catatan")), repository.updateRequests)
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

    private companion object {
        val SERVICE = FakeServiceRepository.SERVICE.let { ServiceSummary(it.id, it.name, it.category) }
    }
}
