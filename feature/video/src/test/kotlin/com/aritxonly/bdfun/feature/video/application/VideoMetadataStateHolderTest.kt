package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.*
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.video.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class VideoMetadataStateHolderTest {
    private val track = SubtitleTrack("one", "中文", "url")
    private val cue = SubtitleCue(0, 1000, "字幕")
    private inner class Fake : VideoMetadataRepository {
        var musicCalls = 0
        var musicGate: CompletableDeferred<Unit>? = null
        override suspend fun music(aid: Long, cid: Long): Outcome<List<VideoMusic>> {
            musicCalls++
            musicGate?.await()
            return Outcome.Success(listOf(VideoMusic("1", "歌", "", "")))
        }
        var wishGate: CompletableDeferred<Unit>? = null
        var wishResult: Outcome<Unit> = Outcome.Success(Unit)
        val wishCalls = mutableListOf<Pair<String, Boolean>>()
        override suspend fun updateMusicWish(musicId: String, wish: Boolean): Outcome<Unit> {
            wishCalls += musicId to wish
            wishGate?.await()
            return wishResult
        }
        var videoCalls = 0
        var detailCalls = 0
        override suspend fun musicDetail(musicId: String, aid: Long, cid: Long): Outcome<VideoMusicDetail> {
            detailCalls++
            musicGate?.await()
            return Outcome.Success(VideoMusicDetail(title = musicId))
        }
        override suspend fun musicVideos(musicId: String): Outcome<List<VideoItem>> {
            videoCalls++
            return Outcome.Success(emptyList())
        }
        val likeOperations = mutableListOf<Boolean>()
        var cuesGate: CompletableDeferred<Unit>? = null
        var cueResult: Outcome<List<SubtitleCue>> = Outcome.Success(listOf(cue))
        var cueCalls = 0
        var trackResult: Outcome<List<SubtitleTrack>> = Outcome.Success(listOf(track))
        var online: suspend (Long) -> Outcome<Pair<Long, String>> = { Outcome.Success(it to "$it") }
        var send: suspend () -> Outcome<Unit> = { Outcome.Success(Unit) }
        var attribute: Int? = null
        override suspend fun relation(mid: Long): Outcome<Int?> = Outcome.Success(attribute)
        override suspend fun followers(mid: Long): Outcome<Long> = Outcome.Success(100)
        override suspend fun videoCount(mid: Long): Outcome<Long> = Outcome.Success(20)
        override suspend fun online(aid: Long, cid: Long) = online(cid)
        override suspend fun tags(bvid: String): Outcome<List<VideoTag>> = Outcome.Success(emptyList())
        override suspend fun subtitles(page: SubtitlePage): Outcome<List<SubtitleTrack>> = trackResult
        override suspend fun subtitleCues(url: String): Outcome<List<SubtitleCue>> {
            cueCalls++
            cuesGate?.await()
            return cueResult
        }
        override suspend fun reportDanmaku(report: DanmakuReport) = send()
        var votes = emptyMap<Long, DanmakuVote>()
        override suspend fun danmakuVotes(cid: Long, ids: List<Long>) = Outcome.Success(votes.filterKeys { it in ids })
        override suspend fun likeDanmaku(cid: Long, id: Long, like: Boolean): Outcome<Boolean> {
            likeOperations += like
            return when (val result = send()) {
                is Outcome.Success -> Outcome.Success(like)
                is Outcome.Failure -> result
            }
        }
        override suspend fun sendDanmaku(post: DanmakuPost): Outcome<Long> = when (val result = send()) {
            is Outcome.Success -> Outcome.Success(10L)
            is Outcome.Failure -> result
        }
        override suspend fun recallDanmaku(cid: Long, id: Long) = send()
        override suspend fun specialDanmaku(aid: Long, cid: Long) =
            Outcome.Success(SpecialDanmakuPlayback { emptyList() })
        override suspend fun danmakuCommands(aid: Long, cid: Long) = Outcome.Success(emptyList<DanmakuCommand>())
        override suspend fun submitDanmakuCommand(selection: DanmakuCommandSelection) = send()
        override suspend fun danmakuVoteCounts(voteId: Long): Outcome<Map<Int, Long>> =
            Outcome.Success(emptyMap())
        var cloudRules = emptyList<DanmakuCloudRule>()
        val writes = mutableListOf<String>()
        override suspend fun danmakuRules() = Outcome.Success(cloudRules)
        override suspend fun addDanmakuRule(kind: DanmakuRuleKind, value: String): Outcome<DanmakuCloudRule> {
            writes += value
            if (value == "失败") return Outcome.Failure(AppError.Network("offline"))
            return Outcome.Success(DanmakuCloudRule(100L + writes.size, kind, value))
        }
        override suspend fun syncDanmakuConfig(config: DanmakuCloudConfig) = send()
        override suspend fun deleteDanmakuRule(id: Long) = send()
    }

    @Test fun disablingMusicAvoidsRequestsAndDiscardsOlderResults() = runBlocking {
        val fake = Fake()
        val holder = VideoMetadataStateHolder(fake)
        holder.loadMusic(1, 2, false)
        assertEquals(0, fake.musicCalls)
        val gate = CompletableDeferred<Unit>()
        fake.musicGate = gate
        val pending = launch { holder.loadMusic(1, 2, true) }
        yield()
        holder.loadMusic(1, 2, false)
        gate.complete(Unit)
        pending.join()
        assertTrue(holder.state.value.music.isEmpty())
        assertEquals(1, fake.musicCalls)
    }

    @Test fun keywordSyncOnlyUploadsMissingWordsAndKeepsFailuresForRetry() = runBlocking {
        val fake = Fake().apply {
            cloudRules = listOf(DanmakuCloudRule(1, DanmakuRuleKind.Keyword, "已有"),
                DanmakuCloudRule(2, DanmakuRuleKind.Pattern, "新增"))
        }
        val controller = DanmakuModerationStateHolder(fake)
        var pending = setOf("已有", "新增", "失败")
        assertFalse(controller.syncKeywords(pending, { true }) { pending = pending - it })
        assertEquals(listOf("新增", "失败"), fake.writes)
        assertEquals(setOf("失败"), pending)
        assertEquals(3, controller.state.value.rules.size)
    }

    @Test fun keywordSyncStopsOnAccountChange() = runBlocking {
        val fake = Fake()
        val controller = DanmakuModerationStateHolder(fake)
        var checks = 0
        assertFalse(controller.syncKeywords(setOf("私有"), { ++checks == 1 }) { fail() })
        assertTrue(fake.writes.isEmpty())
    }

    @Test fun recallAppliesOnlyToOwnIdentifiedDanmakuInTheSelectedPart() = runBlocking {
        var calls = 0
        val holder = VideoMetadataStateHolder(Fake().apply { send = { calls++; Outcome.Success(Unit) } })
        val item = DanmakuItem(0, 1, 0, 25f, "弹幕", id = 18)
        assertFalse(holder.danmakuModeration.recall(9, item))
        assertFalse(holder.danmakuModeration.recall(9, item.copy(id = 0, self = true)))
        assertTrue(holder.danmakuModeration.recall(9, item.copy(self = true)))
        assertEquals(1, calls)
        assertEquals(setOf(9L to 18L), holder.danmakuModeration.state.value.recalled)
    }

    @Test fun invalidReportNeverReachesRepository() = runBlocking {
        var calls = 0
        val fake = Fake().apply { send = { calls++; Outcome.Success(Unit) } }
        val holder = VideoMetadataStateHolder(fake)
        assertFalse(holder.reportDanmaku(DanmakuReport(1, 2, DanmakuReportReason.Other)) is Outcome.Success)
        assertEquals(0, calls)
        assertEquals(Outcome.Success(Unit), holder.reportDanmaku(DanmakuReport(1, 2, DanmakuReportReason.Spam)))
        assertEquals(1, calls)
    }

    @Test fun reportFailureKeepsActionableServerError() = runBlocking {
        val error = AppError.RiskControl("请求被 B 站风控拦截，请稍后再试（-352）")
        val holder = VideoMetadataStateHolder(Fake().apply { send = { Outcome.Failure(error) } })
        assertEquals(Outcome.Failure(error), holder.reportDanmaku(DanmakuReport(1, 2, DanmakuReportReason.Spam)))
    }

    @Test fun serverTotalAlreadyIncludesAccountLikeAndCanBeUnliked() = runBlocking {
        val fake = Fake().apply { votes = mapOf(10L to DanmakuVote(37, true)) }
        val holder = VideoMetadataStateHolder(fake)
        holder.loadDanmakuVotes(1, listOf(10))
        assertEquals(DanmakuVote(37, true), holder.danmakuVotes.value[1L to 10L])
        fake.send = {
            fake.votes = mapOf(10L to DanmakuVote(35, false))
            Outcome.Success(Unit)
        }
        assertEquals(Outcome.Success(false), holder.likeDanmaku(1, 10))
        assertEquals(listOf(false), fake.likeOperations)
        assertEquals(DanmakuVote(35, false), holder.danmakuVotes.value[1L to 10L])
    }

    @Test fun likesTogglePerPartAndRejectInvalidIds() = runBlocking {
        var calls = 0
        val fake = Fake().apply { send = { calls++; Outcome.Success(Unit) } }
        val holder = VideoMetadataStateHolder(fake)
        assertFalse(holder.likeDanmaku(0, 1) is Outcome.Success)
        assertEquals(Outcome.Success(true), holder.likeDanmaku(1, 10))
        assertEquals(Outcome.Success(false), holder.likeDanmaku(1, 10))
        assertEquals(Outcome.Success(true), holder.likeDanmaku(2, 10))
        assertEquals(3, calls)
        assertEquals(setOf(2L to 10L), holder.danmakuVotes.value.filterValues { it.liked }.keys)
        assertEquals(listOf(true, false, true), fake.likeOperations)
    }

    @Test fun likeFailureRollsBackAndKeepsActionableServerError() = runBlocking {
        val error = AppError.LoginExpired
        val fake = Fake().apply {
            votes = mapOf(10L to DanmakuVote(37, false))
            send = { Outcome.Failure(error) }
        }
        val holder = VideoMetadataStateHolder(fake)
        holder.loadDanmakuVotes(1, listOf(10))
        assertEquals(Outcome.Failure(error), holder.likeDanmaku(1, 10))
        assertEquals(DanmakuVote(37, false), holder.danmakuVotes.value[1L to 10L])
    }

    @Test fun cancelledLikeCanRetry() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val fake = Fake().apply { send = { gate.await(); Outcome.Success(Unit) } }
        val holder = VideoMetadataStateHolder(fake)
        val job = launch(start = CoroutineStart.UNDISPATCHED) { holder.likeDanmaku(1, 10) }
        job.cancelAndJoin()
        gate.complete(Unit)
        assertEquals(Outcome.Success(true), holder.likeDanmaku(1, 10))
    }

    @Test fun oldCuesCannotReappearAfterSubtitlesAreDisabled() = runBlocking {
        val fake = Fake().apply { cuesGate = CompletableDeferred() }
        val holder = VideoMetadataStateHolder(fake)
        val job = launch(start = CoroutineStart.UNDISPATCHED) { holder.selectSubtitle(track) }
        holder.selectSubtitle(null)
        fake.cuesGate!!.complete(Unit); job.join()
        assertNull(holder.state.value.selectedSubtitle)
        assertTrue(holder.state.value.subtitleCues.isEmpty())
    }
    @Test fun changingPageInvalidatesPendingCues() = runBlocking {
        val fake = Fake().apply { cuesGate = CompletableDeferred() }
        val holder = VideoMetadataStateHolder(fake)
        val job = launch(start = CoroutineStart.UNDISPATCHED) { holder.selectSubtitle(track) }
        holder.loadSubtitles(SubtitlePage(1, 2))
        fake.cuesGate!!.complete(Unit); job.join()
        assertEquals(listOf(track), holder.state.value.subtitles)
        assertNull(holder.state.value.selectedSubtitle)
        assertTrue(holder.state.value.subtitleCues.isEmpty())
    }
    @Test fun changingSubtitleClearsPreviousCuesBeforeTheNewRequestFinishes() = runBlocking {
        val fake = Fake()
        val holder = VideoMetadataStateHolder(fake)
        holder.selectSubtitle(track)
        assertEquals(listOf(cue), holder.state.value.subtitleCues)
        fake.cuesGate = CompletableDeferred()
        val next = SubtitleTrack("two", "English", "other")
        val job = launch(start = CoroutineStart.UNDISPATCHED) { holder.selectSubtitle(next) }
        assertEquals(next, holder.state.value.selectedSubtitle)
        assertTrue(holder.state.value.subtitleCues.isEmpty())
        fake.cuesGate!!.complete(Unit)
        job.join()
        assertEquals(listOf(cue), holder.state.value.subtitleCues)
    }
    @Test fun failedTrackListCanBeRetriedForTheCurrentPage() = runBlocking {
        val fake = Fake().apply { trackResult = Outcome.Failure(AppError.Network("offline")) }
        val holder = VideoMetadataStateHolder(fake)
        holder.loadSubtitles(SubtitlePage(1, 2))
        assertNotNull(holder.state.value.subtitleError)
        fake.trackResult = Outcome.Success(listOf(track))
        holder.retrySubtitles()
        assertEquals(listOf(track), holder.state.value.subtitles)
        assertNull(holder.state.value.subtitleError)
    }
    @Test fun failedSubtitleCanBeRetriedAndSuccessfulTrackIsCached() = runBlocking {
        val fake = Fake().apply { cueResult = Outcome.Failure(AppError.Network("offline")) }
        val holder = VideoMetadataStateHolder(fake)
        holder.selectSubtitle(track)
        assertNull(holder.state.value.selectedSubtitle)
        assertNotNull(holder.state.value.subtitleError)
        fake.cueResult = Outcome.Success(listOf(cue))
        holder.selectSubtitle(track)
        holder.selectSubtitle(null)
        holder.selectSubtitle(track)
        assertEquals(2, fake.cueCalls)
        assertEquals(listOf(cue), holder.state.value.subtitleCues)
    }
    @Test fun oldOnlineResponseCannotOverwriteCurrentPage() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val fake = Fake().apply { online = { if (it == 1L) gate.await(); Outcome.Success(it to "$it") } }
        val holder = VideoMetadataStateHolder(fake)
        val job = launch(start = CoroutineStart.UNDISPATCHED) { holder.loadOnline(1, 1) }
        holder.loadOnline(1, 2)
        gate.complete(Unit); job.join()
        assertEquals(2L, holder.state.value.onlineCount)
    }
    @Test fun mutualAttributesStayDistinctFromFollowing() = runBlocking {
        for (attribute in listOf(0, 2, 4, 6)) {
            val holder = VideoMetadataStateHolder(Fake().also { it.attribute = attribute })
            var observed: Pair<Boolean, Boolean>? = null
            holder.loadAuthor(1, true, false) { followed, mutual -> observed = followed to mutual }
            assertEquals((attribute != 0) to (attribute == 4 || attribute == 6), observed)
        }
    }

    @Test fun absentRelationRetainsDetailFallback() = runBlocking {
        val holder = VideoMetadataStateHolder(Fake())
        var followed = false
        holder.loadAuthor(1, true, true) { value, _ -> followed = value }
        assertTrue(followed)
        assertEquals(100L, holder.state.value.followers)
    }
    @Test fun cancelledDanmakuSendPropagatesCancellation() = runBlocking {
        val holder = VideoMetadataStateHolder(Fake().apply { send = { throw CancellationException() } })
        try {
            holder.sendDanmaku(DanmakuPost(1, "one", "text", 0, 1, 25, 0))
            fail("取消必须传播")
        } catch (_: CancellationException) { }
    }

    @Test fun detailDoesNotPrefetchVideosOrReplaceANewerRequest() = runBlocking {
        val fake = Fake()
        val holder = VideoMusicStateHolder(fake)
        val song = VideoMusic("A", "曲目", "", "")
        holder.load(song.copy(id = ""), false)
        assertEquals(0, fake.detailCalls)
        assertFalse(holder.state.value.loading)
        val gate = CompletableDeferred<Unit>()
        fake.musicGate = gate
        val first = launch(start = CoroutineStart.UNDISPATCHED) { holder.load(song, false) }
        fake.musicGate = null
        holder.load(song.copy(id = "B"), false)
        gate.complete(Unit)
        first.join()
        assertEquals("B", holder.state.value.detail?.title)
        assertEquals(0, fake.videoCalls)
        holder.load(song, true)
        assertEquals(1, fake.videoCalls)
        assertEquals(2, fake.detailCalls)
        assertNull(holder.state.value.detail)
    }
    @Test fun musicWishUpdatesOnlyAfterSuccessAndRejectsDuplicate() = runBlocking {
        val fake = Fake()
        val holder = VideoMusicStateHolder(fake)
        holder.load(VideoMusic("one", "song", "", ""), false)
        fake.wishGate = CompletableDeferred()
        val pending = launch(start = CoroutineStart.UNDISPATCHED) { holder.toggleWish() }
        assertTrue(holder.state.value.updatingWish)
        holder.toggleWish()
        assertEquals(listOf("one" to true), fake.wishCalls)
        assertFalse(holder.state.value.detail!!.wishListen)
        fake.wishGate!!.complete(Unit)
        pending.join()
        assertTrue(holder.state.value.detail!!.wishListen)
        assertEquals(1, holder.state.value.detail!!.stats.wishCount)
        fake.wishResult = Outcome.Failure(AppError.Unknown("失败"))
        holder.toggleWish()
        assertTrue(holder.state.value.detail!!.wishListen)
        assertEquals(1, holder.state.value.detail!!.stats.wishCount)
        assertEquals("失败", holder.state.value.wishError)
        holder.clearWishError()
        assertNull(holder.state.value.wishError)
        fake.wishResult = Outcome.Success(Unit)
        holder.toggleWish()
        assertFalse(holder.state.value.detail!!.wishListen)
        assertEquals(0, holder.state.value.detail!!.stats.wishCount)
    }

    @Test fun musicWishLateResultDoesNotChangeAnotherSong() = runBlocking {
        val fake = Fake()
        val holder = VideoMusicStateHolder(fake)
        holder.load(VideoMusic("one", "song", "", ""), false)
        fake.wishGate = CompletableDeferred()
        val pending = launch(start = CoroutineStart.UNDISPATCHED) { holder.toggleWish() }
        holder.load(VideoMusic("two", "song", "", ""), false)
        fake.wishGate!!.complete(Unit)
        pending.join()
        assertEquals("two", holder.state.value.detail!!.title)
        assertFalse(holder.state.value.detail!!.wishListen)
        assertFalse(holder.state.value.updatingWish)
    }

}
