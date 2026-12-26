package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoViewerMotionTest {
    @Test fun blurSamplesCoverOddEdgesAndAvoidOverflow() {
        assertEquals(1, blurSampleSize(0, 4))
        assertEquals(305, blurSampleSize(1220, 4))
        assertEquals(306, blurSampleSize(1221, 4))
        assertEquals(1073741824, blurSampleSize(Int.MAX_VALUE, 2))
    }

    @Test fun opaqueBackdropSkipsTheSpringTailButRespectsDrag() {
        assertEquals(0f, PhotoViewerMotion.backdrop(0f, 0f), 0f)
        assertEquals(1f, PhotoViewerMotion.backdrop(.8f, 0f), 0f)
        assertEquals(.65f, PhotoViewerMotion.backdrop(1f, .35f), .001f)
        assertEquals(0f, PhotoViewerMotion.backdrop(.5f, 1f), 0f)
    }

    @Test fun thumbnailSpringUsesSeparateExitAndFastAlpha() {
        val motion = com.aritxonly.bdfun.Scale203
        assertEquals(0f, motion.fade(-0.01f), 0f)
        assertTrue(motion.fade(0.1f) > 0.98f)
        assertTrue(motion.travel(0.1f, false) > motion.travel(0.1f, true))
    }


    @Test
    fun endpointsAreExact() {
        assertEquals(0f, PhotoViewerMotion.progressAt(0f, PhotoViewerMotion.OpenDurationMs), 0f)
        assertEquals(1f, PhotoViewerMotion.progressAt(400f, PhotoViewerMotion.OpenDurationMs), 0f)
        assertEquals(1f, PhotoViewerMotion.progressAt(500f, PhotoViewerMotion.OpenDurationMs), 0f)
    }

    @Test
    fun disabledAnimationJumpsToEnd() {
        assertEquals(1f, PhotoViewerMotion.progressAt(1f, 0L), 0f)
    }

    @Test
    fun curveIsMonotonicAndNeverExceedsOne() {
        var previous = 0f
        for (ms in 0..PhotoViewerMotion.OpenDurationMs.toInt()) {
            val value = PhotoViewerMotion.progressAt(ms.toFloat(), PhotoViewerMotion.OpenDurationMs)
            assertTrue("ms=$ms value=$value", value >= previous - 0.0001f)
            assertTrue("ms=$ms value=$value", value <= 1f)
            previous = value
        }
    }

    @Test
    fun frontLoadsMostOfTheDistance() {
        // 搜索那套弹簧前段很快：一半时长已经走完八成以上，这是和线性/AccelerateDecelerate 的关键区别。
        val third = PhotoViewerMotion.progressAt(133f, PhotoViewerMotion.OpenDurationMs)
        val half = PhotoViewerMotion.progressAt(200f, PhotoViewerMotion.OpenDurationMs)
        assertTrue("third=$third", third > 0.58f)
        assertTrue("half=$half", half > 0.82f)
        // 后段逐渐收住，最后 50ms 只补最后一点。
        val last = PhotoViewerMotion.progressAt(350f, PhotoViewerMotion.OpenDurationMs)
        assertTrue("last=$last", last > 0.98f)
    }

    @Test
    fun closeUsesTheSameCurveAtANarrowerWindow() {
        val closeMid = PhotoViewerMotion.progressAt(150f, PhotoViewerMotion.CloseDurationMs)
        val openMid = PhotoViewerMotion.progressAt(150f, PhotoViewerMotion.OpenDurationMs)
        assertTrue("closeMid=$closeMid", closeMid > 0.7f)
        assertTrue("close should be ahead of open at the same elapsed time", closeMid > openMid)
    }
}
