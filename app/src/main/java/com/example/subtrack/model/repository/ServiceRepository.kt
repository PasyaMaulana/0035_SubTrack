package com.example.subtrack.model.repository

import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.Service
import com.example.subtrack.model.dto.ServiceRequest
import com.example.subtrack.model.dto.UpdateServiceRequest
import com.example.subtrack.model.network.ServiceApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

// Kontrak repository katalog layanan yang dipakai ViewModel
interface ServiceRepository {
    // q dan category null = tanpa filter
    suspend fun serviceList(q: String? = null, category: Category? = null): ApiResult<List<Service>>

    suspend fun serviceDetail(id: Int): ApiResult<Service>

    suspend fun addService(request: ServiceRequest): ApiResult<Service>

    // Field null tidak diubah. websiteUrl = "" berarti URL dikosongkan.
    suspend fun updateService(id: Int, request: UpdateServiceRequest): ApiResult<Service>

    suspend fun deleteService(id: Int): ApiResult<Unit>
}

class NetworkServiceRepository(
    private val serviceApi: ServiceApi,
    private val json: Json
) : ServiceRepository {

    override suspend fun serviceList(q: String?, category: Category?): ApiResult<List<Service>> =
        callApi(json) { serviceApi.getServices(q = q?.trim()?.ifEmpty { null }, category = category) }

    override suspend fun serviceDetail(id: Int): ApiResult<Service> =
        callApi(json) { serviceApi.getService(id) }

    override suspend fun addService(request: ServiceRequest): ApiResult<Service> =
        callApi(json) { serviceApi.createService(request) }

    override suspend fun updateService(id: Int, request: UpdateServiceRequest): ApiResult<Service> =
        callApi(json) { serviceApi.updateService(id, updateBody(request)) }

    override suspend fun deleteService(id: Int): ApiResult<Unit> =
        callApiWithoutData(json) { serviceApi.deleteService(id) }

    // Server memvalidasi website_url sebagai URL, jadi "" ditolak. Untuk mengosongkan URL
    // harus dikirim null secara eksplisit, padahal Json (explicitNulls = false) membuang null.
    // Karena itu body diubah ke JsonObject lalu website_url diganti JsonNull.
    private fun updateBody(request: UpdateServiceRequest): JsonObject {
        val body = json.encodeToJsonElement(request).jsonObject
        return if (request.websiteUrl == "") JsonObject(body + (FIELD_WEBSITE to JsonNull)) else body
    }

    private companion object {
        const val FIELD_WEBSITE = "website_url"
    }
}
