package com.aritxonly.bdfun.core.application

import com.aritxonly.bdfun.core.domain.MineLayoutPreferences
import com.aritxonly.bdfun.core.model.settings.MineLayout
import org.junit.Assert.*
import org.junit.Test
import com.aritxonly.bdfun.core.model.settings.MineSection

class MineLayoutStateHolderTest {
    private class Store : MineLayoutPreferences {
        var saved = MineLayout()
        override fun read() = saved
        override fun write(layout: MineLayout) { saved = layout }
    }
    @Test fun sectionOrderSurvivesHidingAndRecreation() {
        val store = Store()
        val holder = MineLayoutStateHolder(store)
        holder.setHistory(true)
        holder.move(MineSection.History, -1)
        holder.move(MineSection.History, -1)
        holder.move(MineSection.Sent, 1)
        holder.setRecentLikes(false)
        holder.setHistory(false)
        assertEquals(listOf(MineSection.Shortcuts, MineSection.Subscriptions, MineSection.Following), holder.state.value.visibleSections(false))
        val restored = MineLayoutStateHolder(store)
        restored.setHistory(true)
        assertEquals(listOf(MineSection.History, MineSection.Shortcuts, MineSection.Sent, MineSection.Subscriptions, MineSection.Following),
            restored.state.value.visibleSections(true))
    }

    @Test fun savedKeysIgnoreUnknownAndDuplicateEntriesAndAppendMissingSections() {
        assertEquals(MineSection.entries, MineSection.restoreOrder(null))
        assertEquals(listOf(MineSection.Sent, MineSection.Shortcuts, MineSection.History,
            MineSection.Favorites, MineSection.WatchLater, MineSection.Likes, MineSection.Subscriptions, MineSection.Following),
            MineSection.restoreOrder("sent_history_entry,old,sent_history_entry"))
    }

    @Test fun recentLikesDefaultOnAndRestoreAfterReorderingAndHiding() {
        val store = Store()
        val holder = MineLayoutStateHolder(store)
        assertTrue(MineSection.Likes in holder.state.value.visibleSections(false))
        holder.move(MineSection.Likes, -1)
        holder.setRecentLikes(false)
        val restored = MineLayoutStateHolder(store)
        assertFalse(MineSection.Likes in restored.state.value.visibleSections(true))
        restored.setRecentLikes(true)
        assertEquals(listOf(MineSection.Shortcuts, MineSection.Likes, MineSection.Sent, MineSection.Subscriptions, MineSection.Following),
            restored.state.value.visibleSections(true))
    }

    @Test fun subscriptionsAndFollowingAreIndependentAndOrdered() {
        val store = Store()
        val holder = MineLayoutStateHolder(store)
        holder.move(MineSection.Following, -1)
        holder.setSubscriptions(false)
        val restored = MineLayoutStateHolder(store)
        assertEquals(MineSection.Following, restored.state.value.visibleSections(true).last())
        restored.setFollowing(false)
        restored.setSubscriptions(true)
        val visible = MineLayoutStateHolder(store).state.value.visibleSections(true)
        assertFalse(MineSection.Following in visible)
        assertEquals(MineSection.Subscriptions, visible.last())
    }

    @Test fun independentChoicesSurviveControllerRecreation() {
        val store = Store()
        val holder = MineLayoutStateHolder(store)
        assertEquals(MineLayout(false, false, false), holder.state.value)
        holder.setHistory(true); holder.setFavorites(true); holder.setWatchLater(true)
        holder.setFavorites(false)
        assertEquals(MineLayout(true, false, true), MineLayoutStateHolder(store).state.value)
        assertEquals(store.saved, holder.state.value)
    }
}
