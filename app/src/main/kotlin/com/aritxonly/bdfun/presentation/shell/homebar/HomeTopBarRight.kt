package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.chrome.teakGlassGlyphColor
import com.aritxonly.teakui.chrome.teakOriginChromeFeedback
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aritxonly.teakui.material.TeakGlassIconButton
import com.aritxonly.bdfun.BrandPink

@Composable
internal fun HomeTopBarRight(content: HomeTopBarContent, search: HomeTopBarSearch,
    actions: HomeTopBarActions, material: HomeTopBarMaterial) {
    val glyphColor = if (LocalTeakThemeMode.current == ThemeMode.Origin) teakGlassGlyphColor() else BrandPink
    val searchActive = search.active
    val unreadCount = content.unreadCount
    val onOpenMessages = actions.onOpenMessages
    val recipe = material.recipe
    val backdrop = material.backdrop
    val classic = com.aritxonly.teakui.theme.TeakUiStyle.isClassic
    if (searchActive) return
    if (classic) {
        UnreadBadgeHost(count = unreadCount) {
            Box(
                modifier = Modifier
                    .size(TeakChromeDefaults.currentTopBarButtonSize)
                    .teakOriginChromeFeedback()
                    .clickable(interactionSource = null, indication = null, onClick = onOpenMessages),
                contentAlignment = Alignment.Center,
            ) {
                Icon(teakIcons.Messages, contentDescription = "消息", tint = glyphColor,
                    modifier = Modifier.size(TeakChromeDefaults.currentTopBarIconSize))
            }
        }
    } else {
        UnreadBadgeHost(count = unreadCount) {
            TeakGlassIconButton(
                topBarTool = true,
                flatBackgroundAlpha = com.aritxonly.teakui.material.TeakGlassDefaults.flatBackgroundAlpha(),
                onClick = onOpenMessages, size = TeakChromeDefaults.currentTopBarButtonSize, recipe = recipe, backdrop = backdrop,
            ) {
                Icon(teakIcons.Messages, contentDescription = "消息", tint = glyphColor,
                    modifier = Modifier.size(TeakChromeDefaults.currentTopBarIconSize))
            }
        }
    }

}
