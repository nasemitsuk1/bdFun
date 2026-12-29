package com.aritxonly.bdfun.feature.space.application

import com.aritxonly.bdfun.core.model.library.HistoryItem
import com.aritxonly.bdfun.core.model.library.HistoryItemSource
import org.junit.Assert.*
import org.junit.Test

class SpaceRecentHistoryTest {
    private val first = HistoryItem("BV1", "", "", "", 100, 30, 60, source = HistoryItemSource(cid = 1))
    private val last = first.copy(viewedAt = 200, progress = -1, source = HistoryItemSource(cid = 2))

    @Test fun matchesPartOrLatestVideoWhenPartUnavailable() {
        val index = SpaceRecentHistory(listOf(last, first))
        assertEquals(last, index["BV1", 0])
        assertEquals(first, index["BV1", 1])
        assertNull(index["BV1", 3])
        assertNull(index["BV2", 1])
    }

    @Test fun skipsNonVideoAndUnplayedRecords() {
        val index = SpaceRecentHistory(listOf(
            first.copy(progress = 0), last.copy(source = last.source.copy(business = "live")),
            first.copy(source = first.source.copy(epId = 8)),
        ))
        assertNull(index["BV1", 0])
    }
}
