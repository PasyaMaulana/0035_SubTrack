package com.example.subtrack.viewmodel.group

import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.R
import com.example.subtrack.model.dto.GroupSummary
import com.example.subtrack.model.dto.UpdateGroupRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.viewmodel.FakeServiceRepository
import com.example.subtrack.viewmodel.FakeSubscriptionRepository
import com.example.subtrack.viewmodel.MainDispatcherRule
import com.example.subtrack.viewmodel.failure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Validasi form grup patungan
@OptIn(ExperimentalCoroutinesApi::class)
class GroupFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGroupRepository()

    private fun viewModel(id: Int? = null) = GroupFormViewModel(
        SavedStateHandle(if (id == null) emptyMap() else mapOf(GroupFormViewModel.ARG_ID to id)),
        repository,
        FakeServiceRepository(),
        FakeSubscriptionRepository()
    )

    private fun save(change: GroupFormViewModel.() -> Unit = {}) = viewModel().apply {
        onServiceChange(uiState.serviceList.first())
        onNameChange("Netflix Keluarga")
        onTotalCostChange("186000")
        onDueDayChange("5")
        onMaxMembersChange("4")
        change()
        save()
    }

    private fun errorOf(field: GroupField, change: GroupFormViewModel.() -> Unit) = save(change).uiState.errorLocal[field]

    @Test
    fun emptyForm_marksAllRequiredFields() {
        val viewModel = viewModel()
        viewModel.onNameChange("   ")
        viewModel.save()
        assertEquals(
            mapOf(
                GroupField.SERVICE to R.string.error_service_required,
                GroupField.NAME to R.string.error_required,
                GroupField.TOTAL to R.string.error_required,
                GroupField.DUE_DAY to R.string.error_required,
                GroupField.MAX_MEMBERS to R.string.error_required
            ),
            viewModel.uiState.errorLocal
        )
        assertTrue(repository.addRequests.isEmpty())
    }

    @Test
    fun name() {
        fun error(name: String) = errorOf(GroupField.NAME) { onNameChange(name) }
        listOf("abc", "100", "a".repeat(50)).forEach { assertNull(error(it)) }
        listOf("ab", "a".repeat(51)).forEach { assertEquals(R.string.error_group_name_range, error(it)) }
        assertEquals(R.string.error_name_needs_letter_or_digit, error("---"))
    }

    @Test
    fun numberLimits() {
        fun due(day: String) = errorOf(GroupField.DUE_DAY) { onDueDayChange(day) }
        fun quota(count: String) = errorOf(GroupField.MAX_MEMBERS) { onMaxMembersChange(count) }
        listOf("1", "28").forEach { assertNull(due(it)) }
        listOf("0", "29").forEach { assertEquals(R.string.error_due_day_range, due(it)) }
        listOf("2", "20").forEach { assertNull(quota(it)) }
        listOf("1", "21").forEach { assertEquals(R.string.error_max_members_range, quota(it)) }
        assertEquals(R.string.error_must_be_positive, errorOf(GroupField.TOTAL) { onTotalCostChange("0") })
        assertNull(errorOf(GroupField.TOTAL) { onTotalCostChange("999999999999") })
        assertNull(errorOf(GroupField.DESCRIPTION) { onDescriptionChange("a".repeat(255)) })
        assertEquals(R.string.error_description_too_long, errorOf(GroupField.DESCRIPTION) { onDescriptionChange("a".repeat(256)) })
    }

    @Test
    fun service_mustMatchLinkedSubscription() {
        val viewModel = save {
            onSubscriptionChange(uiState.subscriptionList.first())
            onServiceChange(uiState.serviceList.last())
        }
        assertEquals(R.string.error_service_mismatch, viewModel.uiState.errorLocal[GroupField.SERVICE])
        assertTrue(repository.addRequests.isEmpty())

        viewModel.onWithoutSubscription()
        assertTrue(viewModel.uiState.errorLocal.isEmpty())
        assertNull(errorOf(GroupField.SERVICE) { onSubscriptionChange(uiState.subscriptionList.first()) })
    }

    @Test
    fun editMode_quotaMustNotBeBelowMemberCount() {
        repository.detail = FakeGroupRepository.GROUP.copy(maxMembers = 5, summary = GroupSummary(memberCount = 3))
        val viewModel = viewModel(id = 1)
        viewModel.onMaxMembersChange("2")
        viewModel.save()
        assertEquals(R.string.error_max_members_below_count, viewModel.uiState.errorLocal[GroupField.MAX_MEMBERS])
        assertTrue(repository.updateRequests.isEmpty())

        viewModel.onMaxMembersChange("3")
        viewModel.save()
        assertEquals(listOf(UpdateGroupRequest(maxMembers = 3)), repository.updateRequests)
    }

    @Test
    fun serverErrorsGoToFields_and409IsShown() {
        repository.saveResult = failure("max_members" to "Kuota salah", "service_id" to "Layanan salah")
        assertEquals(
            mapOf(GroupField.SERVICE to "Layanan salah", GroupField.MAX_MEMBERS to "Kuota salah"),
            save().uiState.errorServer
        )
        repository.saveResult = ApiResult.Failure(serverMessage = "Data sudah terdaftar", httpCode = 409)
        assertEquals("Data sudah terdaftar", save().uiState.message?.serverText)
    }

    @Test
    fun doubleTap_sendsOnce_evenAfterSuccess() = runTest {
        repository.responseDelayMs = 100
        val viewModel = save()
        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(1, repository.addRequests.size)
    }
}
