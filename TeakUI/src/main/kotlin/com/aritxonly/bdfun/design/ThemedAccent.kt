package com.aritxonly.bdfun.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.aritxonly.teakui.theme.LocalTeakUseProvidedPalette

/** 固定明暗的播放浮层可以选择与自身底色搭配的主色。 */
@Composable
fun themedAccent(preset: Color = BdFunPalette.AcPink, darkSurface: Boolean? = null): Color {
    if (!LocalTeakUseProvidedPalette.current) return preset
    val colors = MaterialTheme.colorScheme
    return if (darkSurface != null && darkSurface != (colors.background.luminance() < 0.5f)) {
        colors.inversePrimary
    } else colors.primary
}

@Composable
fun themedAccentContent(): Color =
    if (LocalTeakUseProvidedPalette.current) MaterialTheme.colorScheme.onPrimary else Color.White
