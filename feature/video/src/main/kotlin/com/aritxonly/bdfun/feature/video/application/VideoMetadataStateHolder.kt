package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.video.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VideoMetadataTags(val tags: List<VideoTag> = emptyList(), val music: List<VideoMusic> = emptyList())

data class VideoMetadataState(
    val followers: Long = 0, val videos: Long = 0,
    val onlineCount: Long = 0, val onlineText: String = "",
    val subtitles: List<SubtitleTrack> = emptyList(), val selectedSubtitle: SubtitleTrack? = null,
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val subtitleLoading: Boolean = false, val subtitleError: String? = null,
    val tagData: VideoMetadataTags = VideoMetadataTags(),
    val chapterCid: Long = 0, val chapters: List<VideoChapter> = emptyList(),
) {
    val tags get() = tagData.tags
    val music get() = tagData.music
}

class VideoMetadataStateHolder(private val repository: VideoMetadataRepository) {
    private val mutableState = MutableStateFlow(VideoMetadataState())
    val state = mutableState.asStateFlow()
    private var authorRevision = 0L
    private var pageRevision = 0L
    private var subtitlePage: SubtitlePage? = null
    private var subtitleRevision = 0L
    private val subtitleCache = mutableMapOf<String, List<SubtitleCue>>()
    private var onlineRevision = 0L
    private var tagsRevision = 0L
    private var musicRevision = 0L

    suspend fun loadAuthor(
        mid: Long,
        loggedIn: Boolean,
        fallbackFollowed: Boolean,
        staffMids: List<Long> = emptyList(),
        onRelation: (Boolean, Boolean) -> Unit,
    ): Map<Long, AuthorRelation> {
        val version = ++authorRevision
        val relation = if (loggedIn) repository.relation(mid).valueOr(null) else null
        if (version != authorRevision) return emptyMap()
        val mutual = relation == 4 || relation == 6
        onRelation(if (relation != null) relation == 2 || mutual else fallbackFollowed, mutual)
        val followers = repository.followers(mid).valueOr(0L)
        val videos = repository.videoCount(mid).valueOr(0L)
        if (version == authorRevision) mutableState.update { it.copy(followers = followers, videos = videos) }
        val otherMids = staffMids.distinct().filter { it > 0 && it != mid }
        if (!loggedIn || otherMids.isEmpty() || version != authorRevision) return emptyMap()
        val attributes = repository.relations(otherMids).valueOr(emptyMap())
        if (version != authorRevision) return emptyMap()
        return attributes.mapValues { (_, attribute) ->
            when (attribute) {
                2 -> AuthorRelation(followed = true)
                4, 6 -> AuthorRelation(followed = true, mutual = true)
                else -> AuthorRelation()
            }
        }
    }

    suspend fun loadMusic(aid: Long, cid: Long, enabled: Boolean) {
        val version = ++musicRevision
        mutableState.update { it.copy(tagData = it.tagData.copy(music = emptyList())) }
        if (!enabled || aid <= 0 || cid <= 0) return
        val music = repository.music(aid, cid).valueOr(emptyList())
        if (version == musicRevision) mutableState.update { it.copy(tagData = it.tagData.copy(music = music)) }
    }

    suspend fun loadOnline(aid: Long, cid: Long) {
        val version = ++onlineRevision
        val online = repository.online(aid, cid).valueOr(0L to "")
        if (version == onlineRevision) mutableState.update { it.copy(onlineCount = online.first, onlineText = online.second) }
    }

    /** 视频标签只在换稿件时拉一次；失败保留空列表，不能挡住正文。 */
    suspend fun loadTags(bvid: String) {
        if (bvid.isBlank()) return
        val version = ++tagsRevision
        val tags = repository.tags(bvid).valueOr(emptyList())
        if (version == tagsRevision) mutableState.update { it.copy(tagData = it.tagData.copy(tags = tags)) }
    }

    suspend fun loadSubtitles(detail: VideoDetail, cid: Long) =
        loadSubtitles(SubtitlePage(detail.aid, cid, detail.bvid, detail.seasonId, detail.epId))

    suspend fun loadSubtitles(page: SubtitlePage) = coroutineScope {
        val (aid, cid) = page
        val version = ++pageRevision
        subtitlePage = page
        // 换分 P 时立即清除旧轨道和内容，避免等待网络时显示上一集字幕。
        subtitleRevision++
        subtitleCache.clear()
        mutableState.update { it.copy(chapterCid = cid, chapters = emptyList(), subtitles = emptyList(), selectedSubtitle = null, subtitleCues = emptyList(), subtitleLoading = true, subtitleError = null) }
        try {
            val chapters = async { repository.chapters(aid, cid).valueOr(emptyList()) }
            val result = repository.subtitles(page)
            if (version == pageRevision) {
                subtitleRevision++
                mutableState.update { it.copy(subtitles = result.valueOr(emptyList()), selectedSubtitle = null,
                    subtitleCues = emptyList(), subtitleLoading = false,
                    subtitleError = if (result is Outcome.Failure) "字幕列表加载失败" else null) }
            }
            val loadedChapters = chapters.await()
            if (version == pageRevision) mutableState.update { it.copy(chapterCid = cid, chapters = loadedChapters) }
        } finally {
            if (version == pageRevision) mutableState.update { it.copy(subtitleLoading = false) }
        }
    }

    suspend fun retrySubtitles() {
        subtitlePage?.let { loadSubtitles(it) }
    }

    suspend fun selectSubtitle(track: SubtitleTrack?) {
        val version = ++subtitleRevision
        mutableState.update { it.copy(selectedSubtitle = track, subtitleCues = emptyList(),
            subtitleLoading = track != null, subtitleError = null) }
        if (track == null) return
        try {
            val cached = subtitleCache[track.url]
            val result = if (cached != null) Outcome.Success(cached) else repository.subtitleCues(track.url)
            if (version != subtitleRevision) return
            when (result) {
                is Outcome.Success -> {
                    subtitleCache[track.url] = result.value
                    mutableState.update { it.copy(subtitleCues = result.value, subtitleLoading = false) }
                }
                is Outcome.Failure -> mutableState.update { it.copy(selectedSubtitle = null,
                    subtitleLoading = false, subtitleError = "字幕加载失败，请重试") }
            }
        } finally {
            if (version == subtitleRevision && mutableState.value.subtitleLoading) {
                mutableState.update { it.copy(selectedSubtitle = null, subtitleLoading = false) }
            }
        }
    }

    suspend fun reportDanmaku(report: DanmakuReport): Outcome<Unit> =
        if (report.valid) repository.reportDanmaku(report) else invalidDanmakuAction()

    private val mutableVotes = MutableStateFlow<Map<Pair<Long, Long>, DanmakuVote>>(emptyMap())
    val danmakuVotes = mutableVotes.asStateFlow()
    private val pendingVotes = mutableSetOf<Pair<Long, Long>>()
    private val pendingReads = mutableSetOf<Pair<Long, Long>>()

    suspend fun loadDanmakuVotes(cid: Long, ids: List<Long>) {
        if (cid <= 0) return
        val keys = ids.distinct().filter { it > 0 }.map { cid to it }.filter {
            it !in mutableVotes.value && it !in pendingVotes && pendingReads.add(it)
        }
        if (keys.isEmpty()) return
        try {
            val result = repository.danmakuVotes(cid, keys.map { it.second })
            if (result is Outcome.Success) mutableVotes.update { state ->
                state + result.value.mapKeys { cid to it.key }.filterKeys { it !in state && it !in pendingVotes }
            }
        } finally {
            pendingReads.removeAll(keys.toSet())
        }
    }

    suspend fun likeDanmaku(cid: Long, id: Long): Outcome<Boolean> {
        if (cid <= 0 || id <= 0) return invalidDanmakuAction()
        val key = cid to id
        if (!pendingVotes.add(key)) return invalidDanmakuAction("弹幕点赞正在处理，请稍后再试")
        val before = mutableVotes.value[key]
        val like = before?.liked != true
        var completed = false
        try {
            mutableVotes.update { it + (key to projectDanmakuVote(before, like)) }
            val result = repository.likeDanmaku(cid, id, like)
            if (result !is Outcome.Success) return result
            val confirmed = repository.danmakuVotes(cid, listOf(id))
            val server = (confirmed as? Outcome.Success)?.value?.get(id)?.takeIf { it.liked == result.value }
            mutableVotes.update { it + (key to (server ?: projectDanmakuVote(before, result.value))) }
            completed = true
            return result
        } finally {
            if (!completed) mutableVotes.update { if (before == null) it - key else it + (key to before) }
            pendingVotes.remove(key)
        }
    }

    private fun <T> invalidDanmakuAction(message: String = "弹幕操作参数无效"): Outcome<T> =
        Outcome.Failure(AppError.Unknown(message))

    private fun projectDanmakuVote(before: DanmakuVote?, liked: Boolean): DanmakuVote {
        val count = before?.likes?.let {
            when {
                before.liked == liked -> it
                liked && it < Long.MAX_VALUE -> it + 1
                !liked -> (it - 1).coerceAtLeast(0)
                else -> it
            }
        }
        return DanmakuVote(count, liked)
    }

    val danmakuModeration = DanmakuModerationStateHolder(repository)

    suspend fun sendDanmaku(post: DanmakuPost): Long? =
        (repository.sendDanmaku(post) as? Outcome.Success)?.value

    private fun <T> Outcome<T>.valueOr(fallback: T): T = when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> fallback
    }
}
