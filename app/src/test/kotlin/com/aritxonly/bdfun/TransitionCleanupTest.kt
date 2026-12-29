package com.aritxonly.bdfun

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionCleanupTest {
    @Test fun animationAndTimeoutOnlyReleaseOnce() {
        val cleanup = TransitionCleanup()
        var releases = 0
        cleanup.enqueue { releases++ }
        assertTrue(cleanup.pending)
        assertEquals(0, releases)
        cleanup.finish()
        cleanup.finish()
        assertFalse(cleanup.pending)
        assertEquals(1, releases)
    }

    @Test fun disposingBeforeRegistrationDoesNotLeak() {
        val cleanup = TransitionCleanup()
        cleanup.finish()
        var released = false
        cleanup.enqueue { released = true }
        assertTrue(released)
        assertFalse(cleanup.pending)
    }
}
