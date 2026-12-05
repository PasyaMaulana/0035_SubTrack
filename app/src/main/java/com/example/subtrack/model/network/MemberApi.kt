package com.example.subtrack.model.network

import com.example.subtrack.model.dto.ApiResponse
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.model.dto.MemberRequest
import com.example.subtrack.model.dto.UpdateMemberRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Anggota grup patungan, nested di bawah satu grup
interface MemberApi {
    // q mencari nama anggota, status menyaring status iuran
    @GET("groups/{groupId}/members")
    suspend fun getMembers(
        @Path("groupId") groupId: Int,
        @Query("q") q: String? = null,
        @Query("status") status: DuesStatus? = null
    ): ApiResponse<List<Member>>

    @GET("groups/{groupId}/members/{memberId}")
    suspend fun getMember(
        @Path("groupId") groupId: Int,
        @Path("memberId") memberId: Int
    ): ApiResponse<Member>

    @POST("groups/{groupId}/members")
    suspend fun createMember(
        @Path("groupId") groupId: Int,
        @Body body: MemberRequest
    ): ApiResponse<Member>

    @PUT("groups/{groupId}/members/{memberId}")
    suspend fun updateMember(
        @Path("groupId") groupId: Int,
        @Path("memberId") memberId: Int,
        @Body body: UpdateMemberRequest
    ): ApiResponse<Member>

    @DELETE("groups/{groupId}/members/{memberId}")
    suspend fun deleteMember(
        @Path("groupId") groupId: Int,
        @Path("memberId") memberId: Int
    ): ApiResponse<Unit>
}
