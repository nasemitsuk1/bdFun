package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.design.textFoldProgress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.design.reuseMediaCardLayer
import com.aritxonly.teakui.icons.AppGlyph
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Error

data class VideoMetadataContent(
    val detail: VideoDetail?, val video: VideoItem, val metaReady: Boolean,
    val upFollowers: Long, val upVideos: Long, val onlineCount: Long, val onlineText: String,
    val tags: List<com.aritxonly.bdfun.core.model.video.VideoTag> = emptyList(),
)
class VideoMetadataActions(
    val toggleFollow: () -> Unit, val toggleLike: () -> Unit, val toggleDislike: () -> Unit,
    val giveCoin: () -> Unit, val toggleFavorite: () -> Unit, val shareVideo: () -> Unit,
    val tripleAction: (onResult: (Boolean) -> Unit) -> Unit, val onOpenSpace: () -> Unit,
    val toggleMemberFollow: (Long) -> Unit = {},
)
class VideoDescriptionStateHolder {
    var expanded by mutableStateOf(false)
    var expandable by mutableStateOf(false)
    var travelDp by mutableStateOf(0f)
    var progress by mutableStateOf(0f)
    private var lastToggleAt = 0L

    /**
     * 点击层和正文的兜底 clickable 可能同时收到同一次抬手；250ms 内只接受一次，
     * 否则会“展开后立刻收起”，表现成点了没反应。
     */
    fun toggle() {
        val now = System.currentTimeMillis()
        if (now - lastToggleAt < 250L) return
        lastToggleAt = now
        if (expandable) expanded = !expanded
    }

    fun reset() { expanded = false; expandable = false; lastToggleAt = 0L }
}

@Composable
fun VideoMetadataSection(
    content: VideoMetadataContent,
    interaction: com.aritxonly.bdfun.feature.video.application.VideoInteractionState,
    description: VideoDescriptionStateHolder, actions: VideoMetadataActions,
    appearance: VideoMetadataAppearance, slots: VideoMetadataSlots,
) {
    // 加载中：图标放在「播放器下方」靠上的位置，而不是剩余区域的几何中点（那样会显得偏低）。
    if (!content.metaReady) {
        val window = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
        val density = androidx.compose.ui.platform.LocalDensity.current
        val screenHeight = with(density) { window.height.toDp() }
        val screenWidth = with(density) { window.width.toDp() }
        val statusTop = androidx.compose.foundation.layout.WindowInsets.statusBars
            .asPaddingValues().calculateTopPadding()
        // 竖屏播放器按 16:9 占满宽度，播放器底边以下的可见区域就是剩余高度。
        val playerBottom = statusTop + screenWidth * 9f / 16f
        // 目标：图标落在约 45% 屏高处，既在播放器下方，也不至于低到接近评论条。
        val areaHeight = (screenHeight * 0.9f - playerBottom * 2f)
            .coerceAtLeast(160.dp)
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().height(areaHeight),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            com.aritxonly.teakui.chrome.TeakLoadingIndicator(label = "正在加载…")
        }
        return
    }
    Column(
        modifier = Modifier
            // 元信息文字密集，滚动到标签栏玻璃下面时复用整块合成结果。
            .reuseMediaCardLayer(maxPixels = 1_500_000f)
            .padding(top = 10.dp),
    ) {
        val jointSubmission = hasJointSubmission(content.detail?.staff)
        if (jointSubmission) {
            VideoMetadataMembers(content, interaction, actions, appearance, slots)
            Spacer(Modifier.height(10.dp))
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            if (!jointSubmission) {
                VideoMetadataAuthor(content, interaction, actions, appearance, slots)
                Spacer(Modifier.height(10.dp))
            }
            VideoMetadataTitle(content, slots)
            Spacer(Modifier.height(4.dp))
            VideoMetadataStatistics(content, slots)
        }
        val descText = content.detail?.desc?.takeIf { it.isNotBlank() }
        val descProgress = description.progress
        Spacer(Modifier.height(2.dp))
        VideoMetadataIdentifier(content, description, descProgress, slots)
        VideoMetadataDescription(descText, description, slots, content.tags, content.detail?.descriptionMentions.orEmpty())
        Spacer(Modifier.height(actionTopGap))
        Column(Modifier.descriptionWave(1).padding(horizontal = 16.dp)) {
            VideoMetadataInteractions(interaction, actions, appearance, slots)
        }
    }
}

private val actionTopGap = 8.dp
// 36dp 点击区域内的图标高约 28dp，数字下方补齐图标顶部的留白。
internal val videoSectionGap = actionTopGap + 4.dp

/** 内容声明/风险提示：挂在 BV 号右侧，文案由接口 argue_info 下发（AI 生成、危险行为、医学免责、个人观点等），有说明链接时整块可点。 */
@Composable
internal fun VideoContentDeclaration(detail: VideoDetail?, modifier: Modifier = Modifier) {
    val declaration = detail?.takeIf { it.argueMsg.isNotBlank() } ?: return
    val uriHandler = LocalUriHandler.current
    val link = declaration.argueLink.takeIf {
        it.startsWith("https://") || it.startsWith("http://")
    }
    val tint = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackgroundVariant
    Row(
        modifier = modifier.then(
            if (link != null) {
                Modifier.clickable(
                    interactionSource = null, indication = null,
                ) { runCatching { uriHandler.openUri(link) } }
            } else {
                Modifier
            },
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppGlyph(
            icon = MiuixIcons.Glass.Regular.Error,
            tint = tint,
            size = 14.dp,
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = declaration.argueMsg,
            color = tint,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
