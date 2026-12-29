package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.model.video.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoBrowsingStateHolderTest {
    @Test
    fun queueAdvanceReplacesCurrentVisitAndPreservesParent() {
        val browsing = VideoBrowsingStateHolder()
        browsing.start(video("parent"))
        browsing.open(video("first"))
        browsing.replaceCurrent(video("second"))
        assertEquals(listOf("parent", "second"), browsing.state.value.backStack.map { it.key })
        assertTrue(browsing.state.value.current!!.forceAutoPlay)
        assertTrue(browsing.goBack())
        assertEquals("parent", browsing.state.value.current?.key)
        assertFalse(browsing.goBack())
    }

    @Test
    fun reopeningAnEarlierVideoPreservesEveryManualStep() {
        val browsing = VideoBrowsingStateHolder()
        browsing.start(video("A"))
        assertFalse(browsing.state.value.switched)
        for (key in listOf("B", "C", "B")) assertTrue(browsing.open(video(key)))
        for (key in listOf("C", "B", "A")) {
            assertTrue(browsing.goBack())
            assertEquals(key, browsing.state.value.current?.key)
        }
        assertTrue(browsing.state.value.switched)
        assertFalse(browsing.goBack())
    }

    @Test
    fun poppedVideoCanBeOpenedAgainAndSelectingCurrentVideoDoesNotDuplicateIt() {
        val browsing = VideoBrowsingStateHolder()
        browsing.start(video("A"))
        browsing.open(video("B"))
        browsing.goBack()
        browsing.open(video("B"))
        browsing.open(video("B"))
        assertEquals(listOf("A", "B"), browsing.state.value.backStack.map { it.key })
        browsing.clear()
        browsing.start(video("B"))
        assertEquals(listOf("B"), browsing.state.value.backStack.map { it.key })
        assertFalse(browsing.goBack())
    }

    @Test
    fun replacingOnlyVisitDoesNotAddBackStepsOrReplayInitialIntent() {
        val browsing = VideoBrowsingStateHolder()
        browsing.start(video("A"))
        browsing.replaceCurrent(video("B"))
        assertTrue(browsing.state.value.switched)
        assertFalse(browsing.goBack())
        browsing.clear()
        assertFalse(browsing.state.value.switched)
    }

    @Test
    fun returnAnchorOnlyBelongsToTheActualPreviousVideo() {
        val browsing = VideoBrowsingStateHolder()
        browsing.start(video("A"))
        val anchor = VideoReturnAnchor("A", 20, 30, 180, 110, 0, 400, 800, 3, 12)
        browsing.restore(requireNotNull(browsing.snapshotAfterOpen(video("B"), returnAnchor = anchor)))
        assertEquals(anchor, browsing.snapshotAfterBack()?.restoredAnchor)
        val nextAnchor = anchor.copy(sourceKey = "B")
        browsing.restore(requireNotNull(browsing.snapshotAfterOpen(video("C"), returnAnchor = nextAnchor)))
        assertEquals(nextAnchor, browsing.snapshotAfterBack()?.restoredAnchor)
        browsing.restore(browsing.state.value.copy(backStack = browsing.state.value.backStack.filterNot { it.key == "B" }))
        val returned = requireNotNull(browsing.snapshotAfterBack())
        assertEquals("A", returned.current?.key)
        assertEquals(null, returned.restoredAnchor)
    }

    @Test
    fun recommendationReturnKeepsAnchorOnlyForAnimatedEntry() {
        val browsing = VideoBrowsingStateHolder()
        browsing.start(video("A"))
        val anchor = VideoReturnAnchor("A", 20, 30, 180, 110, 0, 400, 800, 0, 0)
        browsing.restore(requireNotNull(browsing.snapshotAfterOpen(video("B"), true, anchor)))
        assertTrue(requireNotNull(browsing.state.value.current).forceAutoPlay)
        assertEquals(anchor, browsing.snapshotAfterBack()?.restoredAnchor)
        browsing.open(video("C"), true)
        assertEquals(null, browsing.snapshotAfterBack()?.restoredAnchor)
    }

    @Test
    fun portraitPagingKeepsOneBackEntryAndAutoplays() {
        val browsing = VideoBrowsingStateHolder()
        browsing.start(video("A"))
        browsing.open(video("B"))
        repeat(120) { browsing.replaceCurrent(video("story$it")) }
        assertEquals(2, browsing.state.value.backStack.size)
        assertTrue(browsing.state.value.current!!.forceAutoPlay)
        assertEquals("A", browsing.snapshotAfterBack()?.current?.video?.bvid)
    }

    @Test
    fun portraitPaginationSkipsDuplicatesAndAdvancesCursor() = kotlinx.coroutines.runBlocking {
        val feed = PortraitFeedStateHolder { cursor ->
            val result = if (cursor == 0L) listOf(video("A")) else listOf(video("B"), video("B"))
            com.aritxonly.bdfun.core.common.Outcome.Success(
                com.aritxonly.bdfun.core.domain.PortraitBatch(result, cursor + 1))
        }
        feed.start(video("A"))
        assertTrue(feed.append())
        assertEquals(listOf("A", "B"), feed.items.value.map { it.bvid })
        assertFalse(feed.append())
    }

    private fun video(bvid: String) = VideoItem(bvid, 0, bvid, "", "", "", 0, 0, 0, 0, 0)
}
