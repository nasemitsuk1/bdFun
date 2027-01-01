package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.comment.CommentItem
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun RowScope.CommentRowMetadata(
    item: CommentItem,
    onReply: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val noFontPad = TextStyle(
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            LineHeightStyle.Alignment.Center,
            LineHeightStyle.Trim.Both,
        ),
    )
    val showIp = item.ipLocation.isNotBlank() && LocalSettingsBindings.current.showIpLocation
    val ipText = item.ipLocation
        .removePrefix("IP属地：")
        .removePrefix("IP属地:")
        .removePrefix("IP：")
        .removePrefix("IP:")
        .trim()
    val metaText = if (showIp && ipText.isNotEmpty()) {
        "${com.aritxonly.bdfun.core.common.formatRelativeTime(item.ctime)}  $ipText"
    } else {
        com.aritxonly.bdfun.core.common.formatRelativeTime(item.ctime)
    }

    Row(modifier = Modifier.weight(1f)) {
        Text(
            text = metaText,
            color = colors.onBackgroundVariant,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = noFontPad,
            modifier = Modifier
                .weight(1f, fill = false)
                .alignByBaseline(),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "回复",
            color = colors.onBackgroundVariant,
            fontSize = 11.sp,
            maxLines = 1,
            style = noFontPad,
            modifier = Modifier
                .alignByBaseline()
                .clip(Capsule())
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onReply,
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}
