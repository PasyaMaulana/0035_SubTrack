package com.example.subtrack.viewmodel

import androidx.annotation.StringRes
import com.example.subtrack.R
import com.example.subtrack.model.repository.ApiResult

// Pesan untuk layar (Snackbar atau ErrorView) tanpa ViewModel memegang teks.
// serverText = message dari backend (ditampilkan apa adanya), diutamakan.
// textRes    = pesan lokal dari strings.xml, dipakai jika server tidak memberi pesan.
data class ScreenMessage(
    val serverText: String? = null,
    @param:StringRes val textRes: Int = R.string.error_general
)

// Ubah hasil gagal dari repository menjadi pesan layar
fun ApiResult.Failure.toScreenMessage(): ScreenMessage = ScreenMessage(serverText = serverMessage, textRes = messageRes)
