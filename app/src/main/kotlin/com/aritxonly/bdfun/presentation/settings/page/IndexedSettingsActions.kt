package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.aritxonly.bdfun.BuildConfig
import com.aritxonly.bdfun.R
import com.aritxonly.bdfun.core.model.settings.Setting
import com.aritxonly.teakui.settings.TeakSettingsActionRow
import com.aritxonly.teakui.settings.TeakSettingsDropdownRow
import com.aritxonly.teakui.settings.TeakSettingsValueRow

/** 索引仅选择已注册动作，不能注入 Intent、URL 或执行代码。 */
@Composable
internal fun IndexedActionComponent(entry: Setting, runtime: SettingsPageRuntime) {
    when (entry.prefName) {
        "developer_aritx" -> DeveloperRow(entry.title, R.drawable.dev_artix, "https://github.com/AritxOnly", runtime.navigation.onDeveloper)
        "developer_teak" -> DeveloperRow(entry.title, R.drawable.dev_teak, "https://github.com/QxTeak", runtime.navigation.onDeveloper)
        "contributor_xubu" -> DeveloperRow(entry.title, R.drawable.contributor_xubu, "https://github.com/xu-bu", runtime.navigation.onDeveloper)
        "contributor_maochenyu" -> DeveloperRow(entry.title, R.drawable.contributor_maochenyu, "https://github.com/maochenyu-me", runtime.navigation.onDeveloper)
        "contributor_huocai250" -> DeveloperRow(entry.title, R.drawable.contributor_huocai250, "https://github.com/huocai250", runtime.navigation.onDeveloper)
        "contributor_fantasy529" -> DeveloperRow(entry.title, R.drawable.contributor_fantasy529, "https://github.com/Fantasy529", runtime.navigation.onDeveloper)
        "contributor_headcode_k" -> DeveloperRow(entry.title, R.drawable.contributor_headcode_k, "https://github.com/HeadCode-K", runtime.navigation.onDeveloper)
        "version" -> TeakSettingsValueRow(entry.title, BuildConfig.VERSION_NAME)
        "version_snapshot" -> TeakSettingsValueRow(entry.title, BuildConfig.SOURCE_REVISION)
        "build_time" -> TeakSettingsValueRow(entry.title, BuildConfig.BUILD_TIME)
        "custom_font" -> CustomFontRow(entry.title, runtime)
        "wallpaper_pick" -> TeakSettingsActionRow(entry.title,
            trailing = if (runtime.settings.splashWallpaper.isBlank()) "未设置" else "已设置",
            onClick = runtime.onPickWallpaper)
        "wallpaper_clear" -> TeakSettingsActionRow(entry.title) {
            runtime.settings.splashWallpaper = ""
            runtime.navigation.onNotify("已清除开屏壁纸")
        }
        "logout" -> TeakSettingsActionRow(entry.title, color = Color(0xFFE5484D), onClick = runtime.navigation.onLogout)
        else -> SettingsDestinationAction(entry, runtime)
    }
}

@Composable
private fun CustomFontRow(title: String, runtime: SettingsPageRuntime) {
    val hasCustom = runtime.settings.customFontPath.isNotBlank()
    val displayName = runtime.settings.customFontName.ifBlank { "自定义字体" }
    val options = if (hasCustom) listOf("跟随系统", displayName, "更换本地字体…")
        else listOf("跟随系统", "导入本地字体…")
    TeakSettingsDropdownRow(
        title = title,
        options = options,
        selected = if (hasCustom) 1 else 0,
        onSelected = { index ->
            when {
                index == 0 && hasCustom -> runtime.onClearFont()
                index == options.lastIndex -> runtime.onPickFont()
            }
        },
    )
}

@Composable
private fun SettingsDestinationAction(entry: Setting, runtime: SettingsPageRuntime) {
    val destination = when (entry.prefName) {
        "discussion" -> SettingsDestination.Discussion
        "qq_group" -> SettingsDestination.QqGroup
        "help" -> SettingsDestination.Help
        "onboarding" -> SettingsDestination.Onboarding
        "donation" -> SettingsDestination.Donation
        "credits" -> SettingsDestination.Credits
        "project" -> SettingsDestination.Project
        "live_preview" -> SettingsDestination.LivePreview
        "logs" -> SettingsDestination.Logs
        "custom_push" -> SettingsDestination.CustomPush
        else -> return
    }
    TeakSettingsActionRow(entry.title, trailing = when (entry.prefName) {
        "discussion" -> "Telegram 群"
        "qq_group" -> "QQ 群"
        "live_preview", "logs" -> "调试"
        "custom_push" -> "FCM"
        else -> ""
    }) { runtime.navigation.onAbout(destination) }
}
