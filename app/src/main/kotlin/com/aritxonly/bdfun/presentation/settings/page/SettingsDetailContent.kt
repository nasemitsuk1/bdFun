package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable

internal val settingsEmbeddedDestinations = setOf(SettingsDestination.Update, SettingsDestination.Help, SettingsDestination.Changelog,
    SettingsDestination.Credits, SettingsDestination.Donation, SettingsDestination.CustomPush)

internal fun settingsDetailTitle(destination: SettingsDestination): String = when (destination) {
    SettingsDestination.Update -> "检查更新"
    SettingsDestination.Help -> "帮助中心"
    SettingsDestination.Changelog -> "更新日志"
    SettingsDestination.Credits -> "引用"
    SettingsDestination.Donation -> "捐赠"
    SettingsDestination.CustomPush -> "FCM 自建推送"
    else -> error("不是内嵌设置页面")
}

@Composable
internal fun SettingsDetailContent(destination: SettingsDestination, onBack: () -> Unit) {
    when (destination) {
        SettingsDestination.Update -> com.aritxonly.bdfun.UpdateScreenRoute()
        SettingsDestination.Help -> HelpScreen()
        SettingsDestination.Changelog -> ChangelogScreen(onBack)
        SettingsDestination.Credits -> CreditsScreen()
        SettingsDestination.Donation -> DonationScreen()
        SettingsDestination.CustomPush -> CustomPushSettingsScreen()
        else -> error("不是内嵌设置页面")
    }
}
