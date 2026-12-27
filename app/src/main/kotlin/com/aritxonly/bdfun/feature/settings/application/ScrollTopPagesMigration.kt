package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SettingsPreferences
import com.aritxonly.bdfun.core.model.settings.allScrollTopPages

internal fun SettingsPreferences.migrateScrollTopPages(onUpdate: (Set<String>) -> Unit) {
    // 新增直播/番剧/评论区三个页面：老用户已存过页面集合，不会自动包含它们，迁移一次补上。
    if (!getBoolean("scroll_top_pages_v3", false)) {
        val stored = getStringSet("scroll_top_pages", null)
        val merged = (stored ?: allScrollTopPages) + setOf("live", "pgc", "comment")
        onUpdate(merged)
        edit()
            .putStringSet("scroll_top_pages", merged)
            .putBoolean("scroll_top_pages_v3", true)
            .apply()
    }
    // 视频详情简介页：同样只给已经存过集合的老用户补一次。
    if (!getBoolean("scroll_top_pages_v4", false)) {
        val stored = getStringSet("scroll_top_pages", null)
        if (stored != null) {
            val merged = stored + "video_detail"
            onUpdate(merged)
            edit().putStringSet("scroll_top_pages", merged).apply()
        }
        edit().putBoolean("scroll_top_pages_v4", true).apply()
    }
}
