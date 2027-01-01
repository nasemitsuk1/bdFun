package com.aritxonly.bdfun.presentation.live

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.LiveDiscoverRepository
import com.aritxonly.bdfun.core.model.live.LiveCard
import com.aritxonly.bdfun.core.model.live.LiveFollower
import com.aritxonly.bdfun.core.model.live.LiveHome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LiveGridCardsTest {
    private fun card(id: Long) = LiveCard(id, "房间 $id", "", "", "")

    private class Pages(private val pages: Map<Int, LiveHome>) : LiveDiscoverRepository {
        val requests = mutableListOf<Int>()
        override suspend fun home(page: Int): Outcome<LiveHome> {
            requests += page
            return Outcome.Success(pages[page] ?: error("unexpected page $page"))
        }
        override suspend fun list(page: Int, parentAreaId: Long, areaId: Long) =
            Outcome.Success(emptyList<LiveCard>())
        override suspend fun followers() = Outcome.Success(emptyList<LiveFollower>())
    }

    @Test fun duplicateRoomsKeepTheFirstCardEvenAcrossPages() {
        val a = card(1967346007L)
        val b = card(9196015L)
        val c = card(3L)
        val first = mergeLiveCards(emptyList(), listOf(a, b, a.copy(title = "重复")))
        assertEquals(listOf(a, b), first)
        assertEquals(listOf(a, b, c), mergeLiveCards(first, listOf(b.copy(title = "重复"), c, c)))
        assertSame(first, mergeLiveCards(first, listOf(a, b)))
    }

    @Test fun duplicatePageIsSkippedUntilNewRoomsArrive() = runBlocking {
        val first = card(1)
        val second = card(2)
        val pages = Pages(mapOf(
            1 to LiveHome(cards = listOf(first), hasMore = true),
            2 to LiveHome(cards = listOf(first), hasMore = true),
            3 to LiveHome(cards = listOf(second), hasMore = false),
        ))
        val state = LivePageStateHolder(pages)
        state.ensureLoaded()
        state.loadMore()
        assertEquals(listOf(first, second), state.cards)
        state.loadMore()
        assertEquals(listOf(1, 2, 3), pages.requests)
    }

    @Test fun duplicatePageHonorsHasMoreAndEmptyPageStops() = runBlocking {
        for (last in listOf(LiveHome(cards = listOf(card(1)), hasMore = false), LiveHome(hasMore = true))) {
            val pages = Pages(mapOf(1 to LiveHome(cards = listOf(card(1)), hasMore = true), 2 to last))
            val state = LivePageStateHolder(pages)
            state.ensureLoaded()
            state.loadMore()
            state.loadMore()
            assertEquals(listOf(1, 2), pages.requests)
        }
    }

    @Test fun duplicatePageRetriesAreBoundedAndNextAttemptContinues() = runBlocking {
        val repeated = LiveHome(cards = listOf(card(1)), hasMore = true)
        val pages = Pages((1..4).associateWith { repeated } + (5 to repeated.copy(hasMore = false)))
        val state = LivePageStateHolder(pages)
        state.ensureLoaded()
        state.loadMore()
        assertEquals(listOf(1, 2, 3, 4), pages.requests)
        state.loadMore()
        assertEquals(5, pages.requests.last())
    }
}
