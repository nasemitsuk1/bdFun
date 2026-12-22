package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LikeWaveTimingTest {
    @Test fun originalClockAdvancesAcrossEverySeam() {
        var wraps = 0
        for (ms in 1L..15000L) {
            val step = likeWavePhase(ms) - likeWavePhase(ms - 1)
            if (step < 0f) wraps++
            assertEquals(0.0006f, if (step < 0f) step + 1f else step, 0.000001f)
        }
        assertEquals(9, wraps)
    }

    @Test fun noFadeOrRestartAtTripleOrTextureBoundary() {
        for (ms in 0L..15000L) {
            val expected = minOf(1f, ms / 1400f)
            assertEquals(expected, likeWaveOpacity(ms, 0, ms >= TripleHoldMs), 0f)
        }
    }

    @Test fun releaseFadesOnceEvenAcrossASeam() {
        for (held in listOf(120L, 700L, TripleHoldMs, 1650L, 3300L, 5000L)) {
            val completed = held >= TripleHoldMs
            val duration = if (completed) 600L else 160L
            var previous = likeWaveOpacity(held, 0, completed)
            for (dt in 1L..duration) {
                val opacity = likeWaveOpacity(held + dt, dt, completed)
                assertTrue(opacity < previous)
                previous = opacity
            }
            assertEquals(0f, previous, 0f)
        }
    }
}
