package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.model.video.SubtitleCue
import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleTimingTest {
    @Test fun overlappingCuesAndExactEndUseTheirOriginalTimes() {
        val cues = listOf(SubtitleCue(1000, 1600, "one"), SubtitleCue(1500, 2000, "two"))
        val index = SubtitleTimeIndex(cues)
        assertEquals("one\ntwo", index.textAt(1500))
        assertEquals("two", index.textAt(1600))
        assertEquals("", index.textAt(2000))
        assertEquals("one", index.textAt(1000))
        assertEquals("", index.textAt(999))
    }
}
