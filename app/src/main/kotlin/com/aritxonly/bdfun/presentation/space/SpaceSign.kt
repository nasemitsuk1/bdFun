package com.aritxonly.bdfun

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.design.revealBlur
import androidx.compose.foundation.layout.wrapContentHeight
import com.aritxonly.bdfun.design.clipRevealHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ExpandableSign(text: String, ui: SpaceSignStateHolder, progress: Float) {
    val colors = MiuixTheme.colorScheme
    val density = LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = androidx.compose.ui.text.TextStyle(
        color = colors.onBackgroundVariant,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
    )
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val widthPx = with(density) { maxWidth.toPx() }
            .toInt()
            .coerceAtLeast(1)
        val fullLayout = remember(text, style, widthPx, measurer) { measurer.measure(
            text = androidx.compose.ui.text.AnnotatedString(text),
            style = style,
            maxLines = Int.MAX_VALUE,
            constraints = androidx.compose.ui.unit.Constraints(maxWidth = widthPx),
        ) }
        val oneLineLayout = remember(text, style, widthPx, measurer) { measurer.measure(
            text = androidx.compose.ui.text.AnnotatedString(text),
            style = style,
            maxLines = 1,
            constraints = androidx.compose.ui.unit.Constraints(maxWidth = widthPx),
        ) }
        val collapsedPx = oneLineLayout.size.height.toFloat()
        val fullPx = fullLayout.size.height.toFloat()
        val expandable = fullPx > collapsedPx + 1f
        androidx.compose.runtime.SideEffect { ui.expandable = expandable }
        val targetPx = collapsedPx + (fullPx - collapsedPx) * progress
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { targetPx.toDp() })
                .clipRevealHeight(progress),
        ) {
            Text(
                text = text,
                style = style,
                maxLines = Int.MAX_VALUE,
                modifier = Modifier.wrapContentHeight(androidx.compose.ui.Alignment.Top, unbounded = true)
                    .revealBlur(collapsedPx, progress),
            )
        }
    }
}

internal class SpaceSignStateHolder {
    var expanded by mutableStateOf(false)
    var expandable by mutableStateOf(false)
}
