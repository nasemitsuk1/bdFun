package com.aritxonly.bdfun.di

import android.content.Context
import android.os.SystemClock
import com.aritxonly.bdfun.BuildConfig
import com.aritxonly.bdfun.core.application.rollout.RemoteSettingsController
import com.aritxonly.bdfun.core.domain.rollout.RemoteSettingsCodec
import com.aritxonly.bdfun.data.BiliApi
import com.aritxonly.bdfun.data.SettingsStore
import com.aritxonly.bdfun.infra.bili.rollout.RepositorySettingsSource
import com.aritxonly.bdfun.infra.storage.rollout.AndroidRemoteSettingsStore
import com.aritxonly.bdfun.infra.storage.rollout.JsonRemoteSettingsCodec

internal fun createAppContainer(context: Context): AppContainer {
    val app = context.applicationContext
    val remoteSettings = createRemoteSettings(app)
    val hide = com.aritxonly.bdfun.core.domain.rollout.SettingExposure(visible = false)
    val localExposure = kotlinx.coroutines.flow.MutableStateFlow(
        com.aritxonly.bdfun.core.domain.rollout.SettingsExposure(
            mapOf(
                "design_style" to com.aritxonly.bdfun.core.domain.rollout.SettingExposure(visible = true),
                // 后台播放：屏蔽已禁用的画中画与唱片项
                "exit_video_control" to hide,
                "background_pip" to hide,
                "disc_breath_enabled" to hide,
                "disc_breath_cover_color" to hide,
                // 关于页：仅保留顶部 Logo、开发者、版本信息
                "legacy_launcher_icon" to hide,
                "contributor_xubu" to hide,
                "contributor_maochenyu" to hide,
                "discussion" to hide,
                "qq_group" to hide,
                "help" to hide,
                "credits" to hide,
                "project" to hide,
                "logs" to hide,
            ),
        ),
    )
    return AppContainer(BiliApi(app), SettingsStore(app, localExposure), app, remoteSettings)
}

private fun createRemoteSettings(context: Context): RemoteSettingsController {
    val json = JsonRemoteSettingsCodec()
    val codec = RemoteSettingsCodec { content ->
        json.decode(content)?.takeUnless {
            // 设计风格由整行显隐同时开放，避免单独下发 OriginUI 或 COUI 的选项。
            it.rules["design_style"]?.options != null || it.rollout?.rules?.get("design_style")?.options != null
        }
    }
    return RemoteSettingsController(
        RepositorySettingsSource(BuildConfig.REMOTE_SETTINGS_GITHUB_URL, BuildConfig.REMOTE_SETTINGS_GITEE_URL, codec),
        AndroidRemoteSettingsStore(context), codec, BuildConfig.VERSION_CODE,
        System::currentTimeMillis, SystemClock::elapsedRealtime,
    )
}
