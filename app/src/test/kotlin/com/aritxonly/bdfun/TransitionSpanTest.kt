package com.aritxonly.bdfun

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
}
