package com.example.subtrack.model.repository

import com.example.subtrack.model.dto.Group
import com.example.subtrack.model.dto.GroupRequest
import com.example.subtrack.model.dto.UpdateGroupRequest
import com.example.subtrack.model.network.GroupApi
import kotlinx.serialization.json.Json

// Kontrak repository grup patungan milik user yang login
interface GroupRepository {
    // Setiap grup menyertakan service, subscription, dan summary iuran.
    // q mencari nama grup atau nama layanan; null atau kosong = semua grup.
    suspend fun groupList(q: String? = null): ApiResult<List<Group>>

    suspend fun groupDetail(id: Int): ApiResult<Group>

    suspend fun addGroup(request: GroupRequest): ApiResult<Group>

    // Field null tidak diubah; untuk mengosongkan teks kirim ""
    suspend fun updateGroup(id: Int, request: UpdateGroupRequest): ApiResult<Group>

    // Mulai periode iuran baru: semua anggota jadi BELUM_LUNAS dan tanggal bayarnya dikosongkan
    suspend fun startNewPeriod(id: Int): ApiResult<Group>

    // Semua anggota grup ikut terhapus di server (CASCADE)
    suspend fun deleteGroup(id: Int): ApiResult<Unit>
}

class NetworkGroupRepository(
    private val groupApi: GroupApi,
    private val json: Json
) : GroupRepository {

    override suspend fun groupList(q: String?): ApiResult<List<Group>> =
        callApi(json) { groupApi.getGroups(q = q?.trim()?.ifEmpty { null }) }

    override suspend fun groupDetail(id: Int): ApiResult<Group> =
        callApi(json) { groupApi.getGroup(id) }

    override suspend fun addGroup(request: GroupRequest): ApiResult<Group> =
        callApi(json) { groupApi.createGroup(request) }

    override suspend fun updateGroup(id: Int, request: UpdateGroupRequest): ApiResult<Group> =
        callApi(json) { groupApi.updateGroup(id, request) }

    override suspend fun startNewPeriod(id: Int): ApiResult<Group> =
        callApi(json) { groupApi.startNewPeriod(id) }

    override suspend fun deleteGroup(id: Int): ApiResult<Unit> =
        callApiWithoutData(json) { groupApi.deleteGroup(id) }
}
