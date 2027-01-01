package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PortraitLiftTest {
    @Test fun boundsLiftByScreenHeightLetterboxAndDensityLimit() {
        assertEquals(56, portraitLiftPx(400, 900, 16f / 9f, 56f))
        assertEquals(49, portraitLiftPx(360, 700, 16f / 9f, 56f))
        assertEquals(15, portraitLiftPx(600, 620, 1.2f, 56f))
    }

    @Test fun ignoresPortraitSquareUnknownAndLandscapeScreens() {
        for (ratio in listOf(null, 0.56f, 1f, Float.NaN)) {
            assertEquals(0, portraitLiftPx(400, 800, ratio, 56f))
        }
        assertEquals(0, portraitLiftPx(800, 400, 1.78f, 56f))
    }
}
