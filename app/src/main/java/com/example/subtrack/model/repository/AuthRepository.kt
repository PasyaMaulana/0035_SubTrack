package com.example.subtrack.model.repository

import com.example.subtrack.model.dto.AuthData
import com.example.subtrack.model.dto.LoginRequest
import com.example.subtrack.model.dto.RegisterRequest
import com.example.subtrack.model.dto.User
import com.example.subtrack.model.local.Session
import com.example.subtrack.model.local.SessionManager
import com.example.subtrack.model.network.AuthApi
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

// Kontrak repository autentikasi yang dipakai ViewModel
interface AuthRepository {
    // Sesi aktif; null berarti belum login / sesi dihapus
    val session: Flow<Session?>

    suspend fun login(email: String, password: String): ApiResult<User>

    suspend fun register(name: String, email: String, password: String): ApiResult<User>

    suspend fun logout(): ApiResult<Unit>

    // Data akun yang sedang login dari GET /auth/me (nama, email, role, created_at)
    suspend fun profile(): ApiResult<User>
}

class NetworkAuthRepository(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager,
    private val json: Json
) : AuthRepository {

    override val session: Flow<Session?> = sessionManager.session

    override suspend fun login(email: String, password: String): ApiResult<User> =
        saveIfSuccess(callApi(json) { authApi.login(LoginRequest(email, password)) })

    override suspend fun register(name: String, email: String, password: String): ApiResult<User> =
        saveIfSuccess(callApi(json) { authApi.register(RegisterRequest(name, email, password)) })

    // Sesi lokal selalu dihapus, walaupun request logout ke server gagal (mis. offline)
    override suspend fun logout(): ApiResult<Unit> {
        callApiWithoutData(json) { authApi.logout() }
        sessionManager.clearSession()
        return ApiResult.Success(Unit)
    }

    override suspend fun profile(): ApiResult<User> =
        callApi(json) { authApi.me() }

    // Login/register berhasil -> simpan token dan profil ke DataStore
    private suspend fun saveIfSuccess(result: ApiResult<AuthData>): ApiResult<User> = when (result) {
        is ApiResult.Success -> {
            sessionManager.saveSession(result.data)
            ApiResult.Success(result.data.user, result.message)
        }
        is ApiResult.Failure -> result
    }
}
