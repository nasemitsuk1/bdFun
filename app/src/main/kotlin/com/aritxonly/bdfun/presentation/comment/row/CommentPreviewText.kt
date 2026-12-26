package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.navigateToSpace
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.comment.CommentItem
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ReplyMentionPrefix = Regex("^回复\\s*@")

private data class PreviewMessage(val text: String, val replyPrefix: Boolean)

/** B 站给楼中楼回复自动拼「 回复 @某人 :」，折叠预览里读成一句话「某某 回复 @某人：…」。 */
private fun previewMessage(raw: String): PreviewMessage {
    val trimmed = raw.trimStart()
    val replyPrefix = trimmed.startsWith("回复 @") || trimmed.startsWith("回复@")
    return PreviewMessage(
        text = if (replyPrefix) " " + trimmed.replaceFirst(ReplyMentionPrefix, "回复 @") else raw,
        replyPrefix = replyPrefix,
    )
}

@Composable
internal fun androidx.compose.foundation.layout.RowScope.CommentPreviewText(
    reply: CommentItem, liked: Boolean, likeCount: Int, actions: CommentPreviewActions,
) {
    val colors = MiuixTheme.colorScheme
    val preview = remember(reply.message) { previewMessage(reply.message) }
    val replyPrefix = preview.replyPrefix
    val trailingWidth = if (likeCount > 0) 56.sp else 26.sp
    PreviewRichText(reply, preview.text, replyPrefix, liked, likeCount, trailingWidth, colors, actions)
}

@Composable
private fun PreviewRichText(
    reply: CommentItem, message: String, replyPrefix: Boolean, liked: Boolean, likeCount: Int,
    trailingWidth: TextUnit, colors: Colors, actions: CommentPreviewActions,
) {
    val context = LocalContext.current
    val touchConfig = androidx.compose.ui.platform.LocalViewConfiguration.current
    EmoteText(
        content = EmoteTextContent(
            text = message,
            prefix = reply.uname,
            extraEmotes = reply.emotes,
            mentions = remember(reply.mentions) { reply.mentions.associate { it.name to it.mid } },
            // 被 @ 的人是大会员时，引用目标用主题色（和大会员名字一致），不要灰/黑。
            vipMentions = remember(reply.mentions) { reply.mentions.filter { it.isVip }.map { it.name }.toSet() },
        ),
        style = EmoteTextStyle(
            color = colors.onBackground,
            maxLines = 2,
            // 折叠回复的用户名：大会员保持主题色，普通用户和主评论区用户名同一个灰色。
            prefixColor = if (reply.isVip) colors.primary else colors.onBackgroundVariant,
            fontSize = CommentTypography.previewBodySize,
            lineHeight = CommentTypography.previewLineHeight,
            prefixFontSize = CommentTypography.previewNameSize,
            fontWeight = FontWeight.Normal,
            // 评论区不再用「我的」页那支蓝：普通 @ 跟随用户名灰，大会员 @ 用主题色。
            mentionColor = colors.onBackgroundVariant,
            // 只有正文确实是「 回复 @某人 :」时，开头的 @ 才是引用目标；直接回复楼主的正文不算。
            replyTargetMentionColor = if (replyPrefix) colors.onBackgroundVariant else null,
            vipMentionColor = colors.primary,
            trailingWidth = trailingWidth,
        ),
        modifier = Modifier.fillMaxWidth(),
        decorations = EmoteTextDecorations(
            prefixColon = !replyPrefix,
            prefixBadge = if (reply.isUp) {
                { UpBadge() }
            } else {
                null
            },
            // 点赞仍然跟在最后一个字后面；富文本测量会保证它落在第二行里。
            trailingContent = {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalViewConfiguration provides touchConfig,
                ) { CommentPreviewLike(liked, likeCount) { actions.onPreviewLike(reply) } }
            },
            // 折叠预览里作者名也是入口：点名字直接进主页，和主评论行一致。
            onPrefixClick = if (reply.mid > 0L) {
                { navigateToSpace(context, reply.mid) }
            } else {
                null
            },
        ),
        onMentionClick = { mid ->
            if (mid > 0L) {
                navigateToSpace(context, mid)
            }
        },
        onSeek = actions.onSeek,
    )
}
