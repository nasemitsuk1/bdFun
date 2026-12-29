package com.aritxonly.bdfun.core.application

import org.junit.Assert.*
import org.junit.Test

class PlaybackResumeGuardTest {
    @Test fun backgroundEndAndAlreadyPlayingCannotRestartFromResumeCallback() {
        val paused = PlaybackSnapshot(phase = PlaybackPhase.Ready)
        assertTrue(paused.canResumeAfterInterruption())
        assertFalse(paused.copy(playWhenReady = true).canResumeAfterInterruption())
        assertFalse(paused.copy(ended = true).canResumeAfterInterruption())
        assertFalse(paused.copy(phase = PlaybackPhase.Ended).canResumeAfterInterruption())
        assertFalse(paused.copy(phase = PlaybackPhase.Idle).canResumeAfterInterruption())
    }
}
