package com.aritxonly.bdfun.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedDetailScrollPolicyTest {
    @Test fun longFirstItemUsesDistanceForReturnToTop() {
        assertFalse(scrolledEnough(0, 239, firstItemThresholdPx = 240))
        assertTrue(scrolledEnough(0, 240, firstItemThresholdPx = 240))
        assertTrue(scrolledEnough(1, 0, firstItemThresholdPx = 240))
    }

    @Test fun ordinaryListsRetainTheirExistingItemThreshold() {
        assertFalse(scrolledEnough(0, 1200))
        assertFalse(scrolledEnough(2, 0))
        assertTrue(scrolledEnough(2, 1))
        assertTrue(scrolledEnough(3, 0))
    }
}
