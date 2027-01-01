package com.aritxonly.bdfun

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedDetailPanesTest {
    @Test fun compactReservesNoSplitInsets() {
        for (width in listOf(0, 400, 735)) {
            val panes = feedDetailPanes(width.dp, 0.dp, 0.dp)
            assertFalse(panes.split)
            assertEquals(0.dp, panes.top)
            assertEquals(0.dp, panes.divider)
        }
    }

    @Test fun breakpointUsesAvailableSpaceAfterSideInsets() {
        assertFalse(feedDetailPanes(767.dp, 8.dp, 24.dp).split)
        val panes = feedDetailPanes(768.dp, 8.dp, 24.dp)
        assertTrue(panes.split)
        assertEquals(368.dp, panes.commentWidth)
        assertEquals(8.dp, panes.start)
        assertEquals(24.dp, panes.end)
        assertEquals(1.dp, panes.divider)
        assertEquals(4.dp, panes.refreshIndicatorTop)
        assertEquals(panes.top + 23.dp, feedDetailPanes(768.dp, 8.dp, 24.dp, 23.dp).top)
    }

    @Test fun commentsAndComposerShareBoundedRightPane() {
        assertEquals(420.dp, feedDetailPanes(1000.dp, 0.dp, 0.dp).commentWidth)
        assertEquals(520.dp, feedDetailPanes(1600.dp, 0.dp, 0.dp).commentWidth)
        for (width in 736..1800) {
            val panes = feedDetailPanes(width.dp, 0.dp, 0.dp)
            val right = requireNotNull(panes.commentWidth)
            assertTrue(right in 368.dp..520.dp)
            assertTrue(width.dp - right - panes.divider >= 367.dp)
        }
    }
}
