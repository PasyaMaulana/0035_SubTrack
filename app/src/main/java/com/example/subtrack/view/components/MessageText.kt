package com.example.subtrack.view.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.subtrack.viewmodel.ScreenMessage

// Ubah ScreenMessage dari ViewModel menjadi teks: pesan server didahulukan, lalu strings.xml
@Composable
fun ScreenMessage.text(): String = serverText ?: stringResource(textRes)
