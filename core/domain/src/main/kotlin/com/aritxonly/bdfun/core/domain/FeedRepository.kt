package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.feed.FeedPage

data class PortraitBatch(val items: List<VideoItem>, val cursor: Long)

fun interface PortraitFeedRepository {
    suspend fun load(cursor: Long): Outcome<PortraitBatch>
}

interface FeedRepository {
    suspend fun recommend(page: Int): Outcome<List<VideoItem>>
    suspend fun dynamics(offset: String): Outcome<FeedPage>
}
