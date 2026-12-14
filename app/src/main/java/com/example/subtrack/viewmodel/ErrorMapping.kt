package com.example.subtrack.viewmodel

import com.example.subtrack.model.repository.ApiResult

// Hasil pemetaan errors[] dari backend ke form
data class MappedError(
    // nama field API -> pesan error pertama untuk field itu
    val perField: Map<String, String>,
    // pesan error pertama yang tidak cocok dengan field form mana pun
    val generalMessage: String?
)

// Memisahkan errors[] menjadi error per field form dan pesan umum.
// fieldForm = nama field API yang punya input di form, contoh setOf("email", "password")
fun ApiResult.Failure.mapFieldErrors(fieldForm: Set<String>): MappedError {
    val (matching, others) = errorField.partition { it.field in fieldForm }
    return MappedError(
        perField = matching.groupBy { it.field.orEmpty() }.mapValues { it.value.first().message },
        generalMessage = others.firstOrNull()?.message
    )
}
