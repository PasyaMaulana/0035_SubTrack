package com.example.subtrack.view.group

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.subtrack.R
import com.example.subtrack.model.dto.Group
import com.example.subtrack.util.rupiahText
import com.example.subtrack.view.components.rememberAppeared
import com.example.subtrack.view.theme.Motion

// Bar progres iuran grup: terkumpul dibanding total biaya. Dipakai di detail grup;
// nominalnya ditulis besar di atas bar.
@Composable
fun DuesProgress(group: Group, modifier: Modifier = Modifier) {
    val summary = group.summary
    val collectedText = stringResource(
        R.string.format_collected_of_total,
        rupiahText(summary.collected),
        rupiahText(group.totalCost)
    )
    // Progres "mengisi" dari 0 saat kartu pertama tampil
    val progress by animateFloatAsState(
        targetValue = if (rememberAppeared()) collectedRatio(summary.collected, group.totalCost) else 0f,
        animationSpec = Motion.spec(Motion.BAR_MS),
        label = "duesProgress"
    )
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier
            .fillMaxWidth()
            .height(dimensionResource(R.dimen.progress_bar_height))
            .semantics { contentDescription = collectedText }
    )
}

// Nominal terkumpul (kiri) dan jumlah anggota lunas (kanan)
@Composable
private fun DuesText(group: Group) {
    val summary = group.summary
    Row {
        Text(
            text = stringResource(
                R.string.format_collected_of_total,
                rupiahText(summary.collected),
                rupiahText(group.totalCost)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.format_paid_count, summary.paidCount, summary.memberCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
    }
}

// Status kuota di kartu daftar grup: satu kotak per kuota anggota, berurutan
// lunas (mint), belum lunas (oranye), lalu kosong (hanya garis tepi), ditambah keterangan nominal.
@Composable
fun QuotaStatus(group: Group, modifier: Modifier = Modifier) {
    val paid = group.summary.paidCount
    val unpaid = (group.summary.memberCount - paid).coerceAtLeast(0)
    val empty = (group.maxMembers - paid - unpaid).coerceAtLeast(0)
    val description = stringResource(R.string.cd_quota, paid, unpaid, empty)

    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = modifier.fillMaxWidth()
    ) {
        // Kotak membagi rata lebar kartu, jadi 2 sampai 20 kuota selalu muat satu baris
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = description }
        ) {
            val box = Modifier.weight(1f)
            repeat(paid) { QuotaBox(color = colorResource(R.color.quota_paid), modifier = box) }
            repeat(unpaid) { QuotaBox(color = colorResource(R.color.quota_unpaid), modifier = box) }
            repeat(empty) {
                QuotaBox(color = Color.Transparent, borderColor = MaterialTheme.colorScheme.outline, modifier = box)
            }
        }
        DuesText(group = group)
    }
}

@Composable
private fun QuotaBox(color: Color, modifier: Modifier = Modifier, borderColor: Color = color) {
    val shape = RoundedCornerShape(dimensionResource(R.dimen.radius_extra_small))
    Box(
        modifier = modifier
            .height(dimensionResource(R.dimen.quota_box_height))
            .background(color, shape)
            .border(dimensionResource(R.dimen.border_width), borderColor, shape)
    )
}

// Nilai 0..1 untuk LinearProgressIndicator; total 0 dianggap belum ada progres
private fun collectedRatio(collected: Long, total: Long): Float =
    if (total <= 0) 0f else (collected.toFloat() / total).coerceIn(0f, 1f)
