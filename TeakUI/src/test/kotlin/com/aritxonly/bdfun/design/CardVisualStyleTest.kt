package com.aritxonly.bdfun.design

import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.theme.TeakStyle
import org.junit.Assert.assertSame
import org.junit.Test

class CardVisualStyleTest {
    @Test fun surfaceStyleUsesClassicRectangleAndPreservesModernShape() {
        val shape = AdaptiveCardShape(22.dp, CardLevel.Outer)
        assertSame(RectangleShape, cardSurfaceShape(TeakStyle.Classic.design, shape))
        assertSame(shape, cardSurfaceShape(TeakStyle.Official.design, shape))
        assertSame(shape, cardSurfaceShape(TeakStyle.HyperOs4.design, shape))
    }
}
