package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.core.application.identity
import com.aritxonly.bdfun.core.model.cache.CachedVideo
import com.aritxonly.bdfun.core.model.video.PlayInfo

/** 重试时跳过播放预加载缓存，避免再次使用旧的签名地址。 */
internal suspend fun AppContainer.refreshCacheSource(entry: CachedVideo): PlayInfo {
    val owner = sessionController.identity
    val detail = if (entry.video.epId > 0) api.pgcVideoDetail(entry.video.epId) else api.view(entry.bvid)
    check(detail.bvid == entry.bvid && (detail.cid == entry.cid || detail.pages.any { it.cid == entry.cid })) {
        "原分集不可用，请回到视频页重新选择"
    }
    val info = api.playInfo(detail, entry.qualityId, entry.cid, entry.durationSec,
        settings.codecPreference, settings.cdnService)
    check(sessionController.identity == owner) { "账号已切换，请重新下载" }
    return info
}
