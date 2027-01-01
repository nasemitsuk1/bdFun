package com.aritxonly.bdfun.infra.bili

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoMusicMapperTest {
    @Test fun detailRequestUsesOnlyPositiveVideoContext() {
        assertEquals(mapOf("music_id" to "MA123", "relation_from" to "bgm_page"), videoMusicDetailParams("MA123", 0, -1))
        assertEquals(mapOf("music_id" to "MA123", "relation_from" to "bgm_page", "aid" to "4", "cid" to "5"), videoMusicDetailParams("MA123", 4, 5))
    }

    @Test fun mapsDetailAndRecommendations() {
        // 字段形状来自 BiliPai BgmDetailPolicyTest 与公开响应模型。
        val detail = mapVideoMusicDetail(JSONObject("""{"music_title":"Ocean","origin_artist_list":"Pat","album":"Dance","music_publish":"2014-01-01","artists_list":[{"mid":123,"name":"Pat","identity":"演唱者"}],"wish_listen":true,"wish_count":6,"mv_bvid":"BV123","mv_cid":321,"music_comment":{"oid":9876,"nums":13,"page_type":47}}"""))
        assertEquals("Ocean", detail.title)
        assertEquals("Pat", detail.originArtistList)
        assertEquals(123L, detail.artists.single().mid)
        assertEquals(6, detail.stats.wishCount)
        assertEquals(true, detail.wishListen)
        assertEquals(9876L, detail.comments.oid)
        assertEquals(47, detail.comments.pageType)
        val videos = mapVideoMusicVideos(JSONObject("""{"list":[{"aid":4,"bvid":"BV123","cid":5,"cover":"image","title":"video","mid":6,"up_nick_name":"up","play":7,"danmu":8,"duration":9},{"bvid":"BV123","cid":5},{"bvid":""}]}"""))
        assertEquals(1, videos.size)
        assertEquals(5L, videos.single().cid)
        assertEquals("up", videos.single().ownerName)
        assertEquals(8L, videos.single().danmaku)
    }

    @Test fun wishFormUsesDocumentedStates() {
        assertEquals(mapOf("music_id" to "MA1", "state" to "1", "csrf" to "token"), videoMusicWishFields("MA1", true, "token"))
        assertEquals("2", videoMusicWishFields("MA1", false, "token")["state"])
        assertEquals(false, mapVideoMusicDetail(JSONObject()).wishListen)
    }

    @Test fun mapsRealHeatPointsAndIgnoresMalformedData() {
        val detail = mapVideoMusicDetail(JSONObject("""{"hot_song_heat":{"song_heat":[{"date":300,"heat":12},{"date":100,"heat":0},{"date":200},{"date":0,"heat":3},{"date":400,"heat":"bad"}]}}"""))
        assertEquals(listOf(100L, 300L), detail.heatTrend.map { it.date })
        assertEquals(listOf(0L, 12L), detail.heatTrend.map { it.heat })
        assertEquals(emptyList<Any>(), mapVideoMusicDetail(JSONObject()).heatTrend)
    }

    @Test fun acceptsMusicIdFromLinkWithoutRequestingThePage() {
        val data = JSONObject("""{"list":[{"music_title":"曲目","jump_url":"https://music.bilibili.com/h5/music-detail?aid=1&music_id=MA%2B1#top","mv_cover":"art"}]}""")
        val song = mapVideoMusic(data, 1, 2).single()
        assertEquals("MA+1", song.id)
        assertEquals("art", song.cover)
    }

    @Test fun mapsListAndBuildsFallbackDetailLink() {
        val data = JSONObject("""{"list":[{"music_id":"123","music_title":"曲名","actor":"歌手","cover":"cover"},{"music_title":"有链接","jump_url":"https://example.com/song"},{"music_id":"2"}]}""")
        val result = mapVideoMusic(data, 4, 5)
        assertEquals(2, result.size)
        assertEquals("曲名", result[0].title)
        assertEquals("歌手", result[0].actor)
        assertEquals("cover", result[0].cover)
        assertEquals(4L, result[0].aid)
        assertEquals(5L, result[0].cid)
        assertEquals("https://music.bilibili.com/h5/music-detail?music_id=123&cid=5&aid=4&na_close_hide=1&isMulti=1", result[0].jumpUrl)
        assertEquals("https://example.com/song", result[1].jumpUrl)
    }
}
