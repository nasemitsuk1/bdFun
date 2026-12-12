package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.PortraitFeedRepository
import com.aritxonly.bdfun.core.model.video.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class PortraitFeedStateHolder(private val repository: PortraitFeedRepository) {
    private val mutable = MutableStateFlow<List<VideoItem>>(emptyList())
    val items = mutable.asStateFlow()
    private var cursor = 0L

    suspend fun append(): Boolean {
        repeat(2) {
            val response = repository.load(cursor) as? Outcome.Success ?: return false
            val batch = response.value
            val previous = cursor
            cursor = batch.cursor
            val seen = mutable.value.mapTo(hashSetOf()) { it.bvid }
            val fresh = batch.items.filter { seen.add(it.bvid) }
            if (fresh.isNotEmpty()) {
                mutable.value = mutable.value + fresh
                return true
            }
            if (previous == cursor) return false
        }
        return false
    }

    fun start(video: VideoItem) {
        mutable.value = listOf(video)
        cursor = 0
    }
}
