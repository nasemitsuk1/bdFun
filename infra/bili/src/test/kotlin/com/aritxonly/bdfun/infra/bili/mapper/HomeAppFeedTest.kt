package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.infra.bili.homeAppParams
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class HomeAppFeedTest {
    @Test fun appRequestAndPagingMatchStudy() {
        val first = homeAppParams(0)
        assertEquals("android_hd", first["mobi_app"])
        assertEquals("9170300", first["build"])
        assertEquals("9.17.0", JSONObject(first.getValue("statistics")).getString("version"))
        assertEquals("true", first["pull"])
        val next = homeAppParams(2)
        assertEquals("2", next["idx"])
        assertEquals("false", next["pull"])
        assertEquals("8", next["flush"])
    }

    @Test fun mixedFeedPreservesServerOrderWithoutAdsOrDisabledCards() {
        val data = JSONObject("""{"items":[
            {"card_goto":"av","param":"9"},
            {"card_goto":"av","param":"8","ad_info":{}},
            {"card_goto":"ad","param":"7"},
            {"card_goto":"av","param":"6","can_play":0},
            {"card_goto":"av","param":"3"}
        ]}""")
        assertEquals(listOf(9L,3L), mapAppRecommendations(data) { it }.items.map { it.aid })
    }
}
