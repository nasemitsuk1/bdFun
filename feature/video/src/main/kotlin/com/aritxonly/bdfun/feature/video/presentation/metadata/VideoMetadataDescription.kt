package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.icons.AppGlyph
import com.aritxonly.teakui.theme.LocalTeakContentColors
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoDescriptionMention
import com.aritxonly.bdfun.core.model.video.VideoTag
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun VideoMetadataIdentifier(
    content: VideoMetadataContent, description: VideoDescriptionStateHolder,
    descProgress: Float, slots: VideoMetadataSlots,
) {
    val colors = MiuixTheme.colorScheme
    val tapFeedback = com.aritxonly.teakui.theme.rememberTeakTapFeedback()
    val detail = content.detail
    val video = content.video
    val bvid = detail?.bvid?.takeIf { it.isNotBlank() } ?: video.bvid
    Row(
        modifier = Modifier.fillMaxWidth()
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onClick = { if (description.expandable) { tapFeedback(); description.toggle() } },
                onLongClickLabel = "复制 BV 号",
                onLongClick = if (bvid.isNotBlank()) ({ slots.copyText(bvid) }) else null,
            )
            .padding(start = 17.dp, end = 16.dp)
            .heightIn(min = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = bvid, color = colors.onBackgroundVariant, fontSize = 12.sp)
        if (detail != null && detail.argueMsg.isNotBlank()) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                VideoContentDeclaration(detail)
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (description.expandable) {
            Box(
                modifier = Modifier.size(width = 34.dp, height = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                VideoDescriptionChevron(colors.onBackgroundVariant) { descProgress }
            }
        }
    }
}

/** 同一枚 Miuix 展开箭头也用于收起图片查看器里的动态信息。 */
@Composable
fun VideoDescriptionChevron(tint: Color, progress: () -> Float) {
    AppGlyph(
        teakIcons.ChevronForward,
        tint = tint,
        modifier = Modifier.graphicsLayer { rotationZ = 90f + 180f * progress() },
        size = 15.dp,
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun VideoMetadataDescription(
    descText: String?, description: VideoDescriptionStateHolder, slots: VideoMetadataSlots,
    tags: List<VideoTag> = emptyList(),
    mentions: List<VideoDescriptionMention> = emptyList(),
) {
    val colors = MiuixTheme.colorScheme
    val tapFeedback = com.aritxonly.teakui.theme.rememberTeakTapFeedback()
    val descriptionTags = tags.filterNot { it.type == "topic" }
    var selecting by remember(descText) { mutableStateOf(false) }
    if (descriptionTags.isNotEmpty()) {
        // 有标签时必须有展开入口，即使简介本身只有一行、甚至没有简介。
        androidx.compose.runtime.LaunchedEffect(descriptionTags.size) { description.expandable = true }
    }
    if (selecting && descText != null) {
        Spacer(Modifier.height(2.dp))
        androidx.activity.compose.BackHandler { selecting = false }
        androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp)) {
            DescriptionSelectionText(descText, colors.onBackgroundVariant, Modifier.fillMaxWidth().padding(start = 1.dp)) {
                selecting = false
            }
            if (descriptionTags.isNotEmpty()) VideoTagFlow(descriptionTags, slots.onSearchTag)
        }
        return
    }
    if (descText != null || descriptionTags.isNotEmpty()) {
        Spacer(Modifier.height(2.dp))
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxWidth()
                .combinedClickable(
                    interactionSource = null,
                    indication = null,
                    onClick = { if (description.expandable) { tapFeedback(); description.toggle() } },
                    onLongClick = if (descText == null) null else ({
                        description.expanded = true
                        selecting = true
                    }),
                )
                .padding(horizontal = 16.dp),
        ) {
            // 标签作为简介的尾部内容传进去，和正文共用同一条高度动画。
            // 收起时一起裁掉，展开时一起长出来，不会再单独 fade/撑开一次。
            CollapsibleDescription(
                text = descText,
                expanded = description.expanded,
                color = colors.onBackgroundVariant,
                motion = description,
                onExpandableChange = { description.expandable = true },
                modifier = Modifier.fillMaxWidth().padding(start = 1.dp),
                slots = slots,
                mentions = mentions,
                trailing = if (descriptionTags.isNotEmpty()) {
                    { VideoTagFlow(descriptionTags, slots.onSearchTag, description.expanded) }
                } else null,
            )
        }
    }
}

/** 视频标签：32dp 高灰色胶囊，和简介正文同属一个展开块。 */
@Composable
private fun VideoTagFlow(tags: List<VideoTag>, onSearch: (String) -> Unit, expanded: Boolean = true) {
    val colors = MiuixTheme.colorScheme
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            val keyword = (if (tag.type == "bgm") tag.name.removePrefix("发现") else tag.name).trim()
            val label = when (tag.type) {
                "bgm" -> "♫ $keyword"
                "topic" -> "#$keyword"
                else -> keyword
            }
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(Capsule())
                    .background(colors.surfaceContainerHigh)
                    // 收起时标签仍参与测量，不能截获下方操作栏的点击。
                    .then(if (expanded && keyword.isNotEmpty()) Modifier.clickable { onSearch(keyword) } else Modifier)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = colors.onBackgroundVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 番剧/影视内容类型标签；普通稿件不会有这些分区名。 */
private val pgcTypeLabels = setOf("番剧", "电影", "纪录片", "国创", "电视剧", "综艺")

@Composable
internal fun VideoMetadataCategory(content: VideoMetadataContent) {
    val colors = MiuixTheme.colorScheme
    val detail = content.detail
    // 番剧/影视的 tname 就是内容类型（"番剧"/"电影"……），这不是分区，
    // 挂在简介下面只会多一个看不懂的小标签，所以这些内容不显示。
    val showTname = detail?.tname !in pgcTypeLabels && !detail?.tname.isNullOrBlank()
    // 标签和直播分区/搜索历史同一套灰色胶囊：32dp 高、全圆角、16dp 横向内边距。
    val tags = content.tags.map { tag ->
        when (tag.type) {
            "bgm" -> "♫ ${tag.name.removePrefix("发现")}"
            "topic" -> "#${tag.name}"
            else -> tag.name
        }
    }.ifEmpty { if (showTname) listOf(detail?.tname.orEmpty()) else emptyList() }
    if (tags.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { label ->
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(Capsule())
                    .background(colors.surfaceContainerHigh)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = colors.onBackgroundVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
