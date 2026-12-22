package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.common.formatCount
import com.aritxonly.teakui.icons.rememberAntialiasedIconPainter
import com.aritxonly.teakui.navigation.reactionPressVisual

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun Modifier.videoActionPressInput(
    state: VideoActionPressStateHolder, tripleEnabled: Boolean, onClick: () -> Unit,
): Modifier = pointerInput(state, tripleEnabled) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val startX = down.position.x
        val startY = down.position.y
        // 所有按钮按住期间都保持压满状态
        state.gestureId++
        state.awaitingTriple = false
        state.longPressFired = false
        state.isPressing = true
        state.press = 1f
        var canceled = true
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    canceled = change.isConsumed || (tripleEnabled && change.uptimeMillis - down.uptimeMillis >= TripleStartDelayMs)
                    break
                }
                // 父级翻页/滚动一旦接管，就不再算点击。
                if (change.isConsumed ||
                    kotlin.math.abs(change.position.x - startX) > touchSlop ||
                    kotlin.math.abs(change.position.y - startY) > touchSlop
                ) {
                    break
                }
            }
        } finally {
            state.isPressing = false
            state.releaseTick += 1
        }
        // 一旦开始蓄力，中途松手也不能回落成一次点赞。
        if (!canceled && !state.rippleHolding && !state.longPressFired) onClick()
    }
}

@Composable
internal fun VideoActionVisual(
    modifier: Modifier, label: String, value: Long, icon: Painter,
    onClick: () -> Unit, state: VideoActionPressStateHolder, animatedTint: Color, waveAnchor: WaveAnchor?,
    iconSize: Dp, tripleEnabled: Boolean,
) {
    val click = rememberUpdatedState(onClick)
    Column(
        modifier = modifier
            .width(58.dp)
            .videoActionPressInput(state, tripleEnabled) { click.value() }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(36.dp).then(
                if (waveAnchor == null) Modifier else Modifier.onPlaced { waveAnchor.coordinates = it },
            ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .reactionPressVisual(blur = true) { state.press },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = rememberAntialiasedIconPainter(icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(animatedTint),
                    modifier = Modifier.size(iconSize),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (value > 0) formatCount(value) else label,
            color = animatedTint,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
