package com.aritxonly.bdfun

import android.content.Context
import android.content.res.Resources
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.core.domain.AppearanceSettings
import com.aritxonly.bdfun.design.BdFunContainerRadius
import com.aritxonly.bdfun.design.BdFunPalette
import com.aritxonly.bdfun.design.SystemMaterialPalette
import com.aritxonly.bdfun.design.appMaterialColors
import com.aritxonly.bdfun.design.hyperDarkColors
import com.aritxonly.bdfun.design.hyperLightColors
import com.aritxonly.bdfun.design.withMaterialPalette
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.feature.settings.presentation.designThemeMode
import com.aritxonly.teakui.TeakUITheme
import com.aritxonly.teakui.theme.LocalTeakUseProvidedPalette
import top.yukonga.miuix.kmp.theme.Colors

internal data class AppThemeColors(
    val light: Colors,
    val dark: Colors,
    val material: ColorScheme,
    val useGeneratedPalette: Boolean,
)

@Composable
internal fun rememberAppThemeColors(settings: SettingsBindings, dark: Boolean): AppThemeColors {
    val style = settings.colorStyle
    val primary = if (style == AppearanceSettings.SYSTEM_DYNAMIC_COLOR) rememberSystemPrimary() else null
    val generated = remember(primary) { primary?.let(::GeneratedAppPalettes) }
    return remember(style, dark, generated) {
        if (generated != null) {
            AppThemeColors(
                generated.lightControls,
                generated.darkControls,
                if (dark) generated.dark else generated.light,
                useGeneratedPalette = true,
            )
        } else {
            val brand = BdFunPalette.brand(style)
            val brandDeep = BdFunPalette.brandDeep(style)
            AppThemeColors(
                hyperLightColors(brand),
                hyperDarkColors(brand, brandDeep),
                appMaterialColors(dark, brand, brandDeep),
                useGeneratedPalette = false,
            )
        }
    }
}

private class GeneratedAppPalettes(systemPrimary: Color) {
    private val palette = SystemMaterialPalette(systemPrimary)
    val light = palette.material(dark = false)
    val dark = palette.material(dark = true)
    val lightControls = top.yukonga.miuix.kmp.theme.lightColorScheme().withMaterialPalette(light)
    val darkControls = top.yukonga.miuix.kmp.theme.darkColorScheme().withMaterialPalette(dark)
}

@Composable
private fun rememberSystemPrimary(): Color? {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) { systemPrimary(context) }
}

// 固定读取浅色 Primary，深色页面及强制深色浮层也使用同一个种子。
internal fun systemPrimary(context: Context): Color? = try {
    dynamicLightColorScheme(context).primary
} catch (_: Resources.NotFoundException) {
    null
}

@Composable
internal fun BdFunTheme(
    settings: SettingsBindings,
    dark: Boolean,
    colors: AppThemeColors = rememberAppThemeColors(settings, dark),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        com.aritxonly.teakui.material.LocalTeakMaterialQuality provides when (settings.materialQuality) {
            0 -> com.aritxonly.teakui.material.TeakMaterialQuality.Smooth
            2 -> com.aritxonly.teakui.material.TeakMaterialQuality.Premium
            else -> com.aritxonly.teakui.material.TeakMaterialQuality.Balanced
        },
        com.aritxonly.bdfun.design.LocalFollowMenu provides { mid, followed, toggle ->
            com.aritxonly.bdfun.ui.followMenu(mid, followed, toggle)
        },
        LocalTeakUseProvidedPalette provides colors.useGeneratedPalette,
        com.aritxonly.bdfun.ui.LocalMembership provides AppGraph.membership,
    ) {
        TeakUITheme(
            mode = settings.designThemeMode,
            cornerRadius = BdFunContainerRadius,
            dark = dark,
            lightColors = colors.light,
            darkColors = colors.dark,
            materialColors = colors.material,
            blurEnabled = settings.materialQuality != 0,
            refractionEnabled = settings.materialQuality == 2,
            fontScale = settings.fontScale,
            hapticsEnabled = settings.vibrationEnabled,
            predictiveBackEnabled = settings.predictiveBackEnabled,
        ) {
            ApplyCustomFont(settings.customFontPath, content)
        }
    }
}
