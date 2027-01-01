package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CommentListStructureTest {
    private fun header(vararg keys: String) = CommentScreenHeader(keys.map { CommentHeaderItem(it) {} })

    @Test fun commentsFollowWhateverHeaderItemsAreRendered() {
        for (keys in listOf(emptyList(), listOf("title"), listOf("title", "post"), listOf("title", "notice", "post"))) {
            val header = header(*keys.toTypedArray())
            assertEquals(keys.size, commentSectionIndex(header))
            assertEquals(keys.size + 1, commentItemIndex(header, 0))
            assertEquals(keys.size + 4, commentItemIndex(header, 3))
        }
    }

    @Test fun switchingBetweenHeaderAndIndependentCommentsUpdatesAllTargets() {
        var current: CommentScreenHeader? = header("title", "post")
        val section = { commentSectionIndex(current) }
        val message = { commentItemIndex(current, 4) }
        assertEquals(2, section())
        assertEquals(7, message())
        current = null
        assertEquals(0, section())
        assertEquals(5, message())
        current = header("title", "notice", "post")
        assertEquals(3, section())
        assertEquals(8, message())
    }

    @Test fun rejectsMissingCommentPosition() {
        assertThrows(IllegalArgumentException::class.java) { commentItemIndex(null, -1) }
    }
}
