package com.aritxonly.bdfun.presentation.common.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.aritxonly.bdfun.design.AdaptiveCardShape
import com.aritxonly.bdfun.design.rememberMediaCardShape

/** 整行负责点击和转场位置，圆角只取实际封面的尺寸。 */
internal class CoverClip(shape: AdaptiveCardShape, density: Density) {
    private var coordinates: LayoutCoordinates? = null
    val modifier = Modifier.onPlaced { coordinates = it }.clip(shape)
    val radiusPx = { shape.radiusPx(coordinates, density) }
}

@Composable
internal fun rememberCoverClip(): CoverClip {
    val shape = rememberMediaCardShape()
    val density = LocalDensity.current
    return remember(shape, density) { CoverClip(shape, density) }
}
