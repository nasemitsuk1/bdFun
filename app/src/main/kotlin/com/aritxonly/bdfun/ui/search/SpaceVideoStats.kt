package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun VideoRowStats(label: String, plays: Long) {
    if (label.isBlank() && plays <= 0L) return
    val color = MiuixTheme.colorScheme.onBackgroundVariant
    Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        if (plays > 0L) {
            MetricGlyph(true, color = color, size = 12.dp)
            Text(formatCount(plays), Modifier.padding(start = 3.dp, end = 7.dp), color = color, style = VideoCardOwnerStyle, fontSize = 10.sp)
        }
        Text(label, color = color, style = VideoCardOwnerStyle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SubmissionStats(plays: Long, danmaku: Long, modifier: Modifier = Modifier) {
    val color = MiuixTheme.colorScheme.onBackgroundVariant
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        MetricGlyph(true, color = color, size = 12.dp)
        Text(formatCount(plays), Modifier.padding(start = 3.dp, end = 7.dp), color = color,
            style = VideoCardOwnerStyle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        MetricGlyph(false, color = color, size = 12.dp)
        Text(formatCount(danmaku), Modifier.padding(start = 3.dp), color = color,
            style = VideoCardOwnerStyle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
