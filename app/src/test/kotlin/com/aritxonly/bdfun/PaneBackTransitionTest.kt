package com.aritxonly.bdfun.ui

import androidx.navigationevent.NavigationEvent
import com.aritxonly.bdfun.paneBackProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class PaneBackTransitionTest {
    @Test fun physicalDistanceWinsEvenAfterSystemProgressSaturates() {
        for (edge in listOf(NavigationEvent.EDGE_LEFT, NavigationEvent.EDGE_RIGHT)) {
            val origin = if (edge == NavigationEvent.EDGE_LEFT) 8f else 992f
            val sign = if (edge == NavigationEvent.EDGE_LEFT) 1 else -1
            fun event(px: Int) = NavigationEvent(touchX = origin + sign * px, touchY = 500f,
                swipeEdge = edge, progress = 1f)
            for (px in listOf(0, 100, 350, 100, 0)) {
                assertEquals(px / 1000f, paneBackProgress(event(0), event(px), 1000), .0001f)
            }
            assertEquals(.2f, paneBackProgress(event(0), event(100), 500), .0001f)
        }
    }
}
