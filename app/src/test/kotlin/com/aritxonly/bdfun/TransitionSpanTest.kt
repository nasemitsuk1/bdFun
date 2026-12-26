package com.aritxonly.bdfun

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionSpanTest {
    @Test fun portraitUsesRoomHintUntilDecodedDimensionsArrive() {
        assertTrue(isPortraitStream(0f, true))
        assertTrue(isPortraitStream(Float.NaN, true))
        assertTrue(isPortraitStream(9f / 16f, false))
        assertTrue(!isPortraitStream(16f / 9f, true))
        assertTrue(!isPortraitStream(1f, true))
    }

    @Test fun discOpensFromACircleWithNoInitialAspectJump() {
        var last = 0f
        for (step in 0..100) {
            val p = step / 100f
            val w = transitionSpan(100, 1080, 2400, p, true)
            val h = transitionSpan(100, 2400, 1080, p, true)
            assertTrue(h >= last && h >= w)
            assertEquals(1320f * p * p, h - w, .001f)
            last = h
        }
        assertEquals(100f, transitionSpan(100, 2400, 1080, 0f, true))
        assertEquals(2400f, last)
        assertEquals(1250f, transitionSpan(100, 2400, 1080, .5f, false))
    }
}
