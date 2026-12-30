package com.example.subtrack.viewmodel.dashboard

import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.DashboardData
import com.example.subtrack.model.dto.ServiceSummary
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.dto.SubscriptionRequest
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.model.dto.UpcomingBill
import com.example.subtrack.model.dto.UpdateSubscriptionRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.DashboardRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import com.example.subtrack.viewmodel.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Kategori layanan untuk warna inisial di daftar tagihan dashboard
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val subscriptions = FakeSubscriptionRepository()

    private fun viewModel(bills: List<UpcomingBill>) = DashboardViewModel(
        object : DashboardRepository {
            override suspend fun summary(days: Int) = ApiResult.Success(DashboardData(upcomingBills = bills))
        },
        subscriptions
    )

    @Test
    fun upcomingBills_getCategoryFromSubscriptions() = runTest {
        val viewModel = viewModel(listOf(BILL))
        viewModel.onScreenShown()
        advanceUntilIdle()

        assertEquals(mapOf(2 to Category.MUSIK), (viewModel.uiState as DashboardUiState.Success).categories)
    }

    @Test
    fun categoryFailure_keepsDashboardWithoutError() = runTest {
        subscriptions.result = ApiResult.Failure()
        val viewModel = viewModel(listOf(BILL))
        viewModel.onScreenShown()
        advanceUntilIdle()

        assertTrue((viewModel.uiState as DashboardUiState.Success).categories.isEmpty())
        assertNull(viewModel.message)
    }

    // Admin tidak punya tagihan, jadi daftar langganan tidak perlu diminta
    @Test
    fun withoutUpcomingBills_subscriptionsAreNotRequested() = runTest {
        viewModel(emptyList()).onScreenShown()
        advanceUntilIdle()

        assertEquals(0, subscriptions.calls)
    }

    private class FakeSubscriptionRepository : SubscriptionRepository {
        var result: ApiResult<List<Subscription>> = ApiResult.Success(listOf(SUBSCRIPTION))
        var calls = 0

        override suspend fun subscriptionList(status: SubscriptionStatus?, q: String?): ApiResult<List<Subscription>> {
            calls++
            return result
        }

        override suspend fun subscriptionDetail(id: Int) = ApiResult.Success(SUBSCRIPTION)
        override suspend fun addSubscription(request: SubscriptionRequest) = ApiResult.Success(SUBSCRIPTION)
        override suspend fun updateSubscription(id: Int, request: UpdateSubscriptionRequest) =
            ApiResult.Success(SUBSCRIPTION)
        override suspend fun deleteSubscription(id: Int) = ApiResult.Success(Unit)
    }

    private companion object {
        val BILL = UpcomingBill(id = 2, serviceName = "Spotify", planName = "Family")
        val SUBSCRIPTION = Subscription(
            id = 2,
            serviceId = 4,
            planName = "Family",
            price = 86_900,
            billingCycle = BillingCycle.BULANAN,
            startDate = "2026-09-12",
            service = ServiceSummary(id = 4, name = "Spotify", category = Category.MUSIK)
        )
    }
}
