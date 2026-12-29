package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.core.common.biliImageThumbUrl
import com.aritxonly.bdfun.core.model.pgc.SearchPgcItem
import com.aritxonly.bdfun.core.model.video.*
import com.aritxonly.bdfun.core.model.library.*
import com.aritxonly.bdfun.core.model.user.*
import com.aritxonly.bdfun.core.domain.SearchHotWord
import com.aritxonly.bdfun.core.domain.relationNextPage
import com.aritxonly.bdfun.infra.bili.biliImage as image
import com.aritxonly.bdfun.infra.bili.biliAvatar as avatar
import com.aritxonly.bdfun.infra.bili.parseBiliDurationText as parseDurationText
import org.json.JSONObject

internal fun mapMentionUsers(data: JSONObject): List<SearchUser> = data.optJSONArray("groups").objects()
    .flatMap { it.optJSONArray("items").objects() }
    .mapNotNull { item ->
        val mid = item.optString("uid").toLongOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
        val name = item.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        SearchUser(mid, name, item.optString("face"), "", fans = item.optLong("fans"),
            vip = com.aritxonly.bdfun.infra.bili.activeMembership(item))
    }
    .distinctBy { it.mid }

internal fun mapSearchSuggestions(root: JSONObject, cleanHtml: (String) -> String): List<String> =
    root.optJSONObject("result")
        ?.optJSONArray("tag")
        .objects()
        .mapNotNull { item ->
            item.s("term")
                .ifBlank { cleanHtml(item.s("name")) }
                .takeIf { it.isNotBlank() }
        }
        .distinct()
        .take(8)

/** 热搜：关键词 + 展示名 + 词条末尾的小标（B 站下发的 PNG，如「独家」）。 */
internal fun mapSearchDiscovery(data: JSONObject): List<SearchHotWord> {
    val list = data.optJSONObject("trending")?.optJSONArray("list")
    val out = ArrayList<SearchHotWord>()
    if (list != null) {
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            val word = item.optString("keyword")
            if (word.isBlank()) continue
            out.add(
                SearchHotWord(
                    keyword = word,
                    showName = item.optString("show_name").ifBlank { word },
                    icon = item.optString("icon"),
                ),
            )
        }
    }
    return out
}

internal fun mapHotwordSearch(root: JSONObject): List<SearchHotWord> {
    val array = root.optJSONArray("data") ?: return emptyList<SearchHotWord>()
    val result = ArrayList<SearchHotWord>(array.length())
    for (i in 0 until array.length()) {
        val item = array.optJSONObject(i) ?: continue
        val word = item.optString("keyword").ifBlank { item.optString("name") }
        if (word.isNotBlank()) result.add(SearchHotWord(keyword = word))
    }
    return result
}

internal fun mapSearchVideos(data: JSONObject, cleanHtml: (String) -> String): List<VideoItem> =
    data.optJSONArray("result").objects().mapNotNull { item ->
        val bvid = item.s("bvid")
        if (bvid.isBlank()) return@mapNotNull null
        VideoItem(
            bvid = bvid,
            aid = item.l("aid"),
            title = cleanHtml(item.s("title")),
            cover = image(item.s("pic"), 420),
            ownerName = cleanHtml(item.s("author")),
            ownerFace = "",
            ownerMid = item.l("mid"),
            play = item.s("play").toLongOrNull() ?: 0,
            danmaku = item.s("danmaku").toLongOrNull() ?: 0,
            duration = parseDurationText(item.s("duration")),
            pubdate = item.l("pubdate"),
            extras = VideoItemExtras(isCharge = item.hasChargeBadge()),
        )
    }

internal fun mapSearchUsers(data: JSONObject, cleanHtml: (String) -> String): List<SearchUser> =
    data.optJSONArray("result").objects().mapNotNull { item ->
        val mid = item.l("mid")
        if (mid <= 0L) return@mapNotNull null
        SearchUser(
            mid = mid,
            name = cleanHtml(item.s("uname")),
            // 头像必须按 1:1 裁切；沿用视频封面的 16:9 @..._1c 会把头像上下切掉。
            face = avatar(item.s("upic"), 160),
            sign = cleanHtml(item.s("usign")),
            fans = item.s("fans").toLongOrNull() ?: 0,
            videos = item.s("videos").toLongOrNull() ?: 0,
            level = item.optInt("level", 0),
            officialType = item.optJSONObject("official_verify")?.optInt("type", -1) ?: -1,
            vip = com.aritxonly.bdfun.infra.bili.activeMembership(item),
            officialDesc = cleanHtml(item.optJSONObject("official_verify")?.optString("desc").orEmpty()),
            relatedVideos = mapSearchVideos(JSONObject().put("result", item.optJSONArray("res")), cleanHtml),
        )
    }

/** 番剧/影视搜索：`data.result[]` 是 PGC 卡片，不是 VideoItem。 */
private fun searchPgcVipBadge(item: JSONObject): String {
    fun vip(text: String) = text.contains("大会员") || text == "会员专享"
    val member = vip(item.optJSONObject("badge_info")?.s("text").orEmpty()) || vip(item.s("badge")) ||
        item.optJSONArray("badges").objects().any { vip(it.s("text")) }
    return if (member) "大会员" else ""
}

internal fun mapSearchPgc(data: JSONObject, cleanHtml: (String) -> String): List<SearchPgcItem> =
    data.optJSONArray("result").objects().mapNotNull { item ->
        val seasonId = item.l("season_id")
        if (seasonId <= 0L) return@mapNotNull null
        val score = item.optJSONObject("media_score")?.optString("score").orEmpty()
        SearchPgcItem(
            seasonId = seasonId,
            title = cleanHtml(item.s("title")),
            // 番剧和影视是竖版海报，普通视频缩略图会在 CDN 端先裁成 16:9。
            cover = biliImageThumbUrl(item.s("cover"), 360),
            typeName = item.s("season_type_name"),
            areas = item.s("areas"),
            styles = item.s("styles"),
            indexShow = item.s("index_show"),
            score = score,
            pubdate = item.l("pubtime"),
            desc = cleanHtml(item.s("desc")),
            presentation = com.aritxonly.bdfun.core.model.pgc.SearchPgcPresentation(
                votes = item.optJSONObject("media_score")?.optLong("user_count") ?: 0L,
                badge = searchPgcVipBadge(item),
                followed = listOf("is_follow", "is_followed").firstOrNull { !item.isNull(it) }
                    ?.let { item.optBoolean(it) || item.optInt(it) == 1 },
            ),
        )
    }

/**
 * 搜索发现：`data.list[]` 里 `keyword` 是搜索词、`show_name` 是展示文案。
 * 同一份响应里会出现重复词，这里去重并保留首次出现顺序（与原展示一致）。
 */
internal fun mapSearchRecommend(data: JSONObject): List<String> {
    val array = data.optJSONArray("list") ?: return emptyList()
    val out = LinkedHashSet<String>()
    for (i in 0 until array.length()) {
        val item = array.optJSONObject(i) ?: continue
        val word = item.s("keyword").ifBlank { item.s("show_name") }
        if (word.isNotBlank()) out.add(word)
    }
    return out.toList()
}

internal fun mapDiscoverySquare(root: JSONObject): List<String> {
    val sections = root.optJSONArray("data") ?: return emptyList()
    for (index in 0 until sections.length()) {
        val section = sections.optJSONObject(index) ?: continue
        if (section.s("type") == "recommend") return mapSearchRecommend(section.optJSONObject("data") ?: continue)
    }
    return emptyList()
}

internal fun mapHotSearch(data: JSONObject): List<String> =
    data.optJSONObject("trending")?.optJSONArray("list").objects()
        ?.mapNotNull { it.s("keyword").takeIf(String::isNotBlank) }
        .orEmpty()

internal fun mapPopularSearchUsers(data: JSONObject, cleanHtml: (String) -> String): List<SearchUser> =
    data.optJSONArray("result").objects()
        .filter { it.optString("result_type") == "bili_user" }
        .flatMap { group -> mapSearchUsers(JSONObject().put("result", group.optJSONArray("data")), cleanHtml) }
