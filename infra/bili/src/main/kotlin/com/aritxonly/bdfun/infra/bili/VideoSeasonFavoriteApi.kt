package com.aritxonly.bdfun.infra.bili

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun BiliApiContext.pgcFollowed(seasonId: Long): Boolean = withContext(Dispatchers.IO) {
    val root = rawRequest("/pgc/view/web/season/user/status", mapOf("season_id" to seasonId.toString()))
    check(root.optInt("code", -1) == 0) { "追番状态读取失败" }
    val status = root.getJSONObject("result")
    check(!status.isNull("follow")) { "追番状态缺失" }
    status.optInt("follow") == 1 || status.optBoolean("follow")
}

internal suspend fun BiliApiContext.setPgcFollowed(seasonId: Long, enabled: Boolean): Unit = withContext(Dispatchers.IO) {
    require(seasonId > 0)
    postRequest(if (enabled) "/pgc/web/follow/add" else "/pgc/web/follow/del",
        mapOf("season_id" to seasonId.toString(), "csrf" to csrf), tolerateEmptyBody = false)
    Unit
}

internal suspend fun BiliApiContext.seasonFavorite(bvid: String): Boolean = withContext(Dispatchers.IO) {
    val data = dataRequest("/x/web-interface/archive/relation", mapOf("bvid" to bvid))
    check(data.has("season_fav") && !data.isNull("season_fav")) { "合集订阅状态缺失" }
    data.getBoolean("season_fav")
}

internal suspend fun BiliApiContext.setSeasonFavorite(seasonId: Long, enabled: Boolean): Unit = withContext(Dispatchers.IO) {
    postRequest(if (enabled) "/x/v3/fav/season/fav" else "/x/v3/fav/season/unfav",
        mapOf("platform" to "web", "season_id" to seasonId.toString(), "csrf" to csrf))
    Unit
}
