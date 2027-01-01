package com.example.subtrack.viewmodel

import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.ErrorDetail
import com.example.subtrack.model.dto.Service
import com.example.subtrack.model.dto.ServiceRequest
import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.dto.SubscriptionRequest
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.model.dto.UpdateServiceRequest
import com.example.subtrack.model.dto.UpdateSubscriptionRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.ServiceRepository
import com.example.subtrack.model.repository.SubscriptionRepository
import kotlinx.coroutines.delay

// Response 400 dari server dengan errors[] per field
fun failure(vararg errors: Pair<String, String>) = ApiResult.Failure(
    serverMessage = "Data yang dikirim tidak valid",
    errorField = errors.map { (field, message) -> ErrorDetail(field, message) },
    httpCode = 400
)

// Repository palsu untuk test form: mencatat request dan mengembalikan hasil yang bisa diatur
class FakeServiceRepository : ServiceRepository {
    var saveResult: ApiResult<Service> = ApiResult.Success(SERVICE)
    var delayMs = 0L
    val addRequests = mutableListOf<ServiceRequest>()

    override suspend fun serviceList(q: String?, category: Category?): ApiResult<List<Service>> =
        ApiResult.Success(listOf(SERVICE, SERVICE.copy(id = 2, name = "Spotify")))

    override suspend fun serviceDetail(id: Int): ApiResult<Service> = ApiResult.Success(SERVICE)

    override suspend fun addService(request: ServiceRequest): ApiResult<Service> {
        addRequests += request
        delay(delayMs)
        return saveResult
    }

    override suspend fun updateService(id: Int, request: UpdateServiceRequest): ApiResult<Service> = saveResult

    override suspend fun deleteService(id: Int): ApiResult<Unit> = ApiResult.Success(Unit)

    companion object {
        val SERVICE = Service(id = 1, name = "Netflix", category = Category.STREAMING_VIDEO)
    }
}

class FakeSubscriptionRepository : SubscriptionRepository {
    var saveResult: ApiResult<Subscription> = ApiResult.Success(SUBSCRIPTION)
    var delayMs = 0L
    val addRequests = mutableListOf<SubscriptionRequest>()
    val updateRequests = mutableListOf<UpdateSubscriptionRequest>()

    override suspend fun subscriptionList(status: SubscriptionStatus?, q: String?): ApiResult<List<Subscription>> =
        ApiResult.Success(listOf(SUBSCRIPTION))

    override suspend fun subscriptionDetail(id: Int): ApiResult<Subscription> = ApiResult.Success(SUBSCRIPTION)

    override suspend fun addSubscription(request: SubscriptionRequest): ApiResult<Subscription> {
        addRequests += request
        delay(delayMs)
        return saveResult
    }

    override suspend fun updateSubscription(id: Int, request: UpdateSubscriptionRequest): ApiResult<Subscription> {
        updateRequests += request
        return saveResult
    }

    override suspend fun deleteSubscription(id: Int): ApiResult<Unit> = ApiResult.Success(Unit)

    companion object {
        val SUBSCRIPTION = Subscription(
            id = 5,
            serviceId = 1,
            planName = "Premium",
            price = 186_000,
            billingCycle = BillingCycle.BULANAN,
            startDate = "2026-01-31",
            nextBillingDate = "2026-02-28",
            paymentMethod = "GoPay"
        )
    }
}
