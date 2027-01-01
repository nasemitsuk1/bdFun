package com.aritxonly.bdfun.core.application

import com.aritxonly.bdfun.core.domain.PlaybackCollectionSource
import com.aritxonly.bdfun.core.domain.supportsAutoContinue
import com.aritxonly.bdfun.core.model.video.VideoItem

/** 各页面打开视频前统一准备来源上下文，避免 UI 各自复制历史记录的清理规则。 */
fun PlaybackQueueStateHolder.prepareEntry(
    source: PlaybackCollectionSource,
    items: List<VideoItem>,
    bvid: String,
    title: String,
    localCollection: LocalVideoCollectionStateHolder,
    autoContinue: Boolean = true,
) {
    if (!source.supportsAutoContinue()) {
        clear()
        localCollection.clear()
        return
    }
    set(items, bvid, title, autoContinue)
    if (title.isNotEmpty()) localCollection.set(bvid, items, title)
}
