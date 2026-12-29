package com.aritxonly.bdfun

import com.aritxonly.bdfun.ui.releaseVideoBrightness

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.compose.ui.graphics.toArgb
import com.aritxonly.bdfun.core.domain.AppearanceSettings

/** 为厂商 Activity 转场维护窗口背景和退出状态。 */
abstract class VendorTransitionActivity : BdFunActivity() {

    internal val returningToAnchor get() = false
    internal val oneTakeRunning get() = false

    internal fun afterOneTake(action: () -> Unit) = action()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.ensure(applicationContext)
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
        // 厂商合成器可能在 Compose 页面之外露出窗口底色。
        val color = oneTakeWindowBackgroundColor()
        if ((window.decorView.background as? ColorDrawable)?.color != color) {
            window.setBackgroundDrawable(ColorDrawable(color))
        }
    }

    override fun finish() {
        if (this is VideoActivity || this is LiveRoomActivity) window.releaseVideoBrightness()
        syncOneTakeWindowBackground()
        OplusOneTake.prepareFinish(this)
        super.finish()
    }

    override fun onDestroy() {
        OplusOneTake.targetDestroyed(this)
        super.onDestroy()
    }

    internal fun finishWithoutVendorTransition() { finishNow() }

    private fun finishNow() {
        super.finish()
    }
}
