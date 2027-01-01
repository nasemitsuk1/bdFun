package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoDetail
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.video.VideoPage

class VideoTailContent(
    val related: List<VideoItem>,
    val music: List<com.aritxonly.bdfun.core.model.video.VideoMusic>,
    val topics: List<com.aritxonly.bdfun.core.model.video.VideoTag> = emptyList(),
    val onTopic: (String) -> Unit = {},
)

fun androidx.compose.foundation.lazy.LazyListScope.videoDetailTail(
    detail: VideoDetail?, metaReady: Boolean, currentCid: Long, error: String?, tailContent: VideoTailContent,
    textColor: Color,
    onPage: (VideoPage) -> Unit, onRelated: (VideoItem) -> Unit, slots: VideoDetailTailSlots,
    maxSheetHeight: androidx.compose.ui.unit.Dp,
    subscription: VideoCollectionSubscription? = null,
    onCollectionPage: (VideoPage) -> Unit = onPage,
) {
    val related = tailContent.related
    val music = tailContent.music
    val topics = tailContent.topics.filter { it.type == "topic" && it.name.isNotBlank() }
    videoDetailPages(detail, metaReady, currentCid, onPage, slots, maxSheetHeight)
    videoDetailCollection(detail, metaReady, currentCid, onCollectionPage, slots, maxSheetHeight, subscription)
    if (metaReady && (music.isNotEmpty() || topics.isNotEmpty())) item(key = "video_music") {
        VideoMusicCapsules(music, topics, slots, tailContent.onTopic)
    }
    if (error != null) {
        item(key = "error") {
            Text(
                text = error,
                modifier = Modifier.padding(16.dp),
                color = textColor,
                fontSize = 13.sp,
            )
        }
    }

    videoDetailRelated(related, metaReady, onRelated, slots)
}
