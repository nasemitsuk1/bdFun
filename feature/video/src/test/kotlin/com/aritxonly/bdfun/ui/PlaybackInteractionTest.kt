package com.aritxonly.bdfun.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PlaybackInteractionTest {
    @Test fun timerLimits() {
        listOf("", "-1", "0", " 1", "1.5", "1441", "999999999999").forEach { assertNull(customTimerMinutes(it)) }
        listOf(1, 25, 1440).forEach { assertEquals(it, customTimerMinutes(it.toString())) }
    }

    @Test fun backRestoresOnCommitAndCancellation() = runBlocking {
        val events = mutableListOf<String>()
        val target = object : OneTakeBackTarget {
            override fun previewBack(progress: Float) { events.add(progress.toString()) }
            override fun stopPreview() { events.add("reset") }
        }
        runOneTakeBack(target, flowOf(.2f, .9f)) { events.add("back") }
        assertEquals(listOf("0.2", "0.9", "back", "reset"), events)
        events.clear()
        try {
            runOneTakeBack(target, flow { emit(.4f); throw CancellationException() }) { fail() }
            fail()
        } catch (_: CancellationException) {
            assertEquals(listOf("0.4", "reset"), events)
        }
    }
}
