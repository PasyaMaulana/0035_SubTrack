package com.example.subtrack.view.components

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.ui.Modifier
import com.example.subtrack.view.theme.Motion

// animateItem dengan durasi dan easing aplikasi: item baru dan terhapus fade, item lain bergeser halus.
// Hanya untuk item LazyColumn yang memakai key.
fun LazyItemScope.animatedItem(): Modifier = Modifier.animateItem(
    fadeInSpec = Motion.spec(Motion.PAGE_MS),
    placementSpec = Motion.spec(Motion.PAGE_MS),
    fadeOutSpec = Motion.spec(Motion.PAGE_MS)
)
