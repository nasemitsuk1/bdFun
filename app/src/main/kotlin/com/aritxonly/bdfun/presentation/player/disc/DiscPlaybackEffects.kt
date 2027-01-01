package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.delay

@Composable
internal fun DiscPlaybackEffects(runtime: DiscRuntime, breathe: Boolean) {
    val playing = runtime.session.playing
    LaunchedEffect(breathe) {
        if (!breathe) return@LaunchedEffect
        val start = System.nanoTime()
        while (true) {
            runtime.ui.breathPhase = ((System.nanoTime() - start) / 1_000_000f % 2400f) / 2400f
            delay(33)
        }
    }
    DiscRotationEffect(playing && !runtime.ui.exiting) { delta ->
        runtime.ui.spin = (runtime.ui.spin + delta) % 360f
    }
}

/** 所有唱片共用的旋转速度与帧节奏。 */
@Composable
internal fun DiscRotationEffect(enabled: Boolean, advance: (Float) -> Unit) {
    val currentAdvance by rememberUpdatedState(advance)
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        var last = System.nanoTime()
        while (true) {
            val now = System.nanoTime()
            val dt = (now - last) / 1_000_000_000f
            last = now
            currentAdvance(dt * 55f)
            delay(33L)
        }
    }
}
