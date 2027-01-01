package com.example.subtrack.viewmodel.auth

import com.example.subtrack.R
import com.example.subtrack.model.dto.User
import com.example.subtrack.model.local.Session
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.AuthRepository
import com.example.subtrack.viewmodel.MainDispatcherRule
import com.example.subtrack.viewmodel.failure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Validasi form Login dan Register
@OptIn(ExperimentalCoroutinesApi::class)
class AuthFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()

    private fun register(
        name: String = "Andi B",
        email: String = "andi@mail.com",
        password: String = "rahasia1",
        confirm: String = password
    ) = RegisterViewModel(repository).apply {
        onNameChange(name)
        onEmailChange(email)
        onPasswordChange(password)
        onConfirmationChange(confirm)
        register()
    }

    private fun login(email: String, password: String) = LoginViewModel(repository).apply {
        onEmailChange(email)
        onPasswordChange(password)
        login()
    }

    @Test
    fun register_emptyOrBlank_marksAllFieldsWithoutCallingServer() {
        listOf("", "   ").forEach { text ->
            val state = register(text, text, text).uiState
            assertEquals(R.string.error_required, state.errorName)
            assertEquals(R.string.error_required, state.errorEmail)
            assertEquals(R.string.error_required, state.errorPassword)
        }
        assertEquals(R.string.error_required, register(confirm = "").uiState.errorConfirmation)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun register_nameRules() {
        assertEquals(R.string.error_name_too_short, register(name = "ab").uiState.errorName)
        assertEquals(R.string.error_name_too_long, register(name = "a".repeat(51)).uiState.errorName)
        assertEquals(R.string.error_name_needs_letter, register(name = "12345").uiState.errorName)
        assertEquals(R.string.error_name_invalid_characters, register(name = "Andi 2").uiState.errorName)
        assertEquals(R.string.error_name_invalid_characters, register(name = "@ndi").uiState.errorName)
        assertTrue(repository.calls.isEmpty())
        listOf("abc", "a".repeat(50), "Nur'aini").forEach { assertTrue(it, register(name = it).uiState.succeeded) }
    }

    @Test
    fun register_passwordRules() {
        fun error(password: String) = register(password = password).uiState.errorPassword
        assertEquals(R.string.error_password_too_short, error("rahasi1"))
        assertNull(error("rahasia1"))
        assertEquals(R.string.error_password_letters_digits, error("rahasiaa"))
        assertEquals(R.string.error_password_letters_digits, error("12345678"))
        // Huruf selain A-Z tidak dihitung, sama dengan backend
        assertEquals(R.string.error_password_letters_digits, error("éééééééé1"))
        assertNull(error("a".repeat(71) + "1"))
        assertEquals(R.string.error_password_too_long, error("a".repeat(72) + "1"))
        // é = 2 byte: 2 + 35 * 2 = 72 byte, tambah satu huruf = 73 byte
        assertNull(error("a1" + "é".repeat(35)))
        assertEquals(R.string.error_password_too_long, error("ab1" + "é".repeat(35)))
    }

    @Test
    fun register_confirmationMustMatch_andErrorClearsOnEdit() {
        val viewModel = register(confirm = "lain1234")
        assertEquals(R.string.error_password_mismatch, viewModel.uiState.errorConfirmation)
        viewModel.onPasswordChange("lain1234")
        assertNull(viewModel.uiState.errorConfirmation)
    }

    @Test
    fun register_sendsCleanValues() {
        register(name = "  Andi   B ", email = " andi@mail.com ")
        assertEquals(listOf("Andi B|andi@mail.com"), repository.calls)
    }

    @Test
    fun register_serverErrorsGoToFields_and409IsShown() {
        repository.result = failure("name" to "Nama salah", "email" to "Email salah", "password" to "Password salah")
        val state = register().uiState
        assertEquals(listOf("Nama salah", "Email salah", "Password salah"), listOf(state.errorNameServer, state.errorEmailServer, state.errorPasswordServer))
        assertNull(state.serverErrorMessage)

        repository.result = ApiResult.Failure(serverMessage = "Email sudah terdaftar", httpCode = 409)
        assertEquals("Email sudah terdaftar", register().uiState.serverErrorMessage)
    }

    @Test
    fun login_rules() {
        val state = login("  ", "").uiState
        assertEquals(R.string.error_required, state.errorEmail)
        assertEquals(R.string.error_required, state.errorPassword)
        assertEquals(R.string.error_invalid_email, login("andi", "x").uiState.errorEmail)
        assertEquals(R.string.error_required, login("andi@mail.com", "   ").uiState.errorPassword)
        assertTrue(repository.calls.isEmpty())
        // Aturan huruf dan angka hanya untuk Register
        assertTrue(login("andi@mail.com", "x").uiState.succeeded)
    }

    @Test
    fun login_serverErrorGoesToField() {
        repository.result = failure("email" to "Email salah")
        val viewModel = login("andi@mail.com", "x")
        assertEquals("Email salah", viewModel.uiState.errorEmailServer)
        viewModel.onEmailChange("a")
        assertNull(viewModel.uiState.errorEmailServer)
    }

    @Test
    fun doubleTap_sendsOnce_evenAfterSuccess() = runTest {
        repository.delayMs = 100
        val login = login("andi@mail.com", "x").apply { login() }
        val register = register().apply { register() }
        advanceUntilIdle()
        login.login()
        register.register()
        advanceUntilIdle()
        assertEquals(2, repository.calls.size)
    }

    private class FakeAuthRepository : AuthRepository {
        var result: ApiResult<User> = ApiResult.Success(User(id = 1, name = "Andi", email = "andi@mail.com"))
        var delayMs = 0L
        val calls = mutableListOf<String>()

        override val session: Flow<Session?> = flowOf(null)

        override suspend fun login(email: String, password: String): ApiResult<User> = answer(email)

        override suspend fun register(name: String, email: String, password: String): ApiResult<User> =
            answer("$name|$email")

        override suspend fun logout(): ApiResult<Unit> = ApiResult.Success(Unit)

        override suspend fun profile(): ApiResult<User> = result

        private suspend fun answer(call: String): ApiResult<User> {
            calls += call
            delay(delayMs)
            return result
        }
    }
}
