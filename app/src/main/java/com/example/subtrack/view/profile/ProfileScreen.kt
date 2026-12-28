package com.example.subtrack.view.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.BuildConfig
import com.example.subtrack.R
import com.example.subtrack.model.dto.User
import com.example.subtrack.util.displayDateTime
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.BrandHeader
import com.example.subtrack.view.components.ConfirmDialog
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.InfoRow
import com.example.subtrack.view.components.ProfileSkeleton
import com.example.subtrack.view.components.RefreshableFullContent
import com.example.subtrack.view.components.RoleChip
import com.example.subtrack.view.components.SubTrackLogo
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.text
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.profile.ProfileUiState
import com.example.subtrack.viewmodel.profile.ProfileViewModel

// Tab Profil (USER dan ADMIN): avatar inisial, data akun, tentang aplikasi, dan tombol Keluar.
// Setelah logout sesi dihapus, NavGraph yang memindahkan ke layar login.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }
    // Dialog konfirmasi keluar; rememberSaveable supaya tetap terbuka saat layar diputar
    var showConfirmation by rememberSaveable { mutableStateOf(false) }

    val messageText = viewModel.message?.text()
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = { SubTrackTopAppBar(titleRes = R.string.menu_profile, onBrand = true) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = viewModel.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            when (val state = viewModel.uiState) {
                is ProfileUiState.Loading -> ProfileSkeleton()
                // Saat profil gagal dimuat, tombol Keluar tetap tersedia supaya user tidak terjebak
                is ProfileUiState.Error -> RefreshableFullContent {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        ErrorView(
                            message = state.message.text(),
                            onRetry = viewModel::retry,
                            modifier = Modifier.weight(1f)
                        )
                        LogoutButton(
                            isLoggingOut = viewModel.isLoggingOut,
                            onClick = { showConfirmation = true },
                            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
                        )
                    }
                }
                is ProfileUiState.Success -> ProfileContent(
                    user = state.user,
                    isLoggingOut = viewModel.isLoggingOut,
                    onLogout = { showConfirmation = true }
                )
            }
        }
    }

    if (showConfirmation) {
        ConfirmDialog(
            message = stringResource(R.string.confirm_logout_message),
            onConfirm = {
                showConfirmation = false
                viewModel.logout()
            },
            onCancel = { showConfirmation = false },
            titleRes = R.string.confirm_logout_title,
            confirmRes = R.string.btn_logout,
            icon = Icons.AutoMirrored.Filled.Logout
        )
    }
}

@Composable
private fun ProfileContent(
    user: User,
    isLoggingOut: Boolean,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    // verticalScroll juga membuat pull to refresh bisa ditarik
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ProfileHeader(user = user)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large)),
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            InfoSection(titleRes = R.string.label_account_info) {
                InfoRow(labelRes = R.string.label_email, value = user.email)
                InfoRow(labelRes = R.string.label_role, value = stringResource(user.role.label))
                InfoRow(
                    labelRes = R.string.label_joined_since,
                    value = displayDateTime(user.createdAt).ifBlank { stringResource(R.string.empty_value) },
                    showDivider = false
                )
            }

            InfoSection(titleRes = R.string.label_about_app) {
                AboutApp()
            }

            LogoutButton(isLoggingOut = isLoggingOut, onClick = onLogout)
        }
    }
}

// Avatar inisial, nama, dan chip role di header biru gelap. Email ada di kartu informasi akun.
@Composable
private fun ProfileHeader(user: User, modifier: Modifier = Modifier) {
    BrandHeader(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        InitialsAvatar(name = user.name)
        Text(
            text = user.name,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = dimensionResource(R.dimen.padding_small))
        )
        RoleChip(role = user.role)
    }
}

// Lingkaran berisi huruf pertama nama. Hanya hiasan, nama sudah tertulis di bawahnya.
@Composable
private fun InitialsAvatar(name: String, modifier: Modifier = Modifier) {
    val initials = name.trim().firstOrNull()?.uppercase() ?: stringResource(R.string.empty_value)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(dimensionResource(R.dimen.avatar_size))
            .background(colorResource(R.color.logo_light), CircleShape)
            .clearAndSetSemantics { }
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.headlineMedium,
            color = colorResource(R.color.ic_launcher_background)
        )
    }
}

// Logo, nama, versi, tagline, dan keterangan bahwa aplikasi hanya mencatat
@Composable
private fun AboutApp(modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))
        ) {
            // Dekorasi saja, nama aplikasi di sebelahnya sudah dibaca screen reader
            SubTrackLogo(size = dimensionResource(R.dimen.logo_size_medium), contentDescription = null)
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.format_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.msg_record_only),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Kartu berjudul berisi baris-baris info
@Composable
private fun InfoSection(
    @StringRes titleRes: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = dimensionResource(R.dimen.padding_small))
            )
            content()
        }
    }
}

// Tombol Keluar berwarna error; saat logout berjalan diganti indikator loading
@Composable
private fun LogoutButton(isLoggingOut: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val logoutText = stringResource(R.string.msg_logout)
    // Tombol bergaris merah: tetap jelas sebagai aksi keluar tanpa terlalu mencolok
    OutlinedButton(
        shape = MaterialTheme.shapes.small,
        onClick = onClick,
        enabled = !isLoggingOut,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        border = BorderStroke(dimensionResource(R.dimen.border_width), MaterialTheme.colorScheme.error),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = dimensionResource(R.dimen.form_max_width))
            .height(dimensionResource(R.dimen.button_height))
    ) {
        if (isLoggingOut) {
            CircularProgressIndicator(
                strokeWidth = dimensionResource(R.dimen.progress_stroke),
                modifier = Modifier
                    .size(dimensionResource(R.dimen.icon_medium))
                    .semantics { contentDescription = logoutText }
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(dimensionResource(R.dimen.icon_small))
            )
            Text(
                text = stringResource(R.string.btn_logout),
                modifier = Modifier.padding(start = dimensionResource(R.dimen.padding_small))
            )
        }
    }
}
