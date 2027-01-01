package com.aritxonly.bdfun.presentation.common.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import com.aritxonly.bdfun.design.AdaptiveCardShape
import com.aritxonly.bdfun.ui.OneTakeAnchor

@Composable
internal fun rememberCardRadiusPx(anchor: OneTakeAnchor, shape: AdaptiveCardShape): () -> Float {
    val density = LocalDensity.current
    return remember(anchor, shape, density) { { shape.radiusPx(anchor.coordinates, density) } }
}
