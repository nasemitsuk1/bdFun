package com.aritxonly.bdfun.ui

import androidx.navigationevent.NavigationEvent
import org.junit.Assert.*
import org.junit.Test

class PlaybackInteractionTest {
    @Test fun timerLimits() {
        listOf("", "-1", "0", " 1", "1.5", "1441", "999999999999").forEach { assertNull(customTimerMinutes(it)) }
        listOf(1, 25, 1440).forEach { assertEquals(it, customTimerMinutes(it.toString())) }
    }

    @Test fun backRestoresOnCommitAndCancellation() {
        val events = mutableListOf<String>()
        val handler = FingerBackCallback({ 1000 }, { events.add(it.toString()) },
            { events.add("reset") }, { events.add("back"); events.add("reset") })
        fun event(x: Float) = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT,
            touchX = x, touchY = 50f, progress = 1f)
        handler.onBackStarted(event(4f))
        handler.onBackProgressed(event(204f))
        handler.onBackProgressed(event(904f))
        handler.onBackCompleted()
        assertEquals(listOf("0.2", "0.9", "back", "reset"), events)
        events.clear()
        handler.onBackStarted(event(4f))
        handler.onBackProgressed(event(404f))
        handler.onBackCancelled()
        handler.onBackProgressed(event(904f))
        assertEquals(listOf("0.4", "reset"), events)
    }
}
