package com.example.subtrack.viewmodel.group

import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.R
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.viewmodel.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Mulai periode baru di detail grup
@OptIn(ExperimentalCoroutinesApi::class)
class GroupDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGroupRepository()

    private fun viewModel() =
        GroupDetailViewModel(SavedStateHandle(mapOf(GroupDetailViewModel.ARG_ID to 1)), repository)

    @Test
    fun startNewPeriod_replacesSummaryAndRequestsMemberReload() = runTest {
        val viewModel = viewModel()

        viewModel.startNewPeriod()
        advanceUntilIdle()

        val group = (viewModel.uiState as GroupDetailUiState.Success).group
        assertEquals(0, group.summary.paidCount)
        assertEquals(R.string.msg_new_period_started, viewModel.message?.textRes)
        assertTrue(viewModel.newPeriodStarted)
        assertFalse(viewModel.isStartingPeriod)
    }

    @Test
    fun startNewPeriod_ignoredWhileRequestIsRunning() = runTest {
        repository.responseDelayMs = 1_000
        val viewModel = viewModel()

        viewModel.startNewPeriod()
        viewModel.startNewPeriod()
        advanceUntilIdle()

        assertEquals(1, repository.newPeriodCalls)
    }

    @Test
    fun startNewPeriod_failureKeepsOldSummary() = runTest {
        repository.newPeriodResult = ApiResult.Failure(messageRes = R.string.error_network)
        val viewModel = viewModel()

        viewModel.startNewPeriod()
        advanceUntilIdle()

        assertEquals(1, (viewModel.uiState as GroupDetailUiState.Success).group.summary.paidCount)
        assertEquals(R.string.error_network, viewModel.message?.textRes)
        assertFalse(viewModel.newPeriodStarted)
    }
}
