package com.example.subtrack.viewmodel.member

import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.R
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Member
import com.example.subtrack.model.dto.MemberRequest
import com.example.subtrack.model.dto.UpdateMemberRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.MemberRepository
import com.example.subtrack.util.todayDate
import com.example.subtrack.viewmodel.MainDispatcherRule
import com.example.subtrack.viewmodel.failure
import com.example.subtrack.viewmodel.group.FakeGroupRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Validasi dan alur simpan form anggota grup patungan
@OptIn(ExperimentalCoroutinesApi::class)
class MemberFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMemberRepository()
    private val groups = FakeGroupRepository()

    private fun addViewModel() = MemberFormViewModel(
        SavedStateHandle(mapOf(MemberFormViewModel.ARG_GROUP_ID to GROUP_ID)),
        repository,
        groups
    )

    private fun editViewModel() = MemberFormViewModel(
        SavedStateHandle(
            mapOf(
                MemberFormViewModel.ARG_GROUP_ID to GROUP_ID,
                MemberFormViewModel.ARG_MEMBER_ID to EXISTING.id
            )
        ),
        repository,
        groups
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

    private fun errorOf(field: MemberField, change: MemberFormViewModel.() -> Unit): Int? {
        val viewModel = addViewModel()
        viewModel.onNameChange("Andi")
        viewModel.change()
        viewModel.save()
        return viewModel.uiState.errorLocal[field]
    }

    @Test
    fun name_followsPersonNameRules() {
        fun error(name: String) = errorOf(MemberField.NAME) { onNameChange(name) }
        assertEquals(R.string.error_required, error("   "))
        assertEquals(R.string.error_name_needs_letter, error("12345"))
        assertEquals(R.string.error_name_invalid_characters, error("Andi 2"))
        assertEquals(R.string.error_name_invalid_characters, error("@ndi"))
        assertNull(error("Al"))
        assertNull(error("a".repeat(50)))
        assertEquals(R.string.error_member_name_range, error("a".repeat(51)))
    }

    @Test
    fun contact_mustBeEmailOrPhone() {
        fun error(contact: String) = errorOf(MemberField.CONTACT) { onContactChange(contact) }
        assertNull(error(""))
        assertNull(error("   "))
        assertNull(error("0812-3456-7890"))
        assertNull(error("budi@mail.com"))
        assertEquals(R.string.error_invalid_contact, error("08123"))
        assertEquals(R.string.error_contact_too_long, error("a".repeat(92) + "@mail.com"))
    }

    @Test
    fun dues_mustNotExceedGroupTotal() {
        val total = FakeGroupRepository.GROUP.totalCost
        assertNull(errorOf(MemberField.DUES) { onDuesChange("$total") })
        assertEquals(R.string.error_dues_over_total, errorOf(MemberField.DUES) { onDuesChange("${total + 1}") })
    }

    @Test
    fun dues_emptyInEditMode_isRequired() {
        val viewModel = editViewModel()
        viewModel.onDuesChange("")
        viewModel.save()
        assertEquals(R.string.error_required, viewModel.uiState.errorLocal[MemberField.DUES])
        assertNull(repository.lastUpdateRequest)
    }

    @Test
    fun paymentDate_isCheckedOnlyWhenPaid() {
        fun error(date: String) = errorOf(MemberField.DATE) {
            onStatusChange(DuesStatus.LUNAS)
            onPaymentDateChange(date)
        }
        assertNull(error(""))
        assertNull(error(todayDate().toString()))
        assertEquals(R.string.error_paid_date_in_future, error(todayDate().plusDays(1).toString()))
        assertNull(error("2000-01-01"))
        assertEquals(R.string.error_date_too_early, error("1999-12-31"))
    }

    @Test
    fun notes_maximum255() {
        assertNull(errorOf(MemberField.NOTES) { onNotesChange("a".repeat(255)) })
        assertEquals(R.string.error_notes_too_long, errorOf(MemberField.NOTES) { onNotesChange("a".repeat(256)) })
    }

    @Test
    fun save_marksAllInvalidFieldsAtOnce() {
        val viewModel = addViewModel()
        viewModel.onContactChange("abc")
        viewModel.onDuesChange("0")
        viewModel.save()
        assertEquals(setOf(MemberField.NAME, MemberField.CONTACT, MemberField.DUES), viewModel.uiState.errorLocal.keys)
        assertNull(repository.lastAddRequest)
    }

    @Test
    fun serverErrors_goToTheirFields() {
        repository.addResult = failure("contact" to "Kontak salah", "share_amount" to "Iuran salah", "paid_at" to "Tanggal salah")
        val viewModel = addViewModel()
        viewModel.onNameChange("Andi")
        viewModel.save()
        assertEquals(
            mapOf(MemberField.CONTACT to "Kontak salah", MemberField.DUES to "Iuran salah", MemberField.DATE to "Tanggal salah"),
            viewModel.uiState.errorServer
        )
        assertNull(viewModel.uiState.message)
    }

    // Kontak lama "08123" tidak valid, tetapi tidak dikirim jika tidak diubah
    @Test
    fun editMode_checksContactOnlyWhenChanged() {
        val viewModel = editViewModel()
        viewModel.onNotesChange("catatan")
        viewModel.onContactChange("08124")
        viewModel.save()
        assertEquals(setOf(MemberField.CONTACT), viewModel.uiState.errorLocal.keys)

        viewModel.onContactChange("08123")
        viewModel.save()
        assertEquals(UpdateMemberRequest(note = "catatan"), repository.lastUpdateRequest)
    }

    @Test
    fun doubleTap_sendsOnce_evenAfterSuccess() = runTest {
        repository.delayMs = 100
        val viewModel = addViewModel()
        viewModel.onNameChange("Andi")
        viewModel.save()
        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(1, repository.addCalls)
    }

    // Repository palsu: mencatat request terakhir dan mengembalikan hasil yang bisa diatur
    private class FakeMemberRepository : MemberRepository {
        var lastAddRequest: MemberRequest? = null
        var addCalls = 0
        var delayMs = 0L
        var lastUpdateRequest: UpdateMemberRequest? = null
        var addResult: ApiResult<Member> = ApiResult.Success(EXISTING)

        override suspend fun memberList(groupId: Int, q: String?, status: DuesStatus?): ApiResult<List<Member>> =
            ApiResult.Success(listOf(EXISTING))

        override suspend fun memberDetail(groupId: Int, memberId: Int): ApiResult<Member> = ApiResult.Success(EXISTING)

        override suspend fun addMember(groupId: Int, request: MemberRequest): ApiResult<Member> {
            lastAddRequest = request
            addCalls++
            delay(delayMs)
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
