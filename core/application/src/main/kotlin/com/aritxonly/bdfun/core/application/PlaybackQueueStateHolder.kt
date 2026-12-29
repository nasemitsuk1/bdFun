package com.aritxonly.bdfun.core.application

import com.aritxonly.bdfun.core.model.video.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackQueueState(
    val items: List<VideoItem> = emptyList(),
    val index: Int = -1,
    /**
     * 非空表示这批视频需要在本地被当成一个合集：例如从稍后再看进入时，
     * 视频页会用它生成合成合集，选集/连播都走合集系统。
     */
    val collectionTitle: String = "",
    val autoContinue: Boolean = true,
    val loadingMore: Boolean = false,
    /** 仅在当前队列内生效，打开新来源时恢复默认优先级。 */
    val preferVideoCollection: Boolean = false,
) {
    val canContinueSource get() = !preferVideoCollection && autoContinue && index in items.indices
    val hasSourceNext get() = canContinueSource && index < items.lastIndex
}

/** 收藏/历史/稍后再看的队列由进程容器持有，顺序与旧连播规则一致。 */
class PlaybackQueueStateHolder {
    private val mutableState = MutableStateFlow(PlaybackQueueState())
    private var generation = 0L
    val state = mutableState.asStateFlow()
    fun set(list: List<VideoItem>, bvid: String, collectionTitle: String = "") =
        set(list, bvid, collectionTitle, true)
    @Synchronized fun set(list: List<VideoItem>, bvid: String, collectionTitle: String, autoContinue: Boolean) {
        generation++
        val snapshot = list.toList()
        mutableState.value = PlaybackQueueState(snapshot, snapshot.indexOfFirst { it.bvid == bvid }, collectionTitle, autoContinue)
    }
    @Synchronized fun generation(): Long = generation
    @Synchronized fun setLoadingMore(generation: Long, loading: Boolean) {
        if (this.generation == generation) mutableState.value = state.value.copy(loadingMore = loading)
    }
    @Synchronized fun replaceItems(generation: Long, items: List<VideoItem>): Boolean {
        if (this.generation != generation) return false
        val current = state.value
        val bvid = current.items.getOrNull(current.index)?.bvid ?: return false
        val index = items.indexOfFirst { it.bvid == bvid }
        if (index < 0) return false
        mutableState.value = current.copy(items = items.toList(), index = index)
        return true
    }
    fun contains(bvid: String): Boolean = state.value.items.any { it.bvid == bvid }
    @Synchronized fun select(bvid: String) {
        val current = state.value
        val index = current.items.indexOfFirst { it.bvid == bvid }
        if (index >= 0) mutableState.value = current.copy(index = index)
    }
    @Synchronized fun chooseVideoCollection() {
        val current = state.value
        if (current.index in current.items.indices) mutableState.value = current.copy(preferVideoCollection = true)
    }

    @Synchronized fun chooseSource(bvid: String) {
        val current = state.value
        val index = current.items.indexOfFirst { it.bvid == bvid }
        if (index >= 0) mutableState.value = current.copy(index = index, preferVideoCollection = false)
    }

    fun hasNext(): Boolean = state.value.hasSourceNext
    @Synchronized fun next(): VideoItem? {
        val before = state.value
        if (!before.hasSourceNext) return null
        val next = before.copy(index = before.index + 1)
        mutableState.value = next
        return next.items[next.index]
    }
    @Synchronized fun clear() { generation++; mutableState.value = PlaybackQueueState() }
}
