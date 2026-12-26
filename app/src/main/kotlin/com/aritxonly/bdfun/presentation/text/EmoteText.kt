package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.openInAppWebPage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.InlineTextContent
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.aritxonly.bdfun.core.application.*

@Composable
internal fun EmoteText(content: EmoteTextContent, style: EmoteTextStyle, modifier: Modifier = Modifier,
    decorations: EmoteTextDecorations = EmoteTextDecorations(), onMentionClick: ((Long) -> Unit)? = null,
    /** 评论里的 `13:10` 这类时间点：仅播放器页面提供，点了跳转到对应进度。 */
    onSeek: ((Int) -> Unit)? = null,
    onTextLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit = {}) {
    val dependencies = LocalRichTextDependencies.current
    // 动态和独立评论页也会直接渲染正文，不应依赖先打开播放器或表情面板。
    androidx.compose.runtime.LaunchedEffect(dependencies.emotes) { dependencies.emotes.ensure() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val linkColor = MiuixTheme.colorScheme.primary
    val text = content.text
    val videoTokens = remember(text) { videoTextTokens(text) }
    val biliTitles = rememberBiliLinkTitles(videoTokens)
    val map = remember(dependencies.emotes.byText, content.extraEmotes) {
        if (content.extraEmotes.isEmpty()) dependencies.emotes.byText else dependencies.emotes.byText + content.extraEmotes
    }
    val analysis = remember(text, map, content.feedTopics, content.mentions, onMentionClick != null, onSeek != null) {
        analyzeRichText(text, map, content.mentions, onMentionClick != null,
            timestampClick = onSeek != null, videoTokens = videoTokens, feedTopics = content.feedTopics)
    }
    if (analysis.plainText(decorations.endGap != androidx.compose.ui.unit.TextUnit.Unspecified || decorations.trailingContent != null || decorations.onPrefixClick != null)) {
        PlainEmoteText(text, style, modifier, decorations.overflow, onTextLayout)
        return
    }
    val trailing = androidx.compose.runtime.rememberUpdatedState(decorations.trailingContent)
    val stableDecorations = if (decorations.trailingContent == null) decorations else
        decorations.copy(trailingContent = { trailing.value?.invoke() })
    val runtime = RichTextRenderContext(content, style, stableDecorations,
        RichTextActions({ dependencies.openVideo(context, it) }, { openInAppWebPage(context, it) }, onMentionClick, onSeek) {
            dependencies.openTopic(context, it)
        },
        linkColor, biliTitles, analysis)
    val (annotated, inline) = remember(map, text, style, decorations.endGap, content.prefix, style.prefixColor, style.prefixWeight,
        decorations.prefixBadge != null, decorations.prefixColon, decorations.onPrefixClick != null, style.fontSize, decorations.trailingContent != null,
        content.feedTopics, analysis.mentionList, style.mentionColor, style.replyTargetMentionColor, style.vipMentionColor,
        content.vipMentions, onMentionClick != null, analysis.hasUrl, linkColor, biliTitles, onSeek != null) {
        val items = mutableMapOf<String, InlineTextContent>()
        buildRichText(runtime, items) to items
    }
    if (decorations.trailingContent != null && style.maxLines == 2) {
        ReplyPreviewLayout(annotated, inline, style, modifier, onTextLayout)
    } else {
        AnnotatedEmoteText(annotated, inline, style, modifier, decorations.overflow, onTextLayout)
    }
}
