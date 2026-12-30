package com.example.subtrack.viewmodel.member

import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.R
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.model.dto.MemberRequest
import com.example.subtrack.model.dto.UpdateMemberRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.MemberRepository
import com.example.subtrack.viewmodel.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Validasi dan alur simpan form anggota grup patungan
class MemberFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMemberRepository()

    private fun addViewModel() = MemberFormViewModel(
        SavedStateHandle(mapOf(MemberFormViewModel.ARG_GROUP_ID to GROUP_ID)),
        repository
    )

    private fun editViewModel() = MemberFormViewModel(
        SavedStateHandle(
            mapOf(
                MemberFormViewModel.ARG_GROUP_ID to GROUP_ID,
                MemberFormViewModel.ARG_MEMBER_ID to EXISTING.id
            )
        ),
        repository
    )

    @Test
    fun save_emptyName_showsRequiredErrorWithoutCallingServer() {
        val viewModel = addViewModel()

        viewModel.save()

        assertEquals(R.string.error_required, viewModel.uiState.errorLocal[MemberField.NAME])
        assertNull(repository.lastAddRequest)
    }

    @Test
    fun save_nameTooShort_showsRangeError() {
        val viewModel = addViewModel()
        viewModel.onNameChange("A")

        viewModel.save()

        assertEquals(R.string.error_member_name_range, viewModel.uiState.errorLocal[MemberField.NAME])
    }

    @Test
    fun save_zeroDues_showsMustBeGreaterThanZero() {
        val viewModel = addViewModel()
        viewModel.onNameChange("Andi")
        viewModel.onDuesChange("0")

        viewModel.save()

        assertEquals(R.string.error_must_be_positive, viewModel.uiState.errorLocal[MemberField.DUES])
        assertNull(repository.lastAddRequest)
    }

    @Test
    fun onDuesChange_rejectsNonDigitInput() {
        val viewModel = addViewModel()
        viewModel.onDuesChange("12a")

        assertEquals("", viewModel.uiState.dues)
    }

    @Test
    fun editingField_clearsItsError() {
        val viewModel = addViewModel()
        viewModel.save()
        assertTrue(MemberField.NAME in viewModel.uiState.errorLocal)

        viewModel.onNameChange("Andi")

        assertTrue(MemberField.NAME !in viewModel.uiState.errorLocal)
    }

    @Test
    fun save_addModeWithEmptyDues_sendsNullSoServerSplitsEvenly() {
        val viewModel = addViewModel()
        viewModel.onNameChange("  Andi  ")

        viewModel.save()

        val request = repository.lastAddRequest!!
        assertEquals("Andi", request.memberName)
        assertNull(request.shareAmount)
        assertEquals(R.string.msg_saved, viewModel.uiState.doneMessage)
    }

    @Test
    fun onStatusChange_toUnpaid_clearsPaymentDate() {
        val viewModel = addViewModel()
        viewModel.onStatusChange(DuesStatus.LUNAS)
        viewModel.onPaymentDateChange("2026-12-01")

        viewModel.onStatusChange(DuesStatus.BELUM_LUNAS)

        assertEquals("", viewModel.uiState.paymentDate)
    }

    @Test
    fun save_groupFull_showsGroupFullMessage() {
        repository.addResult = ApiResult.Failure(serverMessage = "Grup sudah penuh", httpCode = 409)
        val viewModel = addViewModel()
        viewModel.onNameChange("Andi")

        viewModel.save()

        assertEquals(R.string.error_group_full, viewModel.uiState.message?.textRes)
        assertEquals("Grup sudah penuh", viewModel.uiState.message?.serverText)
        assertNull(viewModel.uiState.doneMessage)
    }

    @Test
    fun save_editModeWithoutChanges_closesWithoutCallingServer() {
        val viewModel = editViewModel()

        viewModel.save()

        assertEquals(R.string.msg_no_changes, viewModel.uiState.doneMessage)
        assertNull(repository.lastUpdateRequest)
    }

    @Test
    fun save_editMode_sendsOnlyChangedFields() {
        val viewModel = editViewModel()
        viewModel.onNameChange("Budi Santoso")

        viewModel.save()

        assertEquals(UpdateMemberRequest(memberName = "Budi Santoso"), repository.lastUpdateRequest)
    }

    // Repository palsu: mencatat request terakhir dan mengembalikan hasil yang bisa diatur
    private class FakeMemberRepository : MemberRepository {
        var lastAddRequest: MemberRequest? = null
        var lastUpdateRequest: UpdateMemberRequest? = null
        var addResult: ApiResult<Member> = ApiResult.Success(EXISTING)

        override suspend fun memberList(groupId: Int, q: String?, status: DuesStatus?): ApiResult<List<Member>> =
            ApiResult.Success(listOf(EXISTING))

        override suspend fun memberDetail(groupId: Int, memberId: Int): ApiResult<Member> = ApiResult.Success(EXISTING)

        override suspend fun addMember(groupId: Int, request: MemberRequest): ApiResult<Member> {
            lastAddRequest = request
            return addResult
        }

        override suspend fun updateMember(
            groupId: Int,
            memberId: Int,
            request: UpdateMemberRequest
        ): ApiResult<Member> {
            lastUpdateRequest = request
            return ApiResult.Success(EXISTING)
        }

        override suspend fun deleteMember(groupId: Int, memberId: Int): ApiResult<Unit> = ApiResult.Success(Unit)
    }

    private companion object {
        const val GROUP_ID = 7
        val EXISTING = Member(
            id = 3,
            groupId = GROUP_ID,
            memberName = "Budi",
            contact = "08123",
            shareAmount = 21_725,
            duesStatus = DuesStatus.BELUM_LUNAS
        )
    }
}
