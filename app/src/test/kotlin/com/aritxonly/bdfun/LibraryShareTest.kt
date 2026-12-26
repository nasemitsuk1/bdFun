package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.model.library.HistoryItem
import com.aritxonly.bdfun.core.model.library.HistoryItemSource
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.feature.library.application.FavoriteUiState
import com.aritxonly.bdfun.feature.library.application.HistoryUiState
import com.aritxonly.bdfun.feature.library.application.LibraryUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryShareTest {
    private val state = LibraryUiState(
        favorites = FavoriteUiState(videos = (1..3).map {
            VideoItem("BV$it", it.toLong(), "标题", "", "UP", "", 1, 0, 0, 1, 0)
        }),
        history = HistoryUiState(entries = listOf(
            HistoryItem("ep42", "第1话", "", "剧名", 0, 0, 10, source = HistoryItemSource(epId = 42)),
        )),
        watchLater = listOf(HistoryItem("BV4", "", "", "", 0, 0, 10)),
    )

    @Test fun sendOnlySelectedFavoritesInListOrder() {
        assertEquals("https://www.bilibili.com/video/BV1\nhttps://www.bilibili.com/video/BV3",
            state.selectedLinks(0, setOf("BV3", "BV1")))
    }

    @Test fun shareOnlyCurrentListAndUseEpisodeLinks() {
        val ids = setOf("BV1", "ep42", "BV4")
        assertEquals("https://www.bilibili.com/bangumi/play/ep42", state.selectedLinks(1, ids))
        assertEquals("https://www.bilibili.com/video/BV4", state.selectedLinks(2, ids))
        assertEquals("", state.selectedLinks(1, emptySet()))
    }
}
