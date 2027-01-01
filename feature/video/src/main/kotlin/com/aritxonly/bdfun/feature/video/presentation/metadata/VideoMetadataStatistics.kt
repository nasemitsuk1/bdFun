package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.bdfun.core.common.formatCount
import com.aritxonly.bdfun.core.common.formatDateTime

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import com.aritxonly.teakui.icons.AppGlyph
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.offset

val VideoBadgeBackground = Color(0xFFFF8A00).copy(alpha = 0.65f)

@Composable
internal fun VideoMetadataTitle(content: VideoMetadataContent, slots: VideoMetadataSlots) {
    val colors = MiuixTheme.colorScheme
    val detail = content.detail
    val video = content.video
    val plainTitle = detail?.title?.takeIf { it.isNotBlank() } ?: video.title
    val title = androidx.compose.ui.text.buildAnnotatedString {
        if (video.isCharge || detail?.isCharge == true) appendInlineContent("charge", "充电")
        append(plainTitle)
    }
    val charge = androidx.compose.foundation.text.InlineTextContent(
        androidx.compose.ui.text.Placeholder(32.sp, 15.sp, androidx.compose.ui.text.PlaceholderVerticalAlign.TextCenter),
    ) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
            Text("充电", color = Color.Black, fontSize = 9.sp, lineHeight = 10.sp, maxLines = 1,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.background(VideoBadgeBackground, com.kyant.shapes.Capsule())
                    .padding(horizontal = 4.dp, vertical = 1.dp))
        }
    }
    val copyTitle = androidx.compose.runtime.rememberUpdatedState { slots.copyText(plainTitle) }
    Text(title, inlineContent = mapOf("charge" to charge), color = colors.onBackground,
        modifier = Modifier.pointerInput(plainTitle) {
            detectTapGestures(onLongPress = { copyTitle.value() })
        }.semantics { onLongClick("复制标题") { copyTitle.value(); true } },
        fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
}

@Composable
internal fun VideoMetadataStatistics(content: VideoMetadataContent, slots: VideoMetadataSlots) {
    val colors = MiuixTheme.colorScheme
    val detail = content.detail
    val video = content.video
    val onlineCount = content.onlineCount
    val onlineText = content.onlineText

    val text = buildAnnotatedString {
        appendInlineContent("play", "[播放]")
        append("\u00A0")
        append(formatCount(detail?.play ?: video.play.toLong()))
        append("   ")
        appendInlineContent("danmaku", "[弹幕]")
        append("\u00A0")
        append(formatCount(detail?.danmaku ?: video.danmaku.toLong()))
        detail?.pubdate?.takeIf { it > 0 }?.let {
            append("   ")
            append(formatDateTime(it))
        }
        if (onlineCount > 0 || onlineText.isNotBlank()) {
            append("   ")
            appendInlineContent("users", "[在看]")
            append("\u00A0")
            append("${onlineText.ifBlank { formatCount(onlineCount) }}人")
        }
    }

    val iconPlaceholder = Placeholder(
        width = 13.sp,
        height = 13.sp,
        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
    )
    val inlineContent = mapOf(
        "play" to InlineTextContent(iconPlaceholder) {
            Box(Modifier.fillMaxSize().offset(y = (-0.8).dp), contentAlignment = Alignment.Center) {
                slots.metric(true, colors.onBackgroundVariant, 13.dp)
            }
        },
        "danmaku" to InlineTextContent(iconPlaceholder) {
            Box(Modifier.fillMaxSize().offset(y = (-0.8).dp), contentAlignment = Alignment.Center) {
                slots.metric(false, colors.onBackgroundVariant, 13.dp)
            }
        },
        "users" to InlineTextContent(iconPlaceholder) {
            Box(Modifier.fillMaxSize().offset(y = (-0.8).dp), contentAlignment = Alignment.Center) {
                AppGlyph(teakIcons.drawables.Users, colors.onBackgroundVariant, size = 13.dp)
            }
        },
    )

    Text(
        text = text,
        inlineContent = inlineContent,
        color = colors.onBackgroundVariant,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    )
}

@Composable
internal fun VideoStatisticsLine(
    views: Long, danmaku: Long, pubdate: Long, tint: Color, modifier: Modifier = Modifier,
    online: String? = null, maxLines: Int = Int.MAX_VALUE, metric: @Composable (Boolean) -> Unit,
) {
    val iconSize = with(androidx.compose.ui.platform.LocalDensity.current) { 13.dp.toSp() }
    val placeholder = androidx.compose.ui.text.Placeholder(
        iconSize, iconSize, androidx.compose.ui.text.PlaceholderVerticalAlign.TextCenter,
    )
    val inlineContent = mapOf(
        "play" to androidx.compose.foundation.text.InlineTextContent(placeholder) {
            metric(true)
        },
        "danmaku" to androidx.compose.foundation.text.InlineTextContent(placeholder) {
            metric(false)
        },
        "online" to androidx.compose.foundation.text.InlineTextContent(placeholder) {
            AppGlyph(teakIcons.drawables.Users, tint, size = 13.dp)
        },
    )
    val text = androidx.compose.ui.text.buildAnnotatedString {
        appendInlineContent("play", "播放")
        append("\u00a0" + formatCount(views))
        append("   ")
        appendInlineContent("danmaku", "弹幕")
        append("\u00a0" + formatCount(danmaku))
        pubdate.takeIf { it > 0 }?.let { append("   " + formatDateTime(it)) }
        if (online != null) {
            append("   ")
            appendInlineContent("online", "在看")
            append("\u00a0" + online)
        }
    }
    Text(text = text, inlineContent = inlineContent, color = tint,
        modifier = modifier, fontSize = 12.sp, lineHeight = 18.sp, maxLines = maxLines,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
}