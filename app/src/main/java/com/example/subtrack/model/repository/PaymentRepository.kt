package com.example.subtrack.model.repository

import com.example.subtrack.model.dto.Payment
import com.example.subtrack.model.dto.PaymentList
import com.example.subtrack.model.dto.PaymentRequest
import com.example.subtrack.model.dto.UpdatePaymentRequest
import com.example.subtrack.model.network.PaymentApi
import kotlinx.serialization.json.Json

// Kontrak repository catatan pembayaran. Semua operasi berada di bawah satu langganan.
interface PaymentRepository {
    // data: total semua pembayaran (tidak terpengaruh filter) dan daftarnya (terbaru dulu).
    // q mencari metode dan catatan, month berformat YYYY-MM. Tanpa keduanya = semua pembayaran (dipakai ekspor CSV).
    suspend fun paymentList(
        subscriptionId: Int,
        q: String? = null,
        month: String? = null
    ): ApiResult<PaymentList>

    suspend fun paymentDetail(subscriptionId: Int, paymentId: Int): ApiResult<Payment>

    suspend fun addPayment(subscriptionId: Int, request: PaymentRequest): ApiResult<Payment>

    // Field null tidak diubah; untuk mengosongkan teks (termasuk foto bukti) kirim ""
    suspend fun updatePayment(
        subscriptionId: Int,
        paymentId: Int,
        request: UpdatePaymentRequest
    ): ApiResult<Payment>

    suspend fun deletePayment(subscriptionId: Int, paymentId: Int): ApiResult<Unit>
}

class NetworkPaymentRepository(
    private val paymentApi: PaymentApi,
    private val json: Json
) : PaymentRepository {

    override suspend fun paymentList(subscriptionId: Int, q: String?, month: String?): ApiResult<PaymentList> =
        callApi(json) { paymentApi.getPayments(subscriptionId, q = q?.trim()?.ifEmpty { null }, month = month) }

    override suspend fun paymentDetail(subscriptionId: Int, paymentId: Int): ApiResult<Payment> =
        callApi(json) { paymentApi.getPayment(subscriptionId, paymentId) }

    override suspend fun addPayment(subscriptionId: Int, request: PaymentRequest): ApiResult<Payment> =
        callApi(json) { paymentApi.createPayment(subscriptionId, request) }

    override suspend fun updatePayment(
        subscriptionId: Int,
        paymentId: Int,
        request: UpdatePaymentRequest
    ): ApiResult<Payment> =
        callApi(json) { paymentApi.updatePayment(subscriptionId, paymentId, request) }

    override suspend fun deletePayment(subscriptionId: Int, paymentId: Int): ApiResult<Unit> =
        callApiWithoutData(json) { paymentApi.deletePayment(subscriptionId, paymentId) }
}
