package com.example.subtrack.viewmodel.catalog

import androidx.lifecycle.SavedStateHandle
import com.example.subtrack.R
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.viewmodel.FakeServiceRepository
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

// Validasi form layanan (admin)
@OptIn(ExperimentalCoroutinesApi::class)
class ServiceFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeServiceRepository()

    private fun save(change: ServiceFormViewModel.() -> Unit = {}) =
        ServiceFormViewModel(SavedStateHandle(), repository).apply {
            onNameChange("Netflix")
            onCategoryChange(Category.STREAMING_VIDEO)
            change()
            save()
        }

    @Test
    fun emptyForm_marksRequiredFields() {
        val viewModel = ServiceFormViewModel(SavedStateHandle(), repository)
        viewModel.save()
        assertEquals(R.string.error_required, viewModel.uiState.errorName)
        assertEquals(R.string.error_category_required, viewModel.uiState.errorCategory)
        assertTrue(repository.addRequests.isEmpty())
    }

    @Test
    fun nameRules() {
        fun error(name: String) = save { onNameChange(name) }.uiState.errorName
        assertEquals(R.string.error_required, error("   "))
        assertEquals(R.string.error_service_name_range, error("a"))
        assertEquals(R.string.error_service_name_range, error("a".repeat(51)))
        assertEquals(R.string.error_name_needs_letter_or_digit, error("---"))
        assertTrue(repository.addRequests.isEmpty())
        listOf("ab", "a".repeat(50), "100").forEach { assertNull(error(it)) }
    }

    @Test
    fun severalInvalidFields_areMarkedTogether() {
        val state = save {
            onNameChange("---")
            onDescriptionChange("a".repeat(256))
            onWebsiteChange("ftp://netflix.com")
        }.uiState
        assertEquals(R.string.error_name_needs_letter_or_digit, state.errorName)
        assertEquals(R.string.error_description_too_long, state.errorDescription)
        assertEquals(R.string.error_invalid_url, state.errorWebsite)
        assertTrue(repository.addRequests.isEmpty())
    }

    @Test
    fun website_isCompletedWithHttps_andBlankIsNotSent() {
        save { onNameChange(" Net   flix "); onWebsiteChange(" netflix.com ") }
        save { onWebsiteChange("   "); onDescriptionChange("a".repeat(255)) }
        assertEquals(listOf("https://netflix.com", null), repository.addRequests.map { it.websiteUrl })
        assertEquals("Net flix", repository.addRequests.first().name)
    }

    @Test
    fun serverErrorsGoToFields_and409IsShown() {
        repository.saveResult = failure("name" to "Nama salah", "website_url" to "URL salah")
        val viewModel = save()
        assertEquals("Nama salah", viewModel.uiState.errorNameServer)
        assertEquals("URL salah", viewModel.uiState.errorWebsiteServer)
        viewModel.onNameChange("Lain")
        assertNull(viewModel.uiState.errorNameServer)

        repository.saveResult = ApiResult.Failure(serverMessage = "Data sudah terdaftar", httpCode = 409)
        assertEquals("Data sudah terdaftar", save().uiState.message?.serverText)
    }

    @Test
    fun doubleTap_sendsOnce_evenAfterSuccess() = runTest {
        repository.delayMs = 100
        val viewModel = save()
        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(1, repository.addRequests.size)
    }
}
