package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.chrome.TeakRootLayerPage
import com.aritxonly.teakui.chrome.TeakPageSourceBox
import com.aritxonly.teakui.chrome.teakPageCapture

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import com.aritxonly.bdfun.core.domain.SearchFilterState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.data.SearchUser
import com.aritxonly.bdfun.data.VideoItem
import com.aritxonly.teakui.search.teakSearchUnderlay
import com.aritxonly.teakui.material.LocalTeakBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import kotlin.math.roundToInt

@Composable
internal fun SearchResults(
    content: com.aritxonly.bdfun.feature.search.application.SearchUiState, ui: SearchPresentationStateHolder,
    onOpenVideo: (VideoItem) -> Unit, onOpenUser: (SearchUser) -> Unit,
    onLoadMore: () -> Unit = {},
    onLoadMoreUsers: () -> Unit = {},
    onLoadMoreLive: () -> Unit = {},
    wideResultsBar: (@Composable (@Composable () -> Unit) -> Unit)? = null,
) {
    val editTransition = LocalSearchEditTransition.current
    val tab = ui.tab
    val filterOpen = ui.filterOpen
    val filters = ui.filters
    val onTabChange: (Int) -> Unit = { ui.tab = it }
    val onFilterOpenChange: (Boolean) -> Unit = { ui.filterOpen = it }
    val onFiltersChange: (SearchFilterState) -> Unit = { ui.filters = it }
    // 应用筛选要写回 appliedFilters：搜索 effect 只观察它，写 filters 不会触发重新搜索。
    val onApplyFilters: (SearchFilterState) -> Unit = { ui.appliedFilters = it }
    val presentation = rememberSearchResultsPresentation(tab, onTabChange)
    // 菜单状态提升到页面：header（anchor）和形变宿主必须挂在同一个窗口里，而窗口按宽窄布局不同。
    val filterMenu = rememberSearchFilterMenuController(filterOpen, onFilterOpenChange)
    val filterMenuVisible = filterOpen || filterMenu.state.isOpen || filterMenu.keepAlive
    // Tab 栏跟随手指方向收起/露出：用当前 Tab 自己的滚动状态，
    // 不能读全局状态（四个列表共用一个会互相串味，切回视频时会被误判成上滑而收起）。
    val pageState = presentation.scrollState(tab)
    val tabsAway = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (wideResultsBar == null) pageState.scrollAway else 0f,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "searchTabsAway",
    )
    val videoMenu = androidx.compose.runtime.remember { com.aritxonly.teakui.navigation.TeakMorphMenuController() }
    TeakRootLayerPage(backdrop = presentation.backdrop, modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(com.aritxonly.teakui.navigation.LocalTeakMorphMenu provides videoMenu) {
            val videoMorph = rememberVideoCardMorphMenuHandler(rememberVideoShareMorphItems())
            CompositionLocalProvider(LocalVideoCardMorphMenu provides videoMorph) {
                TeakPageSourceBox(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (editTransition != null) Modifier.teakSearchUnderlay(
                            progress = { editTransition.progress.value },
                            alpha = { editTransition.alpha.value },
                            blurProgress = { editTransition.blur.value },
                        ) else Modifier)
                        .teakPageCapture().layerBackdrop(presentation.backdrop),
                ) {
                    SearchResultPager(presentation, content, onOpenVideo, onOpenUser, onLoadMore, onLoadMoreUsers, onLoadMoreLive)
                }
            }
        }

        val liveBackdrop = rememberSearchHeaderBackdrop(presentation, wideResultsBar != null, tabsAway)
        CompositionLocalProvider(LocalTeakBackdrop provides liveBackdrop) {
            val headerMotion = rememberSearchHeaderMotion(tabsAway, editTransition)
            val header: @Composable (Modifier) -> Unit = { extra ->
                ResultsTabHeader(
                    tab = tab,
                    onTabChange = onTabChange,
                    position = presentation.position,
                    filterMenu = filterMenu,
                    filters = filters,
                    onFiltersChange = onFiltersChange,
                    onApplyFilters = onApplyFilters,
                    modifier = extra.fillMaxWidth(),
                )
            }
            if (wideResultsBar != null || editTransition?.editing != true || editTransition.running) SearchResultsChrome(
                wideResultsBar = wideResultsBar,
                header = header,
                headerMotion = headerMotion,
                showHeader = editTransition?.editing != true || editTransition.running,
                filterMenu = filterMenu,
                filterMenuVisible = filterMenuVisible,
                filters = filters,
                onFiltersChange = onFiltersChange,
                onApplyFilters = onApplyFilters,
            )
            com.aritxonly.teakui.navigation.TeakMorphMenuOverlay(videoMenu)
        }
    }
}

/** 只采样结果内容，不把顶栏自身录入玻璃底片。 */
@Composable
private fun rememberSearchHeaderBackdrop(
    presentation: SearchResultsPresentation,
    wide: Boolean,
    tabsAway: androidx.compose.runtime.State<Float>,
): SearchLiveBackdrop {
    val headerBackdrop = presentation.backdrop
    return androidx.compose.runtime.remember(
        headerBackdrop, tabsAway, presentation.pager, wide,
    ) {
        SearchLiveBackdrop(
            headerBackdrop, tabsAway, presentation.pager, presentation.listStates,
            screenSpace = false,
        )
    }
}

/** 恢复原来“滚上去”的运动；独立 Popup 的整条 header 一起变换，阴影不会留在原地。 */
@Composable
private fun rememberSearchHeaderMotion(
    tabsAway: androidx.compose.runtime.State<Float>,
    editTransition: SearchEditTransition?,
): Modifier = Modifier.graphicsLayer {
    // 只扩展合成层，不改变分段和筛选按钮的布局或触摸范围。
    outsets = androidx.compose.ui.graphics.LayerOutsets(24.dp)
    translationY = -48.dp.toPx() * tabsAway.value
    val shrink = 1f - .1f * (editTransition?.progress?.value ?: 0f)
    scaleX = shrink
    scaleY = shrink
    alpha = (1f - tabsAway.value) * (editTransition?.alpha?.value ?: 1f)
}

/**
 * 搜索结果页顶栏与筛选形变菜单宿主。
 *
 */
@Composable
private fun SearchResultsChrome(
    wideResultsBar: (@Composable (@Composable () -> Unit) -> Unit)?,
    header: @Composable (Modifier) -> Unit,
    headerMotion: Modifier,
    showHeader: Boolean,
    filterMenu: SearchFilterMenuController,
    filterMenuVisible: Boolean,
    filters: SearchFilterState,
    onFiltersChange: (SearchFilterState) -> Unit,
    onApplyFilters: (SearchFilterState) -> Unit,
) {
    if (wideResultsBar != null) {
        com.aritxonly.teakui.chrome.ProgressiveTopBarMaterial() {
            Box(Modifier.padding(top = com.aritxonly.bdfun.ui.rememberStatusBarTop())) { wideResultsBar { if (showHeader) header(headerMotion) } }
        }
        SearchFilterMorphHost(
            visible = filterMenuVisible,
            state = filterMenu.state,
            onDismiss = filterMenu::requestClose,
            filters = filters,
            onFiltersChange = onFiltersChange,
            onApplyFilters = onApplyFilters,
            modifier = Modifier.fillMaxSize(),
            onExitFinished = filterMenu::onExitFinished,
        )
        return
    }
    // 与搜索框处于同一窗口，PixelCopy 才能同时捕获分段和内容。只采样下层结果列表。
    Box(Modifier.fillMaxSize().padding(top = com.aritxonly.bdfun.ui.rememberStatusBarTop()).padding(top = HomeTopBarHeight + 6.dp)) {
        com.aritxonly.teakui.chrome.TeakPageMaterialFrom(LocalTeakBackdrop.current) {
            com.aritxonly.teakui.chrome.ProgressiveTopBarMaterial(
                modifier = headerMotion, includeStatusBar = false, materialContentHeightLimit = 0.dp,
            ) { header(Modifier) }
            SearchFilterMorphHost(
                visible = filterMenuVisible, state = filterMenu.state, onDismiss = filterMenu::requestClose,
                filters = filters, onFiltersChange = onFiltersChange, onApplyFilters = onApplyFilters,
                modifier = Modifier.fillMaxSize(), onExitFinished = filterMenu::onExitFinished,
            )
        }
    }
}
