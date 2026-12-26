package com.aritxonly.bdfun.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.sin

val LocalCollectionPlaying = staticCompositionLocalOf<State<Boolean>?> { null }

@Composable
internal fun CollectionPulse(color: Color, playing: Boolean = LocalCollectionPlaying.current?.value == true) {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing) phase.animateTo(phase.value + 1f, infiniteRepeatable(tween(950, easing = LinearEasing)))
    }
    Canvas(Modifier.size(15.4.dp)) {
        val stroke = size.width * .078f
        repeat(7) { i ->
            val height = when (i) {
                0 -> .25f
                1, 4 -> .55f
                2 -> .43f
                3 -> .92f
                5 -> .34f
                else -> .21f
            }
            val wave = if (playing) sin((phase.value - i / 7f) * 6.283185f) else 0f
            val half = (size.height * (height + wave * if (i == 3) .07f else .12f) - stroke) / 2
            val x = center.x + (i - 3) * size.width * .154f
            drawLine(color, Offset(x, center.y - half), Offset(x, center.y + half), stroke, StrokeCap.Round)
        }
    }
}
