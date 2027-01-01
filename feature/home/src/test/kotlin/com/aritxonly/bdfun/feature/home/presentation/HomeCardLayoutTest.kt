package com.aritxonly.bdfun.feature.home.presentation

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeCardLayoutTest {
    @Test fun onlyCompactSmallCardsUseTwoColumnStyle() {
        assertEquals(HomeCardLayout.TwoColumn, homeCardLayout(false, 399.dp))
        assertEquals(HomeCardLayout.TwoColumn, homeCardLayout(false, 599.dp))
        assertEquals(HomeCardLayout.Adaptive, homeCardLayout(false, 600.dp))
        assertEquals(HomeCardLayout.Adaptive, homeCardLayout(false, 1200.dp))
    }

    @Test fun largeCardsKeepTheirStyleAtEveryColumnCount() {
        for (width in listOf(399, 599, 600, 900, 1200)) {
            assertEquals(HomeCardLayout.Large, homeCardLayout(true, width.dp))
        }
    }
}
