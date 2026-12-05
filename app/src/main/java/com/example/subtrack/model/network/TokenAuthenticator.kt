package com.example.subtrack.model.network

import com.example.subtrack.model.dto.RefreshRequest
import com.example.subtrack.model.local.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.HttpException
import java.io.IOException

// Dipanggil OkHttp saat server membalas 401 (access token kedaluwarsa).
// refreshApi berasal dari Retrofit terpisah TANPA authenticator, supaya tidak terjadi loop.
class TokenAuthenticator(
    private val sessionManager: SessionManager,
    private val refreshApi: AuthApi
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // 401 dari login/register/refresh berarti kredensial salah, bukan token habis
        if (response.request.isPublicEndpoint()) return null

        // Batas percobaan: jika request ini sudah pernah diulang, berhenti
        if (attemptCount(response) >= MAX_ATTEMPTS) return null

        // synchronized: jika beberapa request 401 bersamaan, refresh hanya dilakukan sekali
        synchronized(this) {
            val session = runBlocking { sessionManager.currentSession() } ?: return null

            // Token sudah diperbarui oleh request lain, cukup ulang dengan token terbaru
            val oldToken = response.request.header("Authorization")?.removePrefix("Bearer ")
            if (oldToken != session.accessToken) {
                return response.request.withToken(session.accessToken)
            }

            return try {
                val result = runBlocking { refreshApi.refresh(RefreshRequest(session.refreshToken)) }
                val token = result.data
                if (result.success && token != null) {
                    runBlocking { sessionManager.saveToken(token.accessToken, token.refreshToken) }
                    response.request.withToken(token.accessToken)
                } else {
                    runBlocking { sessionManager.clearSession() }
                    null
                }
            } catch (e: HttpException) {
                // Refresh token ditolak server (kedaluwarsa/dicabut) -> sesi dihapus, kembali ke login
                runBlocking { sessionManager.clearSession() }
                null
            } catch (e: IOException) {
                // Gangguan jaringan: sesi dipertahankan, error ditampilkan oleh layar
                null
            } catch (e: Exception) {
                // Error tak terduga (mis. gagal parsing): jangan crash, sesi dipertahankan
                null
            }
        }
    }

    // Menghitung berapa kali request ini sudah dicoba (rantai priorResponse)
    private fun attemptCount(response: Response): Int {
        var count = 1
        var previous = response.priorResponse
        while (previous != null) {
            count++
            previous = previous.priorResponse
        }
        return count
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header("Authorization", "Bearer $token").build()

    private companion object {
        const val MAX_ATTEMPTS = 2
    }
}
