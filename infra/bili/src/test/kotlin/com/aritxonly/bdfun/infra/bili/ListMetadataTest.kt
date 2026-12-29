package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.infra.bili.mapper.mapAppSubmissions
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ListMetadataTest {
    @Test fun followInfoOnlyUsesFieldsPresentInTheList() {
        val card = requireNotNull(JSONObject("""{"season_id":1,"publish":{"pub_time_show":"2026年1月1日"},
            "areas":[{"name":"中国大陆"}],"styles":["日常","搞笑"],"progress":"看到第2话"}""").toBangumiCard())
        assertEquals("中国大陆", card.areas)
        assertEquals("日常 / 搞笑", card.styles)
        assertEquals("2026年1月1日", card.premiere)
        assertEquals("看到第2话", card.watchProgress)
        assertEquals("", JSONObject("""{"season_id":2}""").toBangumiCard()?.styles)
    }

    @Test fun archiveHistoryStaysSeparateFromDurationAndResumePosition() {
        val rows = mapAppSubmissions(JSONObject("""{"has_next":false,"item":[
            {"param":"1","bvid":"BV1","duration":200,"history":{"progress":25,"duration":100}},
            {"param":"2","bvid":"BV2","duration":120,"history":{"progress":-1}},
            {"param":"3","bvid":"BV3","duration":150}]}"""), 8)
        assertEquals(listOf(0.25f,1f,null), rows.map { it.extras.submissionProgress })
        assertEquals(200, rows.first().duration)
        assertEquals(0L, rows.first().startPositionMs)
        assertTrue(rows.last().extras.lastSubmission)
    }
}
