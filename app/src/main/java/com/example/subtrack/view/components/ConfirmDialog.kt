package com.example.subtrack.view.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.subtrack.R

// Dialog konfirmasi. Default untuk hapus data; bisa dipakai juga untuk keluar akun
// dengan mengganti titleRes, confirmRes, dan ikon.
// pesan berupa teks karena sering memuat nama data, contoh
// stringResource(R.string.confirm_delete_subscription, langganan.planName)
@Composable
fun ConfirmDialog(
    message: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes titleRes: Int = R.string.confirm_delete_title,
    @StringRes confirmRes: Int = R.string.btn_delete,
    icon: ImageVector = Icons.Filled.DeleteOutline,
    // true = tombol konfirmasi merah (hapus, keluar); false = warna primary
    dangerous: Boolean = true
) {
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { Icon(imageVector = icon, contentDescription = null) },
        title = { Text(stringResource(titleRes)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(confirmRes),
                    color = if (dangerous) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        modifier = modifier
    )
}
