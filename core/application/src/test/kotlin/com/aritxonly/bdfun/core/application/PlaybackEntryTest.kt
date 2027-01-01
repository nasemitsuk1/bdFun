package com.aritxonly.bdfun.core.application

import com.aritxonly.bdfun.core.domain.PlaybackCollectionSource
import com.aritxonly.bdfun.core.model.video.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackEntryTest {
    private val queue = PlaybackQueueStateHolder()
    private val collection = LocalVideoCollectionStateHolder()
    private val items = listOf(video("a"), video("b"))

    @Test fun historyClearsPreviousQueueAndCollection() {
        queue.prepareEntry(PlaybackCollectionSource.Favorites, items, "a", "收藏", collection)
        queue.prepareEntry(PlaybackCollectionSource.History, items, "b", "", collection)

        assertTrue(queue.state.value.items.isEmpty())
        assertTrue(collection.state.value.items.isEmpty())
    }

    @Test fun otherSourcesKeepQueueAndRequestedContinuation() {
        queue.prepareEntry(PlaybackCollectionSource.WatchLater, items, "a", "稍后再看", collection, autoContinue = false)

        assertEquals("稍后再看", queue.state.value.collectionTitle)
        assertFalse(queue.hasNext())
        assertEquals("稍后再看", collection.state.value.title)
    }

    @Test fun previewWithoutTitleDoesNotReplaceLocalCollection() {
        queue.prepareEntry(PlaybackCollectionSource.Favorites, items, "a", "收藏", collection)
        queue.prepareEntry(PlaybackCollectionSource.Likes, items.take(1), "a", "", collection)

        assertEquals("a", queue.state.value.items.single().bvid)
        assertEquals("收藏", collection.state.value.title)
    }

    private fun video(id: String) = VideoItem(id, 1, id, "", "", "", 0, 0, 0, 0, 0)
}
