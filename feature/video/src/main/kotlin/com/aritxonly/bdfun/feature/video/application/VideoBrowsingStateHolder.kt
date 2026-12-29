package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.model.video.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VideoReturnAnchor(
    val sourceKey: String,
    val left: Int, val top: Int, val right: Int, val bottom: Int,
    val rotation: Int, val windowWidth: Int, val windowHeight: Int,
    val firstItem: Int, val itemOffset: Int,
)

data class VideoVisit(
    val video: VideoItem, val forceAutoPlay: Boolean,
    val returnAnchor: VideoReturnAnchor? = null,
) {
    val key get() = video.bvid.ifBlank { "av${video.aid}" }
}

data class VideoBrowsingState(
    val switched: Boolean = false,
    val backStack: List<VideoVisit> = emptyList(),
    val restoredAnchor: VideoReturnAnchor? = null,
) {
    val current get() = backStack.lastOrNull()
}

/** 只保留实际返回路径。手动打开压栈，联播或竖屏滑动只替换当前层。 */
class VideoBrowsingStateHolder {
    private val mutableState = MutableStateFlow(VideoBrowsingState())
    val state = mutableState.asStateFlow()

    fun start(video: VideoItem) {
        if (mutableState.value.current == null) open(video)
    }

    fun open(video: VideoItem, forceAutoPlay: Boolean = false): Boolean {
        mutableState.value = snapshotAfterOpen(video, forceAutoPlay) ?: return false
        return true
    }

    fun replaceCurrent(video: VideoItem) {
        val current = mutableState.value
        val next = snapshotAfterOpen(video, forceAutoPlay = true) ?: return
        val visit = next.current ?: return
        mutableState.value = next.copy(
            backStack = current.backStack.dropLast(1) + visit.copy(returnAnchor = current.current?.returnAnchor),
        )
    }

    fun snapshotAfterOpen(
        video: VideoItem, forceAutoPlay: Boolean = false, returnAnchor: VideoReturnAnchor? = null,
    ): VideoBrowsingState? {
        val current = mutableState.value
        if (video.bvid.isBlank() && video.aid <= 0L) return null
        val visit = VideoVisit(video, forceAutoPlay, returnAnchor)
        if (visit.key == current.current?.key) return null
        return VideoBrowsingState(
            switched = current.current != null,
            backStack = current.backStack + visit,
        )
    }

    fun restore(snapshot: VideoBrowsingState) {
        mutableState.value = snapshot
    }

    fun clear() {
        mutableState.value = VideoBrowsingState()
    }

    fun goBack(): Boolean {
        mutableState.value = snapshotAfterBack() ?: return false
        return true
    }

    fun snapshotAfterBack(): VideoBrowsingState? {
        val current = mutableState.value
        if (current.backStack.size < 2) return null
        val previous = current.backStack.dropLast(1)
        val anchor = current.current?.returnAnchor?.takeIf { it.sourceKey == previous.last().key }
        return current.copy(backStack = previous, restoredAnchor = anchor)
    }
}
