package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.infra.bili.mapRecentLikes
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class FeedDiscoveryContractTest {
    @Test fun collectedSeasonsExcludeOtherFolderTypesAndInvalidVideos() {
        val data = JSONObject("""{"list":[{"id":1,"type":11},{"id":2,"type":21,"title":"合集"}],
            "info":{"media_count":21},"medias":[{"bvid":"BV1"},{"bvid":""}]}""")
        assertEquals(2L, com.aritxonly.bdfun.infra.bili.mapSubscriptionFolders(data).single().id)
        assertEquals("BV1", com.aritxonly.bdfun.infra.bili.mapFirstSeasonVideo(data)?.bvid)
        assertNull(com.aritxonly.bdfun.infra.bili.mapFirstSeasonVideo(JSONObject("""{"medias":[{"bvid":""}]}""")))
    }

    @Test fun pgcScoreAndFollowState() {
        val data = JSONObject("""{"result":[{"season_id":12,"badges":[{"text":"番剧"},{"text":"大会员"}],"media_score":{"score":9.8,"user_count":3738},"is_follow":1}]}""")
        val item = mapSearchPgc(data) { it }.single()
        assertEquals("9.8", item.score)
        assertEquals(3738L, item.votes)
        assertEquals("大会员", item.badge)
        val ordinary = JSONObject("""{"result":[{"season_id":13,"badge":"影视","cover":"//img.example/poster.jpg?v=2"}]}""")
        val poster = mapSearchPgc(ordinary) { it }.single()
        assertEquals("", poster.badge)
        assertEquals("https://img.example/poster.jpg@360w.webp?v=2", poster.cover)
        assertEquals(true, item.followed)
    }

    @Test fun discoverySkipsTrendingAndDeduplicatesWords() {
        val body = JSONObject("""{"data":[{"type":"trending"},{"type":"recommend","data":{"list":[
            {"keyword":"a","show_name":"b"},{"show_name":"a"},{"show_name":"c"},{}
        ]}}]}""")
        assertEquals(listOf("a", "c"), mapDiscoverySquare(body))
        assertTrue(mapDiscoverySquare(JSONObject()).isEmpty())
    }

    @Test fun likeArcUsesNumericParamAndSkipsUnplayableItems() {
        val data = JSONObject("""{"item":[{},{"param":"170001","title":"abc","duration":70}]}""")
        val video = mapRecentLikes(data).single()
        assertEquals("BV17x411w7KC", video.bvid)
        assertEquals(170001L, video.aid)
        assertEquals(70, video.duration)
    }

    @Test fun popularRowsOnlyNeedPlayCount() {
        val data = JSONObject("""{"list":[{"bvid":"BVabc","stat":{"view":121,"danmaku":10}}]}""")
        val row = readPopularPage(data, playOnly = true).videos.single()
        assertEquals(121L, row.play)
        assertEquals(0L, row.danmaku)
    }

    @Test fun chargeBadgeCanComeFromRightsOrExclusiveFlag() {
        assertTrue(JSONObject("""{"rights":{"is_charging":1}}""").hasChargeBadge())
        assertTrue(JSONObject("""{"is_upower_exclusive":true}""").hasChargeBadge())
        assertFalse(JSONObject("""{"rights":{"is_charging":0}}""").hasChargeBadge())
    }
}
