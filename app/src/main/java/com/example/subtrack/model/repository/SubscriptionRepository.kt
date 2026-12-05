package com.example.subtrack.model.repository

import com.example.subtrack.model.dto.Subscription
import com.example.subtrack.model.dto.SubscriptionRequest
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.model.dto.UpdateSubscriptionRequest
import com.example.subtrack.model.network.SubscriptionApi
import kotlinx.serialization.json.Json

// Kontrak repository langganan milik user yang login
interface SubscriptionRepository {
    // status dan q null = tanpa filter. q mencari berdasarkan nama layanan.
    suspend fun subscriptionList(status: SubscriptionStatus? = null, q: String? = null): ApiResult<List<Subscription>>

    suspend fun subscriptionDetail(id: Int): ApiResult<Subscription>

    suspend fun addSubscription(request: SubscriptionRequest): ApiResult<Subscription>

    // Field null tidak diubah; untuk mengosongkan teks kirim ""
    suspend fun updateSubscription(id: Int, request: UpdateSubscriptionRequest): ApiResult<Subscription>

    // Riwayat pembayaran ikut terhapus di server (CASCADE)
    suspend fun deleteSubscription(id: Int): ApiResult<Unit>
}

class NetworkSubscriptionRepository(
    private val subscriptionApi: SubscriptionApi,
    private val json: Json
) : SubscriptionRepository {

    override suspend fun subscriptionList(status: SubscriptionStatus?, q: String?): ApiResult<List<Subscription>> =
        callApi(json) {
            subscriptionApi.getSubscriptions(status = status, q = q?.trim()?.ifEmpty { null })
        }

    override suspend fun subscriptionDetail(id: Int): ApiResult<Subscription> =
        callApi(json) { subscriptionApi.getSubscription(id) }

    override suspend fun addSubscription(request: SubscriptionRequest): ApiResult<Subscription> =
        callApi(json) { subscriptionApi.createSubscription(request) }

    override suspend fun updateSubscription(id: Int, request: UpdateSubscriptionRequest): ApiResult<Subscription> =
        callApi(json) { subscriptionApi.updateSubscription(id, request) }

    override suspend fun deleteSubscription(id: Int): ApiResult<Unit> =
        callApiWithoutData(json) { subscriptionApi.deleteSubscription(id) }
}
