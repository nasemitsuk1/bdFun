package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DanmakuEngineClockTest {
    @Test fun seeksImmediatelyAcrossPlaybackAndPauseTransitions() {
        val clock = DanmakuClockSync()
        assertEquals(DanmakuClockAction.Sync(1000), clock.update(1000, true, 0))
        assertEquals(DanmakuClockAction.None, clock.update(1100, true, 100))
        assertEquals(DanmakuClockAction.Seek(9000), clock.update(9000, false, 120))
        assertEquals(DanmakuClockAction.Seek(2000), clock.update(2000, false, 140))
        assertEquals(DanmakuClockAction.None, clock.update(2000, true, 150))
        assertEquals(DanmakuClockAction.Sync(2200), clock.update(2200, true, 350))
    }

    @Test fun frequentFramesDoNotCauseSeekAtHighSpeed() {
        val clock = DanmakuClockSync()
        clock.update(0, true, 0)
        assertEquals(DanmakuClockAction.None, clock.update(400, true, 100))
        assertEquals(DanmakuClockAction.Sync(800), clock.update(800, true, 200))
    }
}
