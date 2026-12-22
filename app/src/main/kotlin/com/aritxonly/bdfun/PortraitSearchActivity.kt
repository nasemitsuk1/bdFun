package com.aritxonly.bdfun

import androidx.compose.foundation.background
import com.aritxonly.bdfun.ui.LocalSearchPageBackdrop
import com.aritxonly.teakui.chrome.TeakPageSourceBox
import com.aritxonly.teakui.chrome.TeakRootLayerPage
import com.aritxonly.teakui.chrome.teakPageCapture
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.input.setContent
import com.aritxonly.bdfun.ui.HomeTopBar
import com.aritxonly.bdfun.ui.HomeTopBarActions
import com.aritxonly.bdfun.ui.HomeTopBarContent
import com.aritxonly.bdfun.ui.HomeTopBarSearch
import com.aritxonly.bdfun.ui.SearchOverlay
import com.aritxonly.bdfun.ui.TeakBareTheme
import com.aritxonly.teakui.chrome.LocalTopBarScrollProgress
import com.aritxonly.teakui.chrome.LocalTeakPageScrollState
import com.aritxonly.teakui.chrome.ProgressiveTopBarMaterial
import com.aritxonly.teakui.chrome.rememberTeakPageScrollState
import com.aritxonly.teakui.material.LocalTeakBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 竖屏模式里的搜索页：和首页进入的搜索页同一套结构——
 * 正文（落地页/结果页）铺满整屏并在顶栏下面，顶栏用同一条 [HomeTopBar]，
 * 外面包同一层 [ProgressiveTopBarMaterial]，所以返回键的玻璃只随正文滚动出现。
 */
class PortraitSearchActivity : BdFunActivity() {
    companion object {
        internal const val EXTRA_TAG_QUERY = "tag_query"
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val tagQuery = intent.getStringExtra(EXTRA_TAG_QUERY)?.trim()?.takeIf { it.isNotEmpty() }
        // 视频标签也使用这个独立搜索页，不依赖竖屏模式。
        if (tagQuery == null && AppGraph.settings.portraitModeDisabled) {
            finish()
            return
        }
        val settings = AppGraph.settings
        setContent {
            TeakBareTheme(settings) { _, _ -> PortraitSearch(settings, tagQuery, ::finish) }
        }
    }
}

@Composable
private fun PortraitSearch(settings: SettingsBindings, initialQuery: String?, dismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    var query by remember { mutableStateOf(initialQuery.orEmpty()) }
    var submitted by remember { mutableStateOf(initialQuery) }
    val pageScroll = rememberTeakPageScrollState()
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        val word = query.trim()
        if (word.isNotEmpty()) {
            settings.addSearchHistory(word)
            submitted = word
            keyboard?.hide()
        }
    }
    val backdrop = rememberLayerBackdrop {
        drawRect(colors.background)
        drawContent()
    }
    TeakRootLayerPage(
        backdrop = backdrop,
        modifier = Modifier.fillMaxSize().background(colors.background),
    ) {
        TeakPageSourceBox(Modifier.fillMaxSize().teakPageCapture().layerBackdrop(backdrop)) {
            CompositionLocalProvider(
                LocalTeakBackdrop provides null,
                LocalSearchPageBackdrop provides backdrop,
                LocalTeakPageScrollState provides pageScroll,
                LocalTopBarScrollProgress provides pageScroll.materialProgress,
            ) {
                SearchOverlay(
                    settings = settings,
                    submitted = submitted,
                    query = query,
                    reveal = 1f,
                    onPickKeyword = { word -> query = word; submitted = word },
                    onOpenVideo = { navigateToVideo(context, it) },
                    onOpenUser = { navigateToSpace(context, it.mid) },
                    controllerFactory = AppGraph::searchStateHolder,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // 顶栏在录制层外采样，避免把玻璃本身录进去。
        CompositionLocalProvider(
            LocalTeakBackdrop provides backdrop,
            LocalTeakPageScrollState provides pageScroll,
            LocalTopBarScrollProgress provides pageScroll.materialProgress,
        ) {
            ProgressiveTopBarMaterial(scrollProgress = pageScroll.materialProgress) {
                HomeTopBar(
                    content = HomeTopBarContent(profile = null),
                    search = HomeTopBarSearch(
                        active = true,
                        query = query,
                        reveal = 1f,
                        resultsVisible = submitted != null,
                        autoFocus = submitted == null,
                    ),
                    actions = HomeTopBarActions(
                        onSearch = {},
                        onOpenMessages = {},
                        onOpenProfile = {},
                        onQueryChange = { query = it; submitted = null },
                        onSubmitSearch = { submit() },
                        onCancelSearch = dismiss,
                        onClearQuery = { query = ""; submitted = null },
                        onOpenSearchPage = { submitted = null },
                    ),
                    tabs = null,
                    modifier = Modifier,
                )
            }
        }
    }
}
