package com.aritxonly.bdfun.ui

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.aritxonly.bdfun.core.domain.LargeTabletSmallestWidthDp

@Composable
internal fun videoListGridCells(wide: Boolean, narrowColumns: Int = 1): GridCells = when {
    !wide -> GridCells.Fixed(narrowColumns)
    LocalConfiguration.current.smallestScreenWidthDp >= LargeTabletSmallestWidthDp -> GridCells.Fixed(3)
    else -> BoundedVideoGridCells(280.dp, 420.dp)
}

/** Fill as many readable cards as fit, without stretching cards on larger windows. */
internal class BoundedVideoGridCells(private val minSize: Dp, private val maxSize: Dp) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> =
        boundedVideoCellSizes(availableSize, spacing, minSize.roundToPx(), maxSize.roundToPx())
}

internal fun boundedVideoCellSizes(available: Int, spacing: Int, min: Int, max: Int): List<Int> {
    require(min > 0 && max >= min && spacing >= 0)
    val width = available.coerceAtLeast(0)
    val count = ((width + spacing) / (min + spacing)).coerceAtLeast(1)
    val cardSpace = (width - spacing * (count - 1)).coerceAtLeast(0)
    val base = (cardSpace / count).coerceAtMost(max)
    val remainder = if (base < max) cardSpace % count else 0
    return List(count) { base + if (it < remainder) 1 else 0 }
}

internal class BoundedVideoStaggeredGridCells(private val minSize: Dp, private val maxSize: Dp) :
    androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): IntArray =
        boundedVideoCellSizes(availableSize, spacing, minSize.roundToPx(), maxSize.roundToPx()).toIntArray()
}

/** 三列横排视频卡片需要比默认 680dp 的单栏视口更宽的空间。 */
@Composable
internal fun videoListMaxWidth(): Dp? =
    if (LocalConfiguration.current.smallestScreenWidthDp >= LargeTabletSmallestWidthDp) 1304.dp else null
