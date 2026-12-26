package com.aritxonly.bdfun.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.bdfun.rememberAppThemeColors
import com.aritxonly.teakui.theme.LocalTeakContentColors
import com.aritxonly.teakui.theme.TeakContentColors
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全屏评论面板内部标记。
 *
 * 面板盖在播放器之上，没有可采样的底片，折叠卡片和输入框若继续按内容页取色（浅色主题下是近白）
 * 会变成两块白斑；面板里改成和倍速/画质面板同款的半透明灰。
 */
internal val LocalFullscreenCommentPanel = staticCompositionLocalOf { false }

/**
 * 与倍速/画质面板的 `PanelCard` 填充一致：`Color.White.copy(alpha = 0.055f)`。
 *
 * `PanelCard` 是 feature:video 的 internal，app 侧的评论子树拿不到，所以在评论模块留一份同值常量；
 * 两边改色时要一起改。
 */
internal val FullscreenCommentPanelFill = Color.White.copy(alpha = 0.055f)

// 面板底色是写死的黑色渐变，而页面主题可能是浅色：评论正文按 MiuixTheme.onBackground 取色，
// 浅色主题下就是黑字压在黑底上。这里使用 App 当前配色对应的深色色板。
@Composable
internal fun FullscreenCommentTheme(content: @Composable () -> Unit) {
    val colors = rememberAppThemeColors(LocalSettingsBindings.current, dark = true)
    MiuixTheme(colors = colors.dark, textStyles = MiuixTheme.textStyles) {
        MaterialTheme(colorScheme = colors.material, typography = MaterialTheme.typography) {
            CompositionLocalProvider(
                LocalTeakContentColors provides TeakContentColors(Color.Black, Color(0xFF161616)),
                LocalFullscreenCommentPanel provides true,
                content = content,
            )
        }
    }
}
