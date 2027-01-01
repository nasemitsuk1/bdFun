package com.aritxonly.bdfun

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivitySlidePageSelectionTest {
    @Test fun ignoresHomeDispatcherAndSlideLayersBeforeSelectingComposePage() {
        val candidates = listOf(
            SlidePageCandidate(SCROLL_TO_TOP_DISPATCHER_TAG, isCompose = false),
            SlidePageCandidate(null, isCompose = true),
            SlidePageCandidate(SLIDE_VEIL_TAG, isCompose = false),
            SlidePageCandidate(SLIDE_SNAPSHOT_TAG, isCompose = false),
        )

        assertEquals(1, selectSlidePageIndex(candidates))
    }

    @Test fun singleComposePageWinsOverUnknownNonComposeSibling() {
        val candidates = listOf(
            SlidePageCandidate("content-overlay", isCompose = false),
            SlidePageCandidate(null, isCompose = true),
        )

        assertEquals(1, selectSlidePageIndex(candidates))
    }

    @Test fun multipleComposePagesRemainAmbiguous() {
        val candidates = listOf(
            SlidePageCandidate(SCROLL_TO_TOP_DISPATCHER_TAG, isCompose = false),
            SlidePageCandidate(null, isCompose = true),
            SlidePageCandidate(null, isCompose = true),
        )

        assertNull(selectSlidePageIndex(candidates))
    }

    @Test fun fallsBackToSingleNonComposeChild() {
        val candidates = listOf(
            SlidePageCandidate(SCROLL_TO_TOP_DISPATCHER_TAG, isCompose = false),
            SlidePageCandidate(null, isCompose = false),
            SlidePageCandidate(SLIDE_VEIL_TAG, isCompose = false),
        )

        assertEquals(1, selectSlidePageIndex(candidates))
    }

    @Test fun rejectsMultipleNonComposeChildrenAndEmptyRoot() {
        assertNull(
            selectSlidePageIndex(
                listOf(
                    SlidePageCandidate(null, isCompose = false),
                    SlidePageCandidate(null, isCompose = false),
                ),
            ),
        )
        assertNull(selectSlidePageIndex(emptyList()))
        assertNull(
            selectSlidePageIndex(
                listOf(SlidePageCandidate(SCROLL_TO_TOP_DISPATCHER_TAG, isCompose = false)),
            ),
        )
    }
}
