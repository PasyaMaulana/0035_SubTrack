package com.example.subtrack.viewmodel.group

import com.example.subtrack.viewmodel.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Pencarian grup: debounce, pembatalan request lama, dan pembeda "belum ada data" dengan "hasil kosong"
@OptIn(ExperimentalCoroutinesApi::class)
class GroupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGroupRepository()

    @Test
    fun typing_sendsOneRequestAfterDebounce() = runTest {
        val viewModel = GroupViewModel(repository)
        advanceUntilIdle()
        repository.queries.clear()

        viewModel.onKeywordChange("n")
        advanceTimeBy(300)
        viewModel.onKeywordChange("net")
        advanceTimeBy(399)
        assertTrue(repository.queries.isEmpty())

        advanceUntilIdle()
        assertEquals(listOf<String?>("net"), repository.queries)
    }

    @Test
    fun newKeyword_cancelsRunningRequestAndKeepsOldList() = runTest {
        val viewModel = GroupViewModel(repository)
        advanceUntilIdle()
        repository.responseDelayMs = 1_000

        viewModel.onKeywordChange("lama")
        advanceTimeBy(500)
        assertEquals("lama", repository.queries.last())
        viewModel.onKeywordChange("baru")
        assertTrue(viewModel.uiState is GroupUiState.Success)

        advanceUntilIdle()
        assertEquals(listOf("baru"), repository.completed.takeLast(1))
        assertFalse("lama" in repository.completed)
        assertFalse(viewModel.isLoadingList)
    }

    @Test
    fun emptyList_isFilteredOnlyWhenSearching() = runTest {
        repository.groups = emptyList()
        val viewModel = GroupViewModel(repository)
        advanceUntilIdle()
        assertFalse((viewModel.uiState as GroupUiState.Success).isFiltered)

        viewModel.onKeywordChange("xyz")
        advanceUntilIdle()
        assertTrue((viewModel.uiState as GroupUiState.Success).isFiltered)
    }
}
