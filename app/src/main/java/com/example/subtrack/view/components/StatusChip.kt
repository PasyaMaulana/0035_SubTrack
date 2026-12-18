package com.example.subtrack.view.components

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.example.subtrack.R
import com.example.subtrack.model.dto.DuesStatus
import com.example.subtrack.model.dto.Role
import com.example.subtrack.model.dto.SubscriptionStatus
import com.example.subtrack.util.BillMark

// Chip kecil (badge) untuk status. Warna teks dan latar dari colors.xml,
// otomatis berganti versi gelap dari values-night/colors.xml.
@Composable
fun StatusChip(
    @StringRes labelRes: Int,
    @ColorRes textColorRes: Int,
    @ColorRes backgroundColorRes: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_small)),
        color = colorResource(backgroundColorRes),
        contentColor = colorResource(textColorRes),
        modifier = modifier
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(
                horizontal = dimensionResource(R.dimen.padding_small),
                vertical = dimensionResource(R.dimen.padding_extra_small)
            )
        )
    }
}

// Chip status langganan: Aktif (hijau), Dijeda (kuning), Dibatalkan (abu-abu)
@Composable
fun SubscriptionStatusChip(status: SubscriptionStatus, modifier: Modifier = Modifier) {
    val (text, containerColorRes) = when (status) {
        SubscriptionStatus.ACTIVE -> R.color.status_active to R.color.status_active_container
        SubscriptionStatus.PAUSED -> R.color.status_paused to R.color.status_paused_container
        SubscriptionStatus.CANCELLED -> R.color.status_cancelled to R.color.status_cancelled_container
    }
    StatusChip(labelRes = status.label, textColorRes = text, backgroundColorRes = containerColorRes, modifier = modifier)
}

// Chip penanda tagihan: Terlambat (merah), Segera jatuh tempo (oranye)
@Composable
fun BillMarkChip(mark: BillMark, modifier: Modifier = Modifier) {
    val (text, containerColorRes) = when (mark) {
        BillMark.OVERDUE -> R.color.bill_due_urgent to R.color.bill_due_urgent_container
        BillMark.DUE_SOON -> R.color.bill_due_soon to R.color.bill_due_soon_container
    }
    StatusChip(labelRes = mark.label, textColorRes = text, backgroundColorRes = containerColorRes, modifier = modifier)
}

// Chip status iuran anggota: Lunas (hijau), Belum Lunas (oranye)
@Composable
fun DuesStatusChip(status: DuesStatus, modifier: Modifier = Modifier) {
    val (text, containerColorRes) = when (status) {
        DuesStatus.LUNAS -> R.color.status_paid to R.color.status_paid_container
        DuesStatus.BELUM_LUNAS -> R.color.status_unpaid to R.color.status_unpaid_container
    }
    StatusChip(labelRes = status.label, textColorRes = text, backgroundColorRes = containerColorRes, modifier = modifier)
}

// Chip status layanan katalog: Aktif (hijau), Nonaktif (abu-abu)
@Composable
fun ServiceStatusChip(inputEnabled: Boolean, modifier: Modifier = Modifier) {
    if (inputEnabled) {
        StatusChip(R.string.label_active, R.color.status_active, R.color.status_active_container, modifier)
    } else {
        StatusChip(R.string.label_inactive, R.color.status_cancelled, R.color.status_cancelled_container, modifier)
    }
}

// Chip peran akun: Admin (ungu), User (biru)
@Composable
fun RoleChip(role: Role, modifier: Modifier = Modifier) {
    val (text, containerColorRes) = when (role) {
        Role.ADMIN -> R.color.role_admin to R.color.role_admin_container
        Role.USER -> R.color.role_user to R.color.role_user_container
    }
    StatusChip(labelRes = role.label, textColorRes = text, backgroundColorRes = containerColorRes, modifier = modifier)
}
