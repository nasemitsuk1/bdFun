package com.aritxonly.bdfun

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import com.aritxonly.teakui.theme.TeakUiStyle
import com.aritxonly.teakui.material.LocalTeakBackdrop
import com.aritxonly.bdfun.data.SettingsStore

internal val BdFunContainerRadius = 22.dp

@Composable
fun BdFunApp(settings: SettingsStore, overlay: @Composable () -> Unit = {}) {
    com.aritxonly.bdfun.ui.PageChromeScope {
        val theme = rememberMainShellTheme(settings)
        SideEffect { TeakUiStyle.style = settings.interfaceStyle }
        BdFunTheme(settings, theme.dark, theme.colors) {
            val background = androidx.compose.material3.MaterialTheme.colorScheme.background
            val shell = rememberMainShellState(background)
            CompositionLocalProvider(LocalTeakBackdrop provides shell.backdrops.main,
                com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings provides settings,
                com.aritxonly.bdfun.ui.LocalRichTextDependencies provides AppGraph.richTextDependencies) {
                MainShellEffects(shell)
                MainScaffold(settings, shell, theme.dark, background)
                // 全局形变菜单宿主：在 LocalTeakBackdrop（主壳玻璃底片）作用域内，
                // 但和 MainScaffold 平级，不会被主壳自己的录制层包含。
                overlay()
            }
        }
    }
}
