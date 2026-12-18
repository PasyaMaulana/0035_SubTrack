package com.example.subtrack.view.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.util.rupiahText

// Harga dan siklus tagihan rata kanan, dipakai di kartu langganan dan grup
@Composable
fun PriceColumn(price: Long, cycle: BillingCycle, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.End, modifier = modifier) {
        Text(text = rupiahText(price), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(cycle.label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
