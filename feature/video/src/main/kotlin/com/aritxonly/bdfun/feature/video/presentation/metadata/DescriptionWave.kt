package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal val LocalDescriptionMotion = staticCompositionLocalOf<VideoDescriptionStateHolder?> { null }

/** 后续条目依次压缩/恢复原有间距，静止时不改变任何尺寸或点击坐标。 */
@Composable
internal fun Modifier.descriptionWave(index: Int): Modifier {
    val motion = LocalDescriptionMotion.current ?: return this
    if (index > 9) return this
    return layout { measurable, constraints ->
        val child = measurable.measure(constraints)
        val phase = if (motion.expanded) motion.progress else 1f - motion.progress
        val t = ((phase - (index - 1) * .045f) / .64f).coerceIn(0f, 1f)
        val pulse = 4f * t * (1f - t)
        val delta = ((if (motion.expanded) -1 else 1) * pulse * (if (index < 4) 5.dp else 2.dp).toPx()).roundToInt()
        val h = (child.height + delta).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(child.width, h) { child.placeRelative(0, h - child.height) }
    }
}
