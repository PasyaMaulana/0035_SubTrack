package com.example.subtrack.view.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.example.subtrack.R
import com.example.subtrack.view.theme.Motion

// Skeleton loading: kerangka abu-abu berdenyut yang menyerupai bentuk isi layar.
// Dipakai sebagai pengganti spinner supaya user langsung melihat susunan layar saat data dimuat.

private const val PULSE_MIN_ALPHA = 0.5f

// false pada frame pertama, lalu true. Dipakai untuk menganimasikan nilai dari 0 saat komponen muncul.
@Composable
fun rememberAppeared(): Boolean {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    return appeared
}

// Kotak placeholder. Alpha berasal dari induk supaya semua kotak berdenyut serempak.
@Composable
private fun SkeletonBox(
    alpha: () -> Float,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(dimensionResource(R.dimen.radius_small)),
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha() }
            .clip(shape)
            .background(color)
    )
}

// Satu baris teks palsu dengan lebar relatif terhadap induk
@Composable
private fun SkeletonLine(
    alpha: () -> Float,
    widthFraction: Float,
    height: Dp = dimensionResource(R.dimen.skeleton_text),
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    SkeletonBox(alpha = alpha, color = color, modifier = Modifier.fillMaxWidth(widthFraction).height(height))
}

// Kerangka layar skeleton: menyiapkan animasi denyut dan label aksesibilitas "Memuat data…".
// header = bagian selebar layar di atas isi, untuk layar yang memakai BrandHeader.
@Composable
private fun SkeletonScaffold(
    modifier: Modifier = Modifier,
    header: @Composable (alpha: () -> Float) -> Unit = {},
    content: @Composable (alpha: () -> Float) -> Unit
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = PULSE_MIN_ALPHA,
        // Reverse memutar balik, jadi satu arah = setengah siklus
        animationSpec = infiniteRepeatable(Motion.spec(Motion.SKELETON_CYCLE_MS / 2), RepeatMode.Reverse),
        label = "skeletonPulse"
    )
    val loadingText = stringResource(R.string.msg_loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            // Screen reader cukup membaca satu label, bukan setiap kotak placeholder
            .clearAndSetSemantics { contentDescription = loadingText }
    ) {
        header { pulse }
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            content { pulse }
        }
    }
}

// Skeleton untuk layar daftar (langganan, katalog, grup): kartu berisi ikon dan dua baris teks
@Composable
fun ListSkeleton(modifier: Modifier = Modifier, itemCount: Int = 6) {
    SkeletonScaffold(modifier = modifier) { alpha ->
        repeat(itemCount) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
                    modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
                ) {
                    SkeletonBox(alpha = alpha, modifier = Modifier.size(dimensionResource(R.dimen.icon_large)))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
                        modifier = Modifier.weight(1f)
                    ) {
                        SkeletonLine(alpha = alpha, widthFraction = 0.6f, height = dimensionResource(R.dimen.skeleton_title))
                        SkeletonLine(alpha = alpha, widthFraction = 0.4f)
                    }
                }
            }
        }
    }
}

// Skeleton dashboard: header (sapaan dan estimasi), dua kartu kecil, lalu dua bagian berjudul
@Composable
fun DashboardSkeleton(modifier: Modifier = Modifier) {
    val onBrand = colorResource(R.color.logo_tile_border)
    SkeletonScaffold(
        modifier = modifier,
        header = { alpha ->
            BrandHeader {
                SkeletonLine(alpha, widthFraction = 0.4f, height = dimensionResource(R.dimen.skeleton_headline), color = onBrand)
                SkeletonLine(alpha, widthFraction = 0.6f, color = onBrand)
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
                SkeletonLine(alpha, widthFraction = 0.3f, color = onBrand)
                SkeletonLine(alpha, widthFraction = 0.65f, height = dimensionResource(R.dimen.skeleton_headline), color = onBrand)
            }
        }
    ) { alpha ->
        Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))) {
            repeat(2) {
                SkeletonBox(
                    alpha = alpha,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f).height(dimensionResource(R.dimen.skeleton_stat_height))
                )
            }
        }
        repeat(2) {
            SkeletonLine(alpha = alpha, widthFraction = 0.45f, height = dimensionResource(R.dimen.skeleton_title))
            SkeletonBox(
                alpha = alpha,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().height(dimensionResource(R.dimen.skeleton_section_height))
            )
        }
    }
}

// Kartu berisi baris label (kiri) dan nilai (kanan), seperti InfoRow
@Composable
private fun SkeletonInfoCard(alpha: () -> Float, rows: Int) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            SkeletonLine(alpha = alpha, widthFraction = 0.4f, height = dimensionResource(R.dimen.skeleton_title))
            repeat(rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_large))) {
                    Box(modifier = Modifier.weight(1f)) { SkeletonLine(alpha = alpha, widthFraction = 0.6f) }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        SkeletonLine(alpha = alpha, widthFraction = 0.7f)
                    }
                }
            }
        }
    }
}

// Skeleton profil: header (avatar bulat dan nama), lalu kartu informasi akun dan tentang aplikasi
@Composable
fun ProfileSkeleton(modifier: Modifier = Modifier) {
    val onBrand = colorResource(R.color.logo_tile_border)
    SkeletonScaffold(
        modifier = modifier,
        header = { alpha ->
            BrandHeader(horizontalAlignment = Alignment.CenterHorizontally) {
                SkeletonBox(
                    alpha = alpha,
                    shape = CircleShape,
                    color = onBrand,
                    modifier = Modifier.size(dimensionResource(R.dimen.avatar_size))
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                SkeletonLine(alpha, widthFraction = 0.45f, height = dimensionResource(R.dimen.skeleton_headline), color = onBrand)
                SkeletonLine(alpha, widthFraction = 0.2f, height = dimensionResource(R.dimen.skeleton_title), color = onBrand)
            }
        }
    ) { alpha ->
        SkeletonInfoCard(alpha = alpha, rows = 3)
        SkeletonInfoCard(alpha = alpha, rows = 2)
    }
}

// Skeleton layar detail (langganan, grup): judul lalu kartu-kartu berisi baris info
@Composable
fun DetailSkeleton(modifier: Modifier = Modifier) {
    SkeletonScaffold(modifier = modifier) { alpha ->
        Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small))) {
            SkeletonLine(alpha = alpha, widthFraction = 0.5f, height = dimensionResource(R.dimen.skeleton_headline))
            SkeletonLine(alpha = alpha, widthFraction = 0.3f)
        }
        SkeletonInfoCard(alpha = alpha, rows = 5)
        SkeletonInfoCard(alpha = alpha, rows = 3)
    }
}
