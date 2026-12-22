package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.runtime.rememberCoroutineScope
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

internal typealias TriplePressAction = (onResult: (Boolean) -> Unit) -> Unit

internal class VideoActionPressStateHolder {
    var gestureId = 0L
    var awaitingTriple by mutableStateOf(false)
    var isPressing by mutableStateOf(false)
    var press by mutableFloatStateOf(0f)
    var releaseTick by mutableIntStateOf(0)
    var longPressFired by mutableStateOf(false)
    var rippleHolding by mutableStateOf(false)
    var rippleBurst by mutableIntStateOf(0)
}
@Composable
internal fun VideoActionPressDecay(state: VideoActionPressStateHolder, kind: ActionKind) {
    val pressDecayMs = if (kind == ActionKind.Coin) 230f else 160f
    LaunchedEffect(state.isPressing, state.releaseTick) {
        if (state.isPressing) {
            state.press = 1f
        } else {
            // 首帧 press 本来就是 0，别把它“回弹”成 1 再落回去
            if (state.press <= 0.01f) return@LaunchedEffect
            val startNanos = System.nanoTime()
            while (true) {
                val t = ((System.nanoTime() - startNanos) / 1_000_000f / pressDecayMs)
                    .coerceIn(0f, 1f)
                state.press = 1f - t
                if (t >= 1f) break
                kotlinx.coroutines.delay(8)
            }
            state.press = 0f
        }
    }
}

@Composable
internal fun VideoActionLongPress(state: VideoActionPressStateHolder, onLongPress: TriplePressAction?) {
    if (onLongPress == null) return
    val scope = rememberCoroutineScope()
    val haptics by rememberUpdatedState(
        VideoActionHaptics(LocalContext.current, com.aritxonly.teakui.theme.LocalHapticsEnabled.current)
    )
    val currentLongPress by rememberUpdatedState(onLongPress)
    LaunchedEffect(state, state.isPressing, state.releaseTick) {
        val gesture = state.gestureId
        if (!state.isPressing) {
            state.rippleHolding = false
            // 松手后短暂保留正在传播的波纹，等接口确认；弱网时不让动画一直挂着。
            if (state.awaitingTriple) {
                delay(900)
                if (gesture == state.gestureId) state.awaitingTriple = false
            }
            return@LaunchedEffect
        }
        delay(TripleStartDelayMs)
        if (!state.isPressing || gesture != state.gestureId) return@LaunchedEffect
        state.rippleHolding = true
        val start = SystemClock.uptimeMillis()
        // 以水波周期为基准逐渐加快节拍，按绝对时间调度，掉帧时不补震。
        for (beat in likeWaveBeats) {
            val target = start + beat.atMs
            delay(target - SystemClock.uptimeMillis())
            if (!state.isPressing || gesture != state.gestureId) return@LaunchedEffect
            if (SystemClock.uptimeMillis() - target < 80L) haptics.pulseVibrate(beat.amplitude)
        }
        delay(start + TripleHoldMs - SystemClock.uptimeMillis())
        if (!state.isPressing || gesture != state.gestureId || state.longPressFired) return@LaunchedEffect
        state.longPressFired = true
        state.awaitingTriple = true
        currentLongPress { success ->
            if (scope.isActive && gesture == state.gestureId) {
                state.awaitingTriple = false
                if (success) {
                    state.rippleBurst++
                    haptics.strongVibrate()
                }
            }
        }
    }
}
