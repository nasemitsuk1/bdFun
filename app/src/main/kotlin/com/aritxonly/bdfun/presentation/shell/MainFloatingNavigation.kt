package com.aritxonly.bdfun

import com.aritxonly.teakui.theme.TeakStyle

import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.chrome.isWideFoldTopBar

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.navigation.TeakFloatingTabBarDefaults
import com.aritxonly.teakui.navigation.LocalTeakDockLabelsVisible
import com.aritxonly.teakui.AdaptiveDockItem
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.teakui.interaction.blockTouches

internal val LocalBottomButtonEdgePaddingCallback = staticCompositionLocalOf<(Dp?) -> Unit> { {} }

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.MainFloatingNavigation(
    settings: SettingsBindings, tabItems: List<AdaptiveDockItem>, selectedKey: String,
    onBarItem: (AdaptiveDockItem) -> Unit, onBarDrag: (AdaptiveDockItem) -> Unit,
    visual: MainBottomNavigationVisual, onBottomSearch: () -> Unit, onOpenWatchLater: () -> Unit,
    onOpenVideo: (com.aritxonly.bdfun.core.model.video.VideoItem) -> Unit,
) {

    val wideFold = isWideFoldTopBar()
    val hasSearch = TeakStyle.fromStoredValue(settings.interfaceStyle).layout.hasBottomSearch
    val origin = LocalTeakThemeMode.current == ThemeMode.Origin
    val bottomSpacing = if (wideFold || origin) 0.dp else 4.dp
    val slotHeight = TeakFloatingTabBarDefaults.CurrentHeight
    val detachedSpacing = TeakFloatingTabBarDefaults.DetachedSpacing
    val maximumDockWidth = TeakFloatingTabBarDefaults.maximumDockWidth(tabItems.size) +
        (if (hasSearch) slotHeight + detachedSpacing else 0.dp) +
        TeakFloatingTabBarDefaults.DockHorizontalPadding * 2
    val maximumGroupWidth = maximumDockWidth + (if (hasSearch) slotHeight + detachedSpacing else 0.dp)
    val selectedColor = if (hasSearch) Color(0xFFFB7299) else visual.barSelectedColor
    val horizontalPadding = if (wideFold) 12.dp else 16.dp
    val onEdgePaddingChange = LocalBottomButtonEdgePaddingCallback.current
    LaunchedEffect(hasSearch) {
        if (!hasSearch) onEdgePaddingChange(null)
    }
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .graphicsLayer {
                alpha = visual.tabBarAlpha.floatValue
                translationX = -visual.discSlot * visual.discShift.toPx()
            }
            .blockTouches(visual.tabBarCovered)
            .navigationBarsPadding()
            .padding(
                start = horizontalPadding,
                top = 12.dp,
                end = horizontalPadding,
                bottom = if (settings.bottomBarRaise) {
                    bottomSpacing + TeakChromeDefaults.RaisedBottomBarExtra
                } else {
                    bottomSpacing
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            com.aritxonly.teakui.LocalAdaptiveDockHeight provides slotHeight,
        ) {
            if (hasSearch) {
                val metrics = MainDockMetrics(
                    slotHeight = slotHeight,
                    detachedSpacing = detachedSpacing,
                    maximumDockWidth = maximumDockWidth,
                    maximumGroupWidth = maximumGroupWidth,
                    selectedColor = selectedColor,
                )
                MainSearchDock(
                    settings = settings,
                    tabItems = tabItems,
                    selectedKey = selectedKey,
                    onBarItem = onBarItem,
                    onBarDrag = onBarDrag,
                    visual = visual,
                    horizontalPadding = horizontalPadding,
                    metrics = metrics,
                    onBottomSearch = onBottomSearch,
                    onOpenWatchLater = onOpenWatchLater,
                    onOpenVideo = onOpenVideo,
                )
            } else {
                com.aritxonly.teakui.AdaptiveDock(
                    items = tabItems, selectedKey = selectedKey,
                    onSelect = { key -> tabItems.firstOrNull { it.key == key }?.let(onBarItem) },
                    onDragSelect = { key -> tabItems.firstOrNull { it.key == key }?.let(onBarDrag) },
                    modifier = Modifier.wrapContentWidth().widthIn(max = maximumDockWidth).fillMaxWidth()
                        .padding(horizontal = TeakFloatingTabBarDefaults.DockHorizontalPadding).homePortraitHold(tabItems.size, 0.dp, !visual.tabBarCovered),
                    selectedColor = visual.barSelectedColor,
                )
            }
        }
    }
}

private data class MainDockMetrics(
    val slotHeight: Dp,
    val detachedSpacing: Dp,
    val maximumDockWidth: Dp,
    val maximumGroupWidth: Dp,
    val selectedColor: Color,
)

@Composable
private fun MainSearchDock(
    settings: SettingsBindings,
    tabItems: List<AdaptiveDockItem>,
    selectedKey: String,
    onBarItem: (AdaptiveDockItem) -> Unit,
    onBarDrag: (AdaptiveDockItem) -> Unit,
    visual: MainBottomNavigationVisual,
    horizontalPadding: Dp,
    metrics: MainDockMetrics,
    onBottomSearch: () -> Unit,
    onOpenWatchLater: () -> Unit,
    onOpenVideo: (com.aritxonly.bdfun.core.model.video.VideoItem) -> Unit,
) {
    val density = LocalDensity.current
    val onEdgePaddingChange = LocalBottomButtonEdgePaddingCallback.current
    var boxWidthPx by remember { mutableIntStateOf(0) }
    var rowWidthPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(horizontalPadding, boxWidthPx, rowWidthPx) {
        if (boxWidthPx > 0 && rowWidthPx > 0) {
            val sideGap = with(density) { ((boxWidthPx - rowWidthPx).coerceAtLeast(0) / 2f).toDp() }
            onEdgePaddingChange(horizontalPadding + sideGap)
        }
    }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { boxWidthPx = it.width },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .widthIn(max = metrics.maximumGroupWidth)
                .onSizeChanged { rowWidthPx = it.width },
            horizontalArrangement = Arrangement.spacedBy(metrics.detachedSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainBottomWatchLaterButton(onClick = onOpenWatchLater)
            androidx.compose.runtime.CompositionLocalProvider(
                LocalTeakDockLabelsVisible provides false,
            ) {
                com.aritxonly.teakui.AdaptiveDock(
                    items = tabItems, selectedKey = selectedKey,
                    onSelect = { key -> tabItems.firstOrNull { it.key == key }?.let(onBarItem) },
                    onDragSelect = { key -> tabItems.firstOrNull { it.key == key }?.let(onBarDrag) },
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = metrics.maximumDockWidth)
                        .homePortraitHold(tabItems.size, metrics.slotHeight + metrics.detachedSpacing, !visual.tabBarCovered),
                    selectedColor = metrics.selectedColor,
                    action = { MainDockStack(settings, visual, onBottomSearch, onOpenVideo) },
                )
            }
        }
    }
}
