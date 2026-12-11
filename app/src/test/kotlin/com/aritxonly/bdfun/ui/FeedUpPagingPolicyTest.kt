package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.model.feed.FeedAuthor
import org.junit.Assert.assertEquals
import org.junit.Test

class FeedUpPagingPolicyTest {
    @Test
    fun longDragAndFastFlingCanOnlyPickANeighbor() {
        assertEquals(3, target(origin = 2, displacement = 960f, velocity = 4_000f))
        assertEquals(1, target(origin = 2, displacement = -960f, velocity = -4_000f))
        assertEquals(3, target(origin = 2, displacement = 32f, velocity = 1_000f))
        assertEquals(1, target(origin = 2, displacement = -32f, velocity = -1_000f))
    }

    @Test
    fun shortDragAndReversedFlingStayPut() {
        assertEquals(2, target(origin = 2, displacement = 32f))
        assertEquals(2, target(origin = 2, displacement = 32f, velocity = -1_000f))
        assertEquals(2, target(origin = 2, displacement = 0f, velocity = 1_000f))
        assertEquals(3, target(origin = 2, displacement = 100f))
    }

    @Test
    fun endsStayBounded() {
        assertEquals(0, target(origin = 0, displacement = -960f))
        assertEquals(4, target(origin = 4, displacement = 960f))
    }

    @Test
    fun refreshUpdatesAuthorDataAndPaginationKeepsExistingNeighbors() {
        val liveEntry = FeedAuthor(1L, "直播入口", "")
        val first = FeedAuthor(2L, "UP 2", "", hasUpdate = true)
        val second = FeedAuthor(3L, "UP 3", "")
        val appended = FeedAuthor(4L, "UP 4", "")
        val seen = first.copy(hasUpdate = false)
        assertEquals(
            listOf(liveEntry, seen, second, appended),
            mergeFeedUpAuthors(listOf(liveEntry, first, second), listOf(second, seen, appended, appended)),
        )
    }

    private fun target(origin: Int, displacement: Float, velocity: Float = 0f) =
        feedUpSwipeTarget(origin, 5, displacement, velocity, 400f, 800f)
}
