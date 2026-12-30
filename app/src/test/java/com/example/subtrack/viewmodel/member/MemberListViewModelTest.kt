package com.example.subtrack.viewmodel.member

import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.model.dto.MemberRequest
import com.example.subtrack.model.dto.UpdateMemberRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.MemberRepository
import com.example.subtrack.viewmodel.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Pencarian dan filter status di daftar anggota
@OptIn(ExperimentalCoroutinesApi::class)
class MemberListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMemberListRepository()

    private fun viewModel() =
        MemberListViewModel(SavedStateHandle(mapOf(MemberListViewModel.ARG_GROUP_ID to 1)), repository)

    private fun MemberListViewModel.success() = uiState as MemberListUiState.Success

    @Test
    fun reload_keepsActiveKeywordAndStatus() = runTest {
        val viewModel = viewModel()
        viewModel.onKeywordChange(" bu ")
        viewModel.onStatusFilterChange(DuesStatus.BELUM_LUNAS)
        advanceUntilIdle()

        viewModel.reload()
        advanceUntilIdle()

        assertEquals("bu" to DuesStatus.BELUM_LUNAS, repository.requests.last())
        assertTrue(viewModel.success().isFiltered)
    }

    @Test
    fun clearingFilter_showsUnfilteredList() = runTest {
        val viewModel = viewModel()
        viewModel.onStatusFilterChange(DuesStatus.LUNAS)
        advanceUntilIdle()
        assertTrue(viewModel.success().member.isEmpty())

        viewModel.onStatusFilterChange(null)
        advanceUntilIdle()

        assertFalse(viewModel.success().isFiltered)
        assertEquals(1, viewModel.success().member.size)
    }

    @Test
    fun changeStatus_removesMemberThatNoLongerMatchesFilter() = runTest {
        val viewModel = viewModel()
        viewModel.onStatusFilterChange(DuesStatus.BELUM_LUNAS)
        advanceUntilIdle()

        viewModel.changeStatus(viewModel.success().member.single())
        advanceUntilIdle()

        assertTrue(viewModel.success().member.isEmpty())
        assertTrue(viewModel.hasChanges)
    }

    // Repository palsu berisi satu anggota, menyaring status seperti server
    private class FakeMemberListRepository : MemberRepository {
        private var member = Member(id = 1, groupId = 1, memberName = "Budi")
        val requests = mutableListOf<Pair<String?, DuesStatus?>>()

        override suspend fun memberList(groupId: Int, q: String?, status: DuesStatus?): ApiResult<List<Member>> {
            requests += q to status
            return ApiResult.Success(listOf(member).filter { status == null || it.duesStatus == status })
        }

        override suspend fun memberDetail(groupId: Int, memberId: Int): ApiResult<Member> = ApiResult.Success(member)

        override suspend fun addMember(groupId: Int, request: MemberRequest): ApiResult<Member> =
            ApiResult.Success(member)

        override suspend fun updateMember(
            groupId: Int,
            memberId: Int,
            request: UpdateMemberRequest
        ): ApiResult<Member> {
            member = member.copy(duesStatus = request.duesStatus ?: member.duesStatus)
            return ApiResult.Success(member)
        }

        override suspend fun deleteMember(groupId: Int, memberId: Int): ApiResult<Unit> = ApiResult.Success(Unit)
    }
}
