package com.aritxonly.bdfun.design

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardRadiusTest {
    private fun cardRadiusDp(base: Float, width: Float, height: Float, level: CardLevel): Float =
        AdaptiveCardShape(base.dp, level).radius(Size(width, height), Density(1f))

    @Test fun cachedTargetStillClampsEachOutlineAndRecoversWhenResized() {
        val shape = AdaptiveCardShape(22.dp, CardLevel.Outer)
        val density = Density(2f)
        assertEquals(22f, shape.radius(IntSize(160, 220), density), 0f)
        assertEquals(12.5f, shape.radius(IntSize(64, 220), density), 0f)
        assertEquals(22f, shape.radius(IntSize(160, 220), density), 0f)
    }

    @Test fun sameLevelKeepsItsRadiusAcrossLayoutsAndContentHeights() {
        for ((width, height) in listOf(
            366f to 310f, 178f to 182f, 342f to 192.375f, 150f to 84.375f,
            96f to 96f, 103f to 103f, 360f to 56f, 360f to 900f,
        )) {
            assertRadius(22f, width, height, CardLevel.Outer)
            assertRadius(17.5f, width, height, CardLevel.Inner)
            assertRadius(14f, width, height, CardLevel.Nested)
        }
    }

    @Test fun globalRadiusAppliesToEverySizeAndLevel() {
        for (short in listOf(56f, 96f, 256f, 400f)) {
            assertEquals(16f, cardRadiusDp(16f, 400f, short, CardLevel.Outer), 0f)
            assertEquals(13f, cardRadiusDp(16f, 400f, short, CardLevel.Inner), 0f)
            assertEquals(10f, cardRadiusDp(16f, 400f, short, CardLevel.Nested), 0f)
        }
    }

    @Test fun measuredPixelsUseLayoutDensityAndDetachedAnchorIsSquare() {
        val shape = AdaptiveCardShape(22.dp, CardLevel.Inner)
        for (scale in 1..4) {
            val density = Density(scale.toFloat())
            assertEquals(17.5f, shape.radius(IntSize(150 * scale, 84 * scale), density), 0f)
            assertEquals(0f, shape.radiusPx(null, density), 0f)
        }
    }

    @Test fun detachedMediaKeepsInnerWhileAnIndependentCardStartsAtOuter() {
        assertEquals(CardLevel.Outer, childCardLevel(null))
        assertEquals(CardLevel.Inner, childCardLevel(null, media = true))
        for (parent in CardLevel.entries) {
            assertEquals(parent.child, childCardLevel(parent))
            assertEquals(parent.child, childCardLevel(parent, media = true))
        }
    }

    @Test fun automaticAndExplicitRadiiMatchForEveryLayer() {
        for (size in listOf(32f, 64f, 128f, 320f)) {
            var parent: CardLevel? = null
            for (explicit in listOf(CardLevel.Outer, CardLevel.Inner, CardLevel.Nested, CardLevel.Nested)) {
                val automatic = childCardLevel(parent)
                assertEquals(cardRadiusDp(22f, size, 200f, explicit), cardRadiusDp(22f, size, 200f, automatic), 0f)
                parent = automatic
            }
        }
    }

    @Test fun levelSaturatesAtSecondInset() {
        assertEquals(CardLevel.Inner, CardLevel.Outer.child)
        assertEquals(CardLevel.Nested, CardLevel.Inner.child)
        assertEquals(CardLevel.Nested, CardLevel.Nested.child)
    }

    @Test fun onlyVerySmallBoundsLimitTheLevelRadius() {
        assertRadius(22f, 55f, 360f, CardLevel.Outer)
        assertRadius(21.5f, 54f, 360f, CardLevel.Outer)
        assertRadius(17.5f, 44f, 360f, CardLevel.Inner)
        assertRadius(14f, 35f, 360f, CardLevel.Nested)
        assertRadius(12.5f, 32f, 360f, CardLevel.Outer)
        assertRadius(12.5f, 32f, 360f, CardLevel.Inner)
    }

    @Test fun zeroAndInvalidBoundsAreSquare() {
        assertEquals(0f, cardRadiusDp(0f, 100f, 100f, CardLevel.Outer), 0f)
        assertEquals(0f, cardRadiusDp(Float.NaN, 100f, 100f, CardLevel.Outer), 0f)
        for (width in listOf(-1f, 0f, Float.NaN, Float.POSITIVE_INFINITY)) assertRadius(0f, width, 100f, CardLevel.Inner)
    }

    @Test fun largerCardsAndShallowerLevelsNeverReduceRadius() {
        for (base in listOf(0f, 10f, 22f, 36f)) {
            for (side in 1..600) {
                val s = side.toFloat()
                val radii = CardLevel.entries.map { level ->
                    val radius = cardRadiusDp(base, s, 640f, level)
                    assertEquals(radius, cardRadiusDp(base, 640f, s, level), 0f)
                    assertTrue(radius >= cardRadiusDp(base, s - 1, 640f, level))
                    assertTrue(radius <= s * 0.4f)
                    assertEquals(0f, radius % 0.5f, 0f)
                    radius
                }
                assertTrue(radii[0] >= radii[1] && radii[1] >= radii[2])
            }
        }
    }

    private fun assertRadius(expected: Float, width: Float, height: Float, level: CardLevel) {
        assertEquals(expected, cardRadiusDp(22f, width, height, level), 0f)
    }
}
