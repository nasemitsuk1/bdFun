package com.aritxonly.bdfun.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.palettes.TonalPalette
import top.yukonga.miuix.kmp.theme.Colors

class SystemMaterialPalette(systemPrimary: Color) {
    // 从 Primary 的 HCT 中间色阶估算种子，确保明暗主题使用同一来源。
    internal val seed = Color(TonalPalette.fromInt(systemPrimary.toArgb()).tone(50))
    private val primary = TonalPalette.fromInt(seed.toArgb())
    private val secondary = TonalPalette.fromHueAndChroma(primary.hue, 16.0)
    private val tertiary = TonalPalette.fromHueAndChroma((primary.hue + 60.0) % 360.0, 24.0)

    fun material(dark: Boolean): ColorScheme {
        val accent = if (dark) 80 else 40
        val onAccent = if (dark) 20 else 100
        val container = if (dark) 30 else 90
        val onContainer = if (dark) 90 else 10
        val primaryColor = Color(primary.tone(accent))
        return hyperMixBase(dark).copy(
            primary = primaryColor,
            onPrimary = Color(primary.tone(onAccent)),
            primaryContainer = Color(primary.tone(container)),
            onPrimaryContainer = Color(primary.tone(onContainer)),
            inversePrimary = Color(primary.tone(if (dark) 40 else 80)),
            secondary = Color(secondary.tone(accent)),
            onSecondary = Color(secondary.tone(onAccent)),
            secondaryContainer = Color(secondary.tone(container)),
            onSecondaryContainer = Color(secondary.tone(onContainer)),
            tertiary = Color(tertiary.tone(accent)),
            onTertiary = Color(tertiary.tone(onAccent)),
            tertiaryContainer = Color(tertiary.tone(container)),
            onTertiaryContainer = Color(tertiary.tone(onContainer)),
            surfaceTint = primaryColor,
            primaryFixed = Color(primary.tone(90)),
            primaryFixedDim = Color(primary.tone(80)),
            onPrimaryFixed = Color(primary.tone(10)),
            onPrimaryFixedVariant = Color(primary.tone(30)),
            secondaryFixed = Color(secondary.tone(90)),
            secondaryFixedDim = Color(secondary.tone(80)),
            onSecondaryFixed = Color(secondary.tone(10)),
            onSecondaryFixedVariant = Color(secondary.tone(30)),
            tertiaryFixed = Color(tertiary.tone(90)),
            tertiaryFixedDim = Color(tertiary.tone(80)),
            onTertiaryFixed = Color(tertiary.tone(10)),
            onTertiaryFixedVariant = Color(tertiary.tone(30)),
        ).tintHyperMixSurfaces()
    }
}

private fun hyperMixBase(dark: Boolean): ColorScheme {
    val scheme = if (dark) {
        darkColorScheme(
            background = Color.Black,
            surface = Color(0xFF20262C),
            surfaceContainerLowest = Color(0xFF20262C),
            surfaceContainerLow = Color(0xFF252C32),
            surfaceContainerHigh = Color(0xFF343E47),
            surfaceContainerHighest = Color(0xFF44515C),
            onSurface = Color(0xFFEBF1F5),
            onSurfaceVariant = Color(0xFFB9C4CD),
        )
    } else {
        lightColorScheme(
            background = Color(0xFFF1F3F5),
            surface = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF5F7F8),
            surfaceContainerHigh = Color(0xFFE9EEF1),
            surfaceContainerHighest = Color(0xFFD7DFE4),
            onSurface = Color(0xFF15212D),
            onSurfaceVariant = Color(0xFF50606D),
        )
    }
    return scheme.copy(surfaceContainer = scheme.surfaceContainerLowest, onBackground = scheme.onSurface)
}

/** HyperMix 的窗口与容器各从自己的原色混合一次，避免重复染色。 */
private fun ColorScheme.tintHyperMixSurfaces(): ColorScheme {
    val windowTint = primary.copy(alpha = .01f)
    val containerTint = primary.copy(alpha = .005f)
    return copy(
        background = windowTint.compositeOver(background),
        surface = containerTint.compositeOver(surface),
        surfaceBright = containerTint.compositeOver(surfaceBright),
        surfaceDim = containerTint.compositeOver(surfaceDim),
        surfaceVariant = containerTint.compositeOver(surfaceVariant),
        inverseSurface = containerTint.compositeOver(inverseSurface),
        surfaceContainerLowest = containerTint.compositeOver(surfaceContainerLowest),
        surfaceContainerLow = containerTint.compositeOver(surfaceContainerLow),
        surfaceContainer = containerTint.compositeOver(surfaceContainer),
        surfaceContainerHigh = containerTint.compositeOver(surfaceContainerHigh),
        surfaceContainerHighest = containerTint.compositeOver(surfaceContainerHighest),
    )
}

/** 对应 HyperMix 系统色板映射，MIUIX 的 surface 是窗口底色。 */
fun Colors.withMaterialPalette(roles: ColorScheme): Colors = copy(
    primary = roles.primary, onPrimary = roles.onPrimary,
    primaryVariant = roles.inversePrimary, onPrimaryVariant = roles.onPrimaryContainer,
    primaryContainer = roles.primaryContainer, onPrimaryContainer = roles.onPrimaryContainer,
    disabledPrimary = roles.primary.copy(alpha = .45f),
    disabledOnPrimary = roles.onPrimary.copy(alpha = .6f),
    disabledPrimaryButton = roles.primary.copy(alpha = .45f),
    disabledOnPrimaryButton = roles.onPrimary.copy(alpha = .6f),
    disabledPrimarySlider = roles.primary.copy(alpha = .55f),
    background = roles.background, onBackground = roles.onBackground,
    onBackgroundVariant = roles.onSurfaceVariant,
    surface = roles.background, onSurface = roles.onSurface,
    surfaceVariant = roles.surfaceVariant, onSurfaceSecondary = roles.onSurfaceVariant,
    onSurfaceVariantSummary = roles.onSurfaceVariant, onSurfaceVariantActions = roles.onSurfaceVariant,
    disabledOnSurface = roles.onSurface.copy(alpha = .38f),
    surfaceContainer = roles.surfaceContainer, onSurfaceContainer = roles.onSurface,
    onSurfaceContainerVariant = roles.onSurfaceVariant,
    surfaceContainerHigh = roles.surfaceContainerHigh, onSurfaceContainerHigh = roles.onSurface,
    surfaceContainerHighest = roles.surfaceContainerHighest, onSurfaceContainerHighest = roles.onSurface,
    secondary = roles.secondary, onSecondary = roles.onSecondary,
    secondaryVariant = roles.surfaceContainerHighest, onSecondaryVariant = roles.onSurfaceVariant,
    secondaryContainer = roles.secondaryContainer, onSecondaryContainer = roles.onSecondaryContainer,
    secondaryContainerVariant = roles.surfaceContainerHigh, onSecondaryContainerVariant = roles.onSurface,
    disabledSecondary = roles.onSurface.copy(alpha = .12f),
    disabledOnSecondary = roles.onSurface.copy(alpha = .38f),
    disabledSecondaryVariant = roles.onSurface.copy(alpha = .12f),
    disabledOnSecondaryVariant = roles.onSurface.copy(alpha = .38f),
    tertiaryContainer = roles.tertiaryContainer, onTertiaryContainer = roles.onTertiaryContainer,
    tertiaryContainerVariant = roles.surfaceContainerHighest,
    error = roles.error, onError = roles.onError,
    errorContainer = roles.errorContainer, onErrorContainer = roles.onErrorContainer,
    outline = roles.outline, dividerLine = roles.outlineVariant,
    windowDimming = roles.scrim.copy(alpha = windowDimming.alpha),
    sliderBackground = roles.surfaceContainerHighest,
    sliderKeyPoint = roles.primary, sliderKeyPointForeground = roles.onPrimary,
)
