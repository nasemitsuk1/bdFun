package com.aritxonly.bdfun

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.compose.ui.graphics.toArgb
import com.aritxonly.bdfun.core.domain.AppearanceSettings

/** 维护卡片转场和返回手势。 */
abstract class OneTakeActivity : BdFunActivity(), com.aritxonly.bdfun.ui.OneTakeBackTarget {
    override fun previewBack(progress: Float) {
        if (AppGraph.settings.animationsEnabled && AppGraph.settings.predictiveBackEnabled) {
            transition203?.preview(progress)
        }
    }

    override fun stopPreview() { transition203?.restorePreview() }


    private var transition203: XiaomiTransition? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.ensure(applicationContext)
        if (savedInstanceState == null) transition203 = XiaomiTransition.consume(this)
        syncOneTakeWindowBackground()
    }

    override fun onResume() {
        super.onResume()
        syncOneTakeWindowBackground()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncOneTakeWindowBackground()
    }

    internal fun usesDarkPageTheme(): Boolean = when (AppGraph.settings.darkMode) {
        1 -> false
        2 -> true
        else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    internal fun oneTakeWindowBackgroundColor(): Int {
        val dark = usesDarkPageTheme()
        val primary = if (AppGraph.settings.colorStyle == AppearanceSettings.SYSTEM_DYNAMIC_COLOR) {
            systemPrimary(this)
        } else null
        val background = primary?.let {
            com.aritxonly.bdfun.design.SystemMaterialPalette(it).material(dark).background
        } ?: appPageBackground(dark)
        return background.toArgb()
    }

    internal fun syncOneTakeWindowBackground() {
        // 转场边缘会露出窗口底色。
        val color = oneTakeWindowBackgroundColor()
        if ((window.decorView.background as? ColorDrawable)?.color != color) {
            window.setBackgroundDrawable(ColorDrawable(color))
        }
    }

    override fun finish() {
        syncOneTakeWindowBackground()
        if (transition203?.close { finishNow() } != true) super.finish()
    }

    override fun onDestroy() {
        transition203?.dispose()
        transition203 = null
        super.onDestroy()
    }

    internal fun finishWithoutOneTake() { finishNow() }

    private fun finishNow() {
        super.finish()
        if (transition203 != null) overridePendingTransition(0, 0)
    }
}
