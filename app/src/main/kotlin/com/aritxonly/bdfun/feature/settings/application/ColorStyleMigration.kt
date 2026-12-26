package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.AppearanceSettings
import com.aritxonly.bdfun.core.domain.SettingsPreferences

internal fun SettingsPreferences.readColorStyle(): Int {
    val systemStyle = AppearanceSettings.SYSTEM_DYNAMIC_COLOR
    val stored = getInt("color_style", 0).takeIf { it in 0..systemStyle } ?: 0
    if (!contains("dynamic_color")) return stored
    val migrated = if (getBoolean("dynamic_color", false)) systemStyle else stored
    // 同一次写入清理旧开关，之后选择其他色板时升级逻辑不会再覆盖它。
    edit().putInt("color_style", migrated).remove("dynamic_color").apply()
    return migrated
}
