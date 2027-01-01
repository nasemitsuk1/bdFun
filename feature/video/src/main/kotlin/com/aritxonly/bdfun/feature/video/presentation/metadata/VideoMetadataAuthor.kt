package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.bdfun.core.common.formatCount

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.teakui.icons.AppGlyph
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle

@Composable
internal fun VideoMetadataAuthor(
    content: VideoMetadataContent,
    interaction: com.aritxonly.bdfun.feature.video.application.VideoInteractionState,
    actions: VideoMetadataActions,
    appearance: VideoMetadataAppearance,
    slots: VideoMetadataSlots,
) {
    val colors = MiuixTheme.colorScheme
    VideoAuthorRow(
        identity = VideoAuthorIdentity(
            content.detail?.ownerName ?: content.video.ownerName,
            content.detail?.ownerFace ?: content.video.ownerFace,
            videoAuthorSummary(content.upFollowers, content.upVideos, content.detail),
            interaction.followed, content.upFollowers, content.upVideos, interaction.mutual,
            mid = content.detail?.ownerMid?.takeIf { it > 0L } ?: content.video.ownerMid,
        ),
        palette = VideoAuthorPalette(
            membershipNameColor(content.detail?.ownerMid?.takeIf { it > 0L } ?: content.video.ownerMid, colors.onBackground),
            colors.onBackgroundVariant,
            colors.surfaceContainerHigh, appearance.accentColor),
        avatar = slots.avatar,
        onOpenSpace = actions.onOpenSpace,
        onFollow = actions.toggleFollow,
    )
}

internal fun videoAuthorSummary(followers: Long, videos: Long, detail: VideoDetail?): String = when {
    followers > 0L || videos > 0L -> "粉丝 ${formatCount(followers)} · 视频 ${formatCount(videos)}"
    else -> detail?.ownerSign.orEmpty().ifBlank { detail?.tname.orEmpty().ifEmpty { "UP 主" } }
}

internal data class VideoAuthorIdentity(
    val name: String,
    val face: String,
    val summary: String,
    val followed: Boolean,
    val followers: Long = 0,
    val videos: Long = 0,
    val mutual: Boolean = false,
    val mid: Long = 0L,
)
internal data class VideoAuthorPalette(val text: Color, val secondary: Color, val surface: Color, val accent: Color)

@Composable
internal fun VideoAuthorRow(
    identity: VideoAuthorIdentity,
    palette: VideoAuthorPalette,
    avatar: @Composable (String, Modifier) -> Unit,
    onOpenSpace: () -> Unit,
    onFollow: () -> Unit,
    compact: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // 整块「头像 + 昵称 + 粉丝信息」都是进入 UP 主空间的热区，不再只有头像能点。
        Row(
            modifier = Modifier
                .weight(1f, fill = !compact)
                .clickable(
                    interactionSource = null,
                    indication = null,
                ) {
                    onOpenSpace()
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            avatar(identity.face, Modifier.size(40.dp).clip(CircleShape).background(palette.surface))
            Spacer(Modifier.width(10.dp))
            val noPad = PlatformTextStyle(includeFontPadding = false)
            Column(
                modifier = Modifier.weight(1f, fill = !compact),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text = identity.name,
                        color = palette.text,
                        style = LocalTextStyle.current.merge(
                            TextStyle(
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                platformStyle = noPad,
                            ),
                        ),
                        maxLines = if (compact) 1 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = identity.summary,
                    color = palette.secondary,
                    style = LocalTextStyle.current.merge(
                        TextStyle(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            platformStyle = noPad,
                        ),
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        VideoAuthorFollowButton(identity.followed, identity.mutual, identity.mid, palette, onFollow)
    }
}

@Composable
private fun VideoAuthorFollowButton(
    followed: Boolean,
    mutual: Boolean,
    mid: Long,
    palette: VideoAuthorPalette,
    onFollow: () -> Unit,
) {
    val tapFeedback = com.aritxonly.teakui.theme.rememberTeakTapFeedback()
    val click = { tapFeedback(); onFollow() }
    // 保留 custom 收窄胶囊，同时沿用上游长按打开特别关注/分组管理。
    val onLongClick = if (mid > 0) com.aritxonly.bdfun.design.LocalFollowMenu.current?.invoke(mid, followed, click) else null
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .clip(Capsule())
            .background(if (followed) palette.surface else palette.accent)
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onClick = click,
                onLongClick = onLongClick,
                onLongClickLabel = "关注选项",
            )
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        if (!followed) AppGlyph(teakIcons.Add, Color.White, size = 11.dp)
        Text(
            text = when { !followed -> "关注"; mutual -> "已互关"; else -> "已关注" },
            color = if (followed) palette.secondary else Color.White,
            style = LocalTextStyle.current.merge(
                TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Normal,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            ),
        )
    }
}
