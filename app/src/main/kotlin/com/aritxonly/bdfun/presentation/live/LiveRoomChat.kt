package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.aritxonly.teakui.icons.TeakIcons
import com.aritxonly.teakui.icons.lucide.Gem
import com.aritxonly.teakui.icons.AppGlyph
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.aritxonly.bdfun.AppAccent
import com.aritxonly.bdfun.core.model.live.LiveChatKind
import com.aritxonly.bdfun.core.model.live.LiveChatMessage
import com.aritxonly.teakui.chrome.BindTeakPageScrollState
import com.kyant.shapes.Capsule

@Composable
internal fun LiveChatList(
    messages: List<LiveChatMessage>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    bubbles: Boolean = false,
) {
    if (!enabled) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "弹幕已关闭",
                color = Color.White.copy(alpha = 0.35f),
                fontSize = 13.sp,
            )
        }
        return
    }
    val listState = rememberLazyListState()
    var followingLatest by remember { mutableStateOf(true) }
    // 直播间唯一可滚动的就是聊天列表：把它登记给页面壳，状态栏点击才有回顶目标。
    BindTeakPageScrollState(listState)
    LaunchedEffect(listState) {
        var wasScrolling = false
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (wasScrolling && !scrolling) {
                followingLatest = !listState.canScrollForward
            }
            wasScrolling = scrolling
        }
    }
    LaunchedEffect(messages.lastOrNull()?.id, followingLatest) {
        if (messages.isEmpty()) return@LaunchedEffect
        if (followingLatest && !listState.isScrollInProgress) {
            listState.requestScrollToItem(messages.lastIndex)
        }
    }
    LazyColumn(
        state = listState,
        modifier = if (bubbles) modifier.liveListEdges(listState, chat = true) else modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = if (bubbles) 24.dp else 2.dp,
            bottom = if (bubbles) 24.dp else 6.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(5.dp, if (bubbles) Alignment.Bottom else Alignment.Top),
    ) {
        items(messages, key = { it.id }) { message ->
            if (bubbles) {
                Box(Modifier.fillMaxWidth(0.87f)) {
                    Box(Modifier.background(Color(0x85333440), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)) { LiveChatRow(message) }
                }
            } else LiveChatRow(message)
        }
    }
}


@Composable
internal fun LiveChatRow(message: LiveChatMessage) {
    when (message.kind) {
        LiveChatKind.SYSTEM -> LiveSystemText(message)

        LiveChatKind.GIFT -> Text(
            text = buildString {
                append(message.uname)
                append("：")
                append(message.text)
            },
            color = Color(0xFFFFD36B),
            fontSize = 14.4.sp,
        )

        LiveChatKind.SUPER_CHAT -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x33FF6699))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = message.amountText.orEmpty(),
                color = AppAccent,
                fontSize = 13.2.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = message.uname,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.2.sp,
                )
                Text(
                    text = message.text,
                    color = Color.White,
                    fontSize = 14.4.sp,
                )
            }
        }

        LiveChatKind.DANMAKU -> ChatDanmaku(message)
    }
}

@Composable
private fun LiveLevelBadge(level: Int) {
    if (level <= 0) return
    val tint = Color(0xFF94BCFF)
    Row(Modifier.clip(Capsule()).background(tint.copy(alpha = 0.16f))
        .padding(horizontal = 5.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        AppGlyph(TeakIcons.Gem, tint, size = 10.dp)
        Spacer(Modifier.width(2.dp))
        Text(level.toString(), color = tint, fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChatDanmaku(message: LiveChatMessage) {
    val inline = mutableMapOf<String, InlineTextContent>()
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val text = buildAnnotatedString {
        fun badge(key: String, label: String, font: Int, padding: Int, draw: @Composable () -> Unit) {
            val width = measurer.measure(label, TextStyle(fontSize = font.sp, fontWeight = FontWeight.SemiBold)).size.width
            val size = with(density) { (width + padding.dp.toPx()).toSp() }
            inline[key] = InlineTextContent(Placeholder(size, 17.sp, PlaceholderVerticalAlign.TextCenter)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) { draw() }
            }
            appendInlineContent(key, label)
        }
        if (message.wealthLevel > 0) badge("wealth", message.wealthLevel.toString(), 9, 27) {
            LiveLevelBadge(message.wealthLevel)
        }
        message.medalName?.takeIf { it.isNotBlank() }?.let { name ->
            val label = if (message.medalLevel > 0) "$name Lv.${message.medalLevel}" else name
            badge("medal", label, 9, 15) { FansMedal(name, message.medalLevel, message.medalColor) }
        }
        if (message.uname.isNotBlank()) withStyle(SpanStyle(color = Color(0xFFAFE4FF))) {
            append(message.uname + "：")
        }
        fun emote(url: String, token: String, height: Int) {
            val key = "face${inline.size}"
            inline[key] = InlineTextContent(Placeholder(height.sp, height.sp, PlaceholderVerticalAlign.TextCenter)) {
                SubcomposeAsyncImage(model = url, contentDescription = token, modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    error = { Text(token.trim('[', ']'), fontSize = 10.sp, maxLines = 1, color = Color.White) })
            }
            appendInlineContent(key, token.ifBlank { "表情" })
        }
        val direct = message.emoteUrl
        if (direct != null && message.emotes.isEmpty()) emote(direct, message.text, 34)
        else splitByEmotes(message.text, message.emotes.keys).forEach { part ->
            when (part) {
                is ChatSegment.Text -> append(part.value)
                is ChatSegment.Emote -> {
                    val url = message.emotes[part.token]
                    if (url.isNullOrBlank()) append(part.token)
                    else emote(url, part.token, (message.emoteHeights[part.token] ?: 25).coerceIn(25, 36))
                }
            }
        }
    }
    Text(text, inlineContent = inline, fontSize = 14.4.sp, lineHeight = 21.sp, color = Color.White)
}

/** 系统提示：只读、弱化的单行文本。 */
@Composable
private fun LiveSystemText(message: LiveChatMessage) {
    Text(
        text = message.text,
        color = Color.White.copy(alpha = 0.45f),
        fontSize = 14.4.sp,
    )
}

private sealed interface ChatSegment {
    data class Text(val value: String) : ChatSegment
    data class Emote(val token: String) : ChatSegment
}

/** 按表情 token 把文本切开；token 可能是「[笑]」也可能是不带括号的「笑」。 */

private fun splitByEmotes(text: String, tokens: Set<String>): List<ChatSegment> {
    if (tokens.isEmpty()) return listOf(ChatSegment.Text(text))
    val sorted = tokens.filter { it.isNotBlank() }.sortedByDescending { it.length }
    val result = mutableListOf<ChatSegment>()
    var index = 0
    val buffer = StringBuilder()
    while (index < text.length) {
        val match = sorted.firstOrNull { text.startsWith(it, index) }
        if (match != null) {
            if (buffer.isNotEmpty()) {
                result += ChatSegment.Text(buffer.toString())
                buffer.clear()
            }
            result += ChatSegment.Emote(match)
            index += match.length
        } else {
            buffer.append(text[index])
            index++
        }
    }
    if (buffer.isNotEmpty()) result += ChatSegment.Text(buffer.toString())
    return result
}

/* ------------------------------------------------------------------ */
/* 输入条：和视频页同款的胶囊，但用纯色底（本页不用玻璃）                */
/* ------------------------------------------------------------------ */
