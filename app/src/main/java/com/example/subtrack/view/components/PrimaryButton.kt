package com.example.subtrack.view.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.example.subtrack.R
import com.example.subtrack.view.theme.Motion

private const val PRESSED_SCALE = 0.98f

// Tombol utama form; saat loading tombol nonaktif dan menampilkan indikator putar.
// Saat ditekan tombol sedikit mengecil.
@Composable
fun PrimaryButton(
    @StringRes textRes: Int,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESSED_SCALE else 1f,
        animationSpec = Motion.spec(Motion.PRESS_MS),
        label = "buttonPress"
    )
    Button(
        shape = MaterialTheme.shapes.small,
        onClick = onClick,
        interactionSource = interactionSource,
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = dimensionResource(R.dimen.spacing_small))
            .height(dimensionResource(R.dimen.button_height))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = dimensionResource(R.dimen.progress_stroke),
                modifier = Modifier.size(dimensionResource(R.dimen.icon_medium))
            )
        } else {
            Text(stringResource(textRes))
        }
    }
}
