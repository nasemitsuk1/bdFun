package com.aritxonly.bdfun

import android.os.Bundle
import com.aritxonly.bdfun.input.setContent
import androidx.activity.enableEdgeToEdge
import com.aritxonly.bdfun.ui.OnboardingScreen
import com.aritxonly.bdfun.ui.TeakBareTheme

// 兼容旧版主题包匹配的真实组件名。直接运行主页，不启动中转页。
class TermsActivity : MainActivity()

/** 只从设置里主动重看引导时使用。 */
class OnboardingPreviewActivity : BdFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.ensure(applicationContext)
        enableEdgeToEdge()
        showOnboarding(AppGraph.settings, onAccept = { finish() }, onExit = { finish() })
    }
}

internal fun BdFunActivity.showOnboarding(
    settings: com.aritxonly.bdfun.data.SettingsStore, onAccept: () -> Unit, onExit: () -> Unit,
) {
    setContent {
        TeakBareTheme(settings = settings) { _, _ ->
            OnboardingScreen(
                indexed = settings.indexed,
                onBasicSettings = AppGraph::refreshRemoteSettings,
                onAccept = {
                    settings.onboardingAcked = true
                    settings.termsAckedVersion = BuildConfig.VERSION_NAME
                    onAccept()
                },
                onExit = onExit,
            )
        }
    }
}
