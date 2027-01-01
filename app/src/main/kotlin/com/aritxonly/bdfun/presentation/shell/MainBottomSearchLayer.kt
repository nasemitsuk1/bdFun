package com.aritxonly.bdfun

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.ui.BottomSearchFrame
import com.aritxonly.bdfun.ui.BottomSearchTransition
import com.aritxonly.teakui.chrome.LocalTopBarScrollProgress
import com.aritxonly.teakui.chrome.TeakPageMaterialFrom
import com.aritxonly.teakui.chrome.ProgressiveTopBarMaterial
import com.aritxonly.teakui.material.LocalTeakBackdrop

@Composable
internal fun MainBottomSearchLayer(settings: SettingsBindings, shell: MainShellState) {
    val state = shell.bottom
    val visible by remember(state) {
        derivedStateOf { state.showBottomSearch || state.bottomSearchProgress.value > 0.001f }
    }
    // 只复用实际打开过的落地页。隐藏期间不放置、不绘制，输入框禁用。
    val sessionMid = shell.feeds.session?.mid
    LaunchedEffect(state, sessionMid, visible) {
        state.syncSearchPageRetention(visible, sessionMid)
    }
    if (!visible && !state.retainsSearchPage) return
    Layout(content = {
        val motion = remember(state) {
            BottomSearchTransition({ state.bottomSearchProgress.value }, { state.bottomWindowAlpha.value },
                { state.bottomMaskAlpha.value }, { state.bottomContentAlpha.value })
        }
        BottomSearchFrame(motion) {
            Box(Modifier.fillMaxSize()) {
                MainSearchLayer(settings, shell, bottomSearch = true)
                CompositionLocalProvider(
                    LocalTeakBackdrop provides shell.backdrops.search,
                    LocalTopBarScrollProgress provides shell.chrome.search.materialProgress,
                ) {
                    if (!((state.bottomSubmitted != null || state.searchReturnTarget != null) && com.aritxonly.bdfun.ui.useSingleRowSearchResults())) {
                        TeakPageMaterialFrom(shell.backdrops.search) {
                            ProgressiveTopBarMaterial { MainHomeBarContent(settings, shell, bottomSearch = true) }
                        }
                    }
                }
            }
        }
    }, modifier = Modifier.fillMaxSize()) { children, constraints ->
        val page = children.single().measure(constraints)
        layout(page.width, page.height) { if (visible) page.place(0, 0) }
    }
}
