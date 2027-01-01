package com.example.subtrack.model.repository

import androidx.annotation.StringRes
import com.example.subtrack.R
import com.example.subtrack.model.dto.ApiResponse
import com.example.subtrack.model.dto.ErrorDetail
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

// Hasil pemanggilan API yang dikembalikan repository ke ViewModel
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : ApiResult<T>

    // serverMessage: message dari backend (boleh ditampilkan apa adanya)
    // messageRes: pesan lokal dari strings.xml, dipakai jika server tidak memberi pesan
    // errorField: isi errors[] dari backend, contoh {field:"email", message:"Email sudah dipakai"}
    // httpCode: status HTTP response gagal (contoh 409); null jika error jaringan/parsing
    data class Failure(
        val serverMessage: String? = null,
        @param:StringRes val messageRes: Int = R.string.error_general,
        val errorField: List<ErrorDetail> = emptyList(),
        val httpCode: Int? = null
    ) : ApiResult<Nothing>
}

// Memanggil endpoint yang mengembalikan data (data wajib ada jika sukses)
suspend fun <T> callApi(json: Json, call: suspend () -> ApiResponse<T>): ApiResult<T> =
    catchError(json) {
        val response = call()
        val data = response.data
        if (response.success && data != null) ApiResult.Success(data, response.message)
        else response.toFailure()
    }

// Memanggil endpoint yang tidak mengembalikan data (delete, logout)
suspend fun callApiWithoutData(json: Json, call: suspend () -> ApiResponse<Unit>): ApiResult<Unit> =
    catchError(json) {
        val response = call()
        if (response.success) ApiResult.Success(Unit, response.message) else response.toFailure()
    }

// Mengubah semua jenis error menjadi ApiResult.Failure supaya aplikasi tidak crash
private suspend fun <T> catchError(json: Json, block: suspend () -> ApiResult<T>): ApiResult<T> =
    try {
        block()
    } catch (e: CancellationException) {
        throw e // pembatalan coroutine harus diteruskan
    } catch (e: HttpException) {
        readErrorBody(json, e)
    } catch (e: SocketTimeoutException) {
        ApiResult.Failure(messageRes = R.string.error_timeout)
    } catch (e: IOException) {
        ApiResult.Failure(messageRes = R.string.error_network)
    } catch (e: SerializationException) {
        ApiResult.Failure(messageRes = R.string.error_general)
    }

// Membaca body response gagal: { success:false, message, errors:[{field,message}] }
private fun readErrorBody(json: Json, e: HttpException): ApiResult.Failure {
    val fallbackMessage = when (e.code()) {
        401 -> R.string.error_session_expired
        403 -> R.string.error_not_allowed
        404 -> R.string.error_not_found
        409 -> R.string.error_conflict
        else -> R.string.error_general
    }
    val body = try {
        e.response()?.errorBody()?.string()
    } catch (_: IOException) {
        null
    }
    val response = body?.let {
        try {
            json.decodeFromString<ApiResponse<JsonElement>>(it)
        } catch (_: IllegalArgumentException) {
            null // body bukan JSON (mis. halaman error HTML)
        }
    }
    val failed = response?.toFailure(fallbackMessage) ?: ApiResult.Failure(messageRes = fallbackMessage)
    return failed.copy(httpCode = e.code())
}

// Ambil message dan errors dari ApiResponse. Jika message kosong, pakai error field pertama.
private fun ApiResponse<*>.toFailure(@StringRes fallbackMessage: Int = R.string.error_general): ApiResult.Failure {
    val errorField = errors.orEmpty().filter { it.message.isNotBlank() }
    val resolvedMessage = message.ifBlank { errors?.firstOrNull()?.message.orEmpty() }
    return ApiResult.Failure(
        serverMessage = resolvedMessage.ifBlank { null },
        messageRes = fallbackMessage,
        errorField = errorField
    )
}
