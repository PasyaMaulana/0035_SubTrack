package com.example.subtrack.model.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.subtrack.model.dto.AuthData
import com.example.subtrack.model.dto.Role
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Satu file DataStore untuk seluruh aplikasi
private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "sesi")

// Data sesi user yang sedang login
data class Session(
    val accessToken: String,
    val refreshToken: String,
    val role: Role,
    val name: String,
    val email: String
)

// Menyimpan token dan profil singkat user di DataStore Preferences
class SessionManager(context: Context) {

    private val dataStore = context.applicationContext.sessionDataStore

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val ROLE = stringPreferencesKey("role")
        val NAME = stringPreferencesKey("nama")
        val EMAIL = stringPreferencesKey("email")
    }

    // Sesi aktif, null jika belum login atau sesi sudah dihapus
    val session: Flow<Session?> = dataStore.data.map { pref ->
        val access = pref[Keys.ACCESS_TOKEN]
        val refresh = pref[Keys.REFRESH_TOKEN]
        if (access.isNullOrEmpty() || refresh.isNullOrEmpty()) {
            null
        } else {
            Session(
                accessToken = access,
                refreshToken = refresh,
                role = Role.entries.firstOrNull { it.name == pref[Keys.ROLE] } ?: Role.USER,
                name = pref[Keys.NAME].orEmpty(),
                email = pref[Keys.EMAIL].orEmpty()
            )
        }
    }

    // Ambil sesi saat ini sekali (dipakai interceptor dan authenticator)
    suspend fun currentSession(): Session? = session.first()

    // Simpan sesi lengkap setelah login atau register
    suspend fun saveSession(data: AuthData) {
        dataStore.edit { pref ->
            pref[Keys.ACCESS_TOKEN] = data.accessToken
            pref[Keys.REFRESH_TOKEN] = data.refreshToken
            pref[Keys.ROLE] = data.user.role.name
            pref[Keys.NAME] = data.user.name
            pref[Keys.EMAIL] = data.user.email
        }
    }

    // Simpan pasangan token baru hasil refresh (refresh token dirotasi)
    suspend fun saveToken(accessToken: String, refreshToken: String) {
        dataStore.edit { pref ->
            pref[Keys.ACCESS_TOKEN] = accessToken
            pref[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    // Hapus semua data sesi (logout atau refresh gagal)
    suspend fun clearSession() {
        dataStore.edit { it.clear() }
    }
}
