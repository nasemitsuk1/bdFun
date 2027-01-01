package com.aritxonly.bdfun.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmakuFrameClockTest {
    @Test fun seekJumpsSnapButSmallDriftIsSmoothed() {
        assertTrue(shouldSnapDanmakuFrame(1000, 2000, 980))
        assertTrue(shouldSnapDanmakuFrame(2000, 1000, -1020))
        assertTrue(shouldSnapDanmakuFrame(1000, 1016, 2600))
        assertFalse(shouldSnapDanmakuFrame(1000, 1016, 12))
    }
}
