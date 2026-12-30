package com.example.subtrack.viewmodel

import com.example.subtrack.model.dto.ErrorDetail
import com.example.subtrack.model.repository.ApiResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Pemetaan errors[] dari backend ke field form dan pesan umum
class ErrorMappingTest {

    private val formFields = setOf("email", "password")

    @Test
    fun mapFieldErrors_assignsErrorsToMatchingFields() {
        val failure = ApiResult.Failure(
            errorField = listOf(
                ErrorDetail(field = "email", message = "Email sudah dipakai"),
                ErrorDetail(field = "password", message = "Password terlalu pendek")
            )
        )

        val result = failure.mapFieldErrors(formFields)

        assertEquals("Email sudah dipakai", result.perField["email"])
        assertEquals("Password terlalu pendek", result.perField["password"])
        assertNull(result.generalMessage)
    }

    @Test
    fun mapFieldErrors_keepsFirstMessagePerField() {
        val failure = ApiResult.Failure(
            errorField = listOf(
                ErrorDetail(field = "email", message = "Pertama"),
                ErrorDetail(field = "email", message = "Kedua")
            )
        )

        assertEquals("Pertama", failure.mapFieldErrors(formFields).perField["email"])
    }

    @Test
    fun mapFieldErrors_unknownFieldBecomesGeneralMessage() {
        val failure = ApiResult.Failure(
            errorField = listOf(
                ErrorDetail(field = "role", message = "Role tidak valid"),
                ErrorDetail(field = null, message = "Kesalahan lain")
            )
        )

        val result = failure.mapFieldErrors(formFields)

        assertEquals(emptyMap<String, String>(), result.perField)
        assertEquals("Role tidak valid", result.generalMessage)
    }
}
