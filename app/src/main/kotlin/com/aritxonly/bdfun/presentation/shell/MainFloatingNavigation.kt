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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.navigation.TeakFloatingTabBarDefaults
import com.aritxonly.teakui.navigation.LocalTeakDockLabelsVisible
import com.aritxonly.teakui.AdaptiveDockItem
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.teakui.interaction.blockTouches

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
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .graphicsLayer {
                alpha = visual.tabBarAlpha
                translationX = -visual.discSlot * visual.discShift.toPx()
            }
            .blockTouches(visual.tabBarCovered)
            .navigationBarsPadding()
            .padding(
                start = if (wideFold) 12.dp else 16.dp,
                top = 12.dp,
                end = if (wideFold) 12.dp else 16.dp,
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
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.wrapContentWidth().widthIn(max = maximumGroupWidth),
                        horizontalArrangement = Arrangement.spacedBy(detachedSpacing),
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
                                modifier = Modifier.weight(1f, fill = false).widthIn(max = maximumDockWidth).homePortraitHold(tabItems.size, slotHeight + detachedSpacing, !visual.tabBarCovered),
                                selectedColor = selectedColor,
                                action = { MainDockStack(settings, visual, onBottomSearch, onOpenVideo) },
                            )
                        }
                    }
                }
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
