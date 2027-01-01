package com.aritxonly.bdfun

import com.aritxonly.teakui.chrome.TeakRootLayerPage
import com.aritxonly.teakui.chrome.TeakPageSourceBox
import com.aritxonly.teakui.chrome.teakPageCapture

import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.chrome.isWideFoldTopBar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.aritxonly.bdfun.ui.LocalPageChromeState
import com.aritxonly.bdfun.ui.ScrollTopButton
import com.aritxonly.bdfun.ui.showToast
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import com.aritxonly.teakui.search.teakSearchUnderlay
import com.aritxonly.teakui.navigation.TeakFloatingTabBarDefaults
import com.aritxonly.teakui.theme.TeakUiStyle
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import top.yukonga.miuix.kmp.blur.layerBackdrop

private val BottomBarEffectBoundsPadding = 64.dp

@Composable
internal fun MainScaffold(settings: SettingsBindings, shell: MainShellState, dark: Boolean, background: Color) {
    MainDockScrollScope(settings, shell) { modifier ->
        MainScaffoldContent(settings, shell, dark, background, modifier)
    }
}

@Composable
private fun MainScaffoldContent(settings: SettingsBindings, shell: MainShellState, dark: Boolean, background: Color, modifier: Modifier) {
    val ui = shell.ui
    val homeFeed = shell.feeds.home
    val tabPagerState = shell.navigation.pager
    val backdrop = shell.backdrops.main
    val wideNavigation = shell.backdrops.wideNavigation
    val floatingBottomSpacing = if (isWideFoldTopBar()) 0.dp else 4.dp
    val bottomDockHeight = TeakFloatingTabBarDefaults.CurrentHeight +
        if (!wideNavigation && !TeakUiStyle.current.layout.edgeNavigation) -6.dp else 0.dp
    val bottomButtonEdgePadding = remember { mutableStateOf<Dp?>(null) }
    TeakRootLayerPage(
        backdrop = backdrop,
        modifier = modifier
            .fillMaxSize()
            .background(background),
    ) {
        val underlay = Modifier.mainSearchUnderlay(shell)
        Box(Modifier.fillMaxSize()) {
            // 录制正文已经上移和模糊后的画面，顶栏和屏幕正文使用同一份变换。
            TeakPageSourceBox(
                modifier = Modifier
                    .fillMaxSize()
                    .teakPageCapture().layerBackdrop(backdrop)
                    .then(underlay),
            ) {
                // 底栏只由点击切换，横滑手势留给各页内部分段。
                // 分段只在 HyperOS 4 风格下可见；切回官方/经典时强制回到推荐，
                // 否则会停在一个没有入口可以离开的空页面上。
                MainTabPager(tabPagerState, homeFeed, shell.feeds.session, settings, ui.dynamicRefreshTick,
                    shell.chrome.mineList,
                    // 三种界面风格都保留首页的推荐/直播/番剧分段。
                    homeSection = ui.homeSection,
                    homeInteractive = !ui.showSearch,
                    onHomeSectionChange = { ui.homeSection = it },
                    onHomeSectionPositionChange = { ui.homeSectionPosition.floatValue = it },
                    dynamic = DynamicTabPagerBindings(
                        tab = ui.dynamicTab,
                        clickTick = ui.dynamicTabClickTick,
                        searchVisible = ui.showSearch || shell.bottom.showBottomSearch,
                        onTabChange = { ui.dynamicTab = it },
                        onPositionChange = { ui.dynamicTabPosition.floatValue = it },
                    ),
                    onDynamicUpProgress = { ui.dynamicUpProgress.floatValue = it },
                )
            }

            MainOverlayLayer(
                settings, shell,
                MainScrollTopPlacement(bottomDockHeight, floatingBottomSpacing, bottomButtonEdgePadding.value),
                underlay,
            )
        }
        // 点顶栏回顶：常开。画在顶栏之前（下面），搜索框 / 分段 / 图标照常优先拿到点击。
        MainStatusBarScrollToTop(shell)
        // 两个顶栏都挂在采集层之外：底栏搜索的一镜到底会把内容整体上移并模糊，
        // 顶栏跟着缩放、模糊和淡出，不应该再跟着上下位移一次，否则会双重运动。
        val bands = HomeGlassSources(settings, shell)
        HomeChromeSource(bands?.top) { MainPagerChrome(settings, shell) }

        MainBottomBarLayer(settings, shell, dark, bands?.bottom) { bottomButtonEdgePadding.value = it }
        MainBottomSearchLayer(settings, shell)
        // 菜单独立于玻璃采样层，绘制在底栏之上。
        val menuContext = androidx.compose.ui.platform.LocalContext.current
        com.aritxonly.bdfun.feature.home.presentation.HomeVideoMorphHost(homeFeed,
            onSaveCover = { com.aritxonly.bdfun.ui.saveVideoCover(menuContext, it) }, onOpenWeb = { com.aritxonly.bdfun.openInAppWebPage(menuContext, it) }) {
            menuContext.showToast(it)
        }
    }
}

@Composable
private fun MainOverlayLayer(
    settings: SettingsBindings,
    shell: MainShellState,
    placement: MainScrollTopPlacement,
    underlay: Modifier,
) {
    val ui = shell.ui
    val chrome = LocalPageChromeState.current
    val scrolled by remember(chrome) { derivedStateOf { chrome.scrolled } }
    // 空的覆盖层不需要全屏模糊，存在回顶按钮或顶栏搜索时才跟随正文。
    val overlayMotion = if (scrolled || ui.showSearch || shell.searchReveal > .01f) underlay else Modifier
    val wideNavigation = shell.backdrops.wideNavigation
    // custom：回顶按钮与底栏两侧圆形按钮同列对齐。
    val hasBottomSearch = !wideNavigation &&
        !TeakUiStyle.current.layout.edgeNavigation &&
        TeakUiStyle.current.layout.hasBottomSearch
    val scrollTopHorizontalPadding = if (hasBottomSearch) {
        val edge = placement.bottomButtonEdgePadding ?: 16.dp
        (edge + (placement.bottomDockHeight - 40.dp) / 2).coerceAtLeast(12.dp)
    } else {
        12.dp
    }
    Box(Modifier.fillMaxSize().then(overlayMotion)) {
        ScrollTopButton(
            settings,
            bottomObstruction = if (ui.showSearch || shell.bottom.showBottomSearch) 0.dp else
                placement.bottomDockHeight + when {
                    wideNavigation -> MainWideNavigationEdgePadding
                    settings.bottomBarRaise -> placement.floatingBottomSpacing + TeakChromeDefaults.RaisedBottomBarExtra
                    else -> placement.floatingBottomSpacing
                },
            horizontalPadding = scrollTopHorizontalPadding,
        )
        MainSearchLayer(settings, shell)
    }
}

internal class MainScrollTopPlacement(
    val bottomDockHeight: Dp,
    val floatingBottomSpacing: Dp,
    val bottomButtonEdgePadding: Dp?,
)

@Composable
private fun MainBottomBarLayer(
    settings: SettingsBindings,
    shell: MainShellState,
    dark: Boolean,
    bottomBand: top.yukonga.miuix.kmp.blur.LayerBackdrop?,
    onBottomButtonEdgePadding: (Dp?) -> Unit,
) {
    Box(Modifier.fillMaxSize().searchTabBarMotion(shell)) {
        // 外层维持原屏幕缩放中心，内层仅合成底栏及阴影、渐隐所需区域。
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().graphicsLayer {
            val progress = shell.bottom.bottomTabBarProgress.value
            alpha = 1f - progress
            renderEffect = searchChromeBlur(progress)
        }.padding(top = BottomBarEffectBoundsPadding)) {
            HomeChromeSource(bottomBand) {
                CompositionLocalProvider(LocalBottomButtonEdgePaddingCallback provides onBottomButtonEdgePadding) {
                    MainShellNavigation(settings, shell, dark)
                }
            }
        }
    }
}

@Composable
private fun Modifier.mainSearchUnderlay(shell: MainShellState): Modifier =
    teakSearchUnderlay(
        progress = { shell.bottom.bottomSearchProgress.value },
        alpha = { shell.bottom.bottomUnderlayAlpha.value },
        blurProgress = { shell.bottom.bottomBlurProgress.value },
    )

@Composable
private fun androidx.compose.foundation.layout.BoxScope.MainPagerChrome(
    settings: SettingsBindings,
    shell: MainShellState,
) {
    val pager = shell.navigation.pager
    val pageFloat = remember(pager) {
        { (pager.position).coerceAtLeast(0f) }
    }
    MainHomeChrome(settings, shell, pageFloat)
    MainMineChrome(shell, pageFloat)
    MainFeedChrome(shell, pageFloat)
}

/**
 * 点顶栏回顶：取当前可见页自己的滚动容器（搜索页用搜索列表的状态）。
 * 只铺状态栏 + 顶栏高度，并且画在顶栏按钮之前，点击优先级不变。
 */
@Composable
private fun MainStatusBarScrollToTop(shell: MainShellState) {
    val ui = shell.ui
    val page = shell.navigation.pager.currentPage
    // 动态页进入 UP 页后，原分类顶栏已经让位，肩膀以下就是头像行：
    // 回顶的点击区只能留在状态栏里，不然会把头像的点击吃掉。
    val upPage = page == 1 && AppGraph.dynamicFeedStateFor(ui.dynamicTab).filterMid != null
    com.aritxonly.teakui.chrome.TeakStatusBarScrollToTop(
        pageState = when {
            ui.showSearch -> shell.chrome.search
            page == 1 -> shell.chrome.dynamic
            page == 2 -> shell.chrome.mine
            // 首页每一段都有自己的列表：漏掉一段就会回落到首页的滚动状态，状态栏点了像没反应。
            ui.homeSection == 1 -> shell.chrome.live
            ui.homeSection == 2 -> shell.chrome.popular
            ui.homeSection == 3 -> shell.chrome.bangumi
            ui.homeSection == 4 -> shell.chrome.cinema
            else -> shell.chrome.home
        },
        belowStatusBar = if (upPage) 0.dp else TeakChromeDefaults.TopBarHeight,
    )
}

private fun Modifier.searchTabBarMotion(shell: MainShellState) = graphicsLayer {
    val progress = shell.bottom.bottomTabBarProgress.value
    translationY = 96.dp.toPx() * progress
    scaleX = 1f - 0.4f * progress
    scaleY = scaleX
}
