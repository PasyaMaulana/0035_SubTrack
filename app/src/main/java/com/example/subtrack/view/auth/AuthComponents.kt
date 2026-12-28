package com.example.subtrack.view.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.example.subtrack.R
import com.example.subtrack.view.components.SubTrackLogoTile

// Kerangka bersama layar login dan register: header gelap, panel form, Snackbar error
@Composable
fun AuthScaffold(
    @StringRes titleRes: Int,
    @StringRes subtitleRes: Int,
    errorMessage: String?,
    onErrorMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Tampilkan pesan error umum sekali, lalu hapus dari state ViewModel
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            snackbarHostState.showSnackbar(errorMessage)
            onErrorMessageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding()) },
        containerColor = colorResource(R.color.ic_launcher_background),
        // Header digambar sampai ke belakang status bar, jadi inset diatur sendiri di bawah
        contentWindowInsets = WindowInsets(0),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        // imePadding di luar scroll: area scroll mengecil saat keyboard terbuka, semua field tetap terjangkau
        HeaderAndPanel(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            header = { AuthHeader() },
            panel = {
                AuthPanel {
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(subtitleRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = dimensionResource(R.dimen.spacing_large))
                    )
                    content()
                }
            }
        )
    }
}

// Menyusun header di atas panel. Panel mengisi sisa tinggi layar, dan boleh lebih tinggi
// dari layar (misalnya saat keyboard terbuka) karena seluruhnya bisa di-scroll.
@Composable
private fun HeaderAndPanel(
    header: @Composable () -> Unit,
    panel: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(contents = listOf(header, panel), modifier = modifier) { (headerMeasurables, panelMeasurables), constraints ->
        val headerPlaceable = headerMeasurables.first().measure(constraints.copy(minHeight = 0))
        // Di dalam verticalScroll, minHeight = tinggi area yang terlihat
        val remaining = (constraints.minHeight - headerPlaceable.height).coerceAtLeast(0)
        val panelPlaceable = panelMeasurables.first().measure(constraints.copy(minHeight = remaining))
        layout(constraints.maxWidth, headerPlaceable.height + panelPlaceable.height) {
            headerPlaceable.place(0, 0)
            panelPlaceable.place(0, headerPlaceable.height)
        }
    }
}

// Header gelap berisi logo dan nama aplikasi
@Composable
private fun AuthHeader() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(dimensionResource(R.dimen.padding_large))
    ) {
        SubTrackLogoTile()
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            color = colorResource(R.color.logo_light)
        )
    }
}

// Panel form dengan sudut atas membulat.
@Composable
private fun AuthPanel(content: @Composable ColumnScope.() -> Unit) {
    val radius = dimensionResource(R.dimen.radius_large)
    Surface(
        shape = RoundedCornerShape(topStart = radius, topEnd = radius),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
                modifier = Modifier
                    .widthIn(max = dimensionResource(R.dimen.form_max_width))
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(dimensionResource(R.dimen.padding_large)),
                content = content
            )
        }
    }
}

// Tautan teks untuk berpindah antara login dan register
@Composable
fun AuthLink(
    @StringRes textRes: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Text(stringResource(textRes))
    }
}
