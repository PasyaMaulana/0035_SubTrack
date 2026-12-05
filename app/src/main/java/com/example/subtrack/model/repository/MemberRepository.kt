package com.example.subtrack.model.repository

import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.model.dto.MemberRequest
import com.example.subtrack.model.dto.UpdateMemberRequest
import com.example.subtrack.model.network.MemberApi
import kotlinx.serialization.json.Json

// Kontrak repository anggota grup patungan. Semua operasi berada di bawah satu grup.
interface MemberRepository {
    // Diurutkan server berdasarkan nama anggota.
    // q mencari nama anggota (kosong = semua), status null = semua status.
    suspend fun memberList(groupId: Int, q: String? = null, status: DuesStatus? = null): ApiResult<List<Member>>

    suspend fun memberDetail(groupId: Int, memberId: Int): ApiResult<Member>

    // share_amount null = server membagi rata total biaya. Grup penuh -> 409.
    suspend fun addMember(groupId: Int, request: MemberRequest): ApiResult<Member>

    // Field null tidak diubah; untuk mengosongkan teks kirim "".
    // Dipakai juga untuk menandai LUNAS / BELUM_LUNAS (server menyelaraskan paid_at).
    suspend fun updateMember(groupId: Int, memberId: Int, request: UpdateMemberRequest): ApiResult<Member>

    suspend fun deleteMember(groupId: Int, memberId: Int): ApiResult<Unit>
}

class NetworkMemberRepository(
    private val memberApi: MemberApi,
    private val json: Json
) : MemberRepository {

    override suspend fun memberList(groupId: Int, q: String?, status: DuesStatus?): ApiResult<List<Member>> =
        callApi(json) { memberApi.getMembers(groupId, q = q?.trim()?.ifEmpty { null }, status = status) }

    override suspend fun memberDetail(groupId: Int, memberId: Int): ApiResult<Member> =
        callApi(json) { memberApi.getMember(groupId, memberId) }

    override suspend fun addMember(groupId: Int, request: MemberRequest): ApiResult<Member> =
        callApi(json) { memberApi.createMember(groupId, request) }

    override suspend fun updateMember(groupId: Int, memberId: Int, request: UpdateMemberRequest): ApiResult<Member> =
        callApi(json) { memberApi.updateMember(groupId, memberId, request) }

    override suspend fun deleteMember(groupId: Int, memberId: Int): ApiResult<Unit> =
        callApiWithoutData(json) { memberApi.deleteMember(groupId, memberId) }
}
