package com.aritxonly.bdfun

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.ui.TeakGlassMenu
import com.aritxonly.bdfun.ui.rememberTeakHaptics
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.material.LocalTeakBackdrop
import com.aritxonly.teakui.material.LocalTeakMaterialSpec
import com.aritxonly.teakui.material.TeakGlassRecipes
import com.aritxonly.teakui.material.TeakGlassSurface
import com.aritxonly.teakui.material.TeakLensCapsule
import com.aritxonly.teakui.navigation.TeakFloatingTabBarDefaults
import com.aritxonly.teakui.systemMaterial
import kotlinx.coroutines.TimeoutCancellationException
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.semantics.onClick as semanticsClick

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MainBottomWatchLaterButton(onClick: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberTeakHaptics()
    val size = TeakFloatingTabBarDefaults.CurrentHeight
    var menuVisible by remember { mutableStateOf(false) }
    var anchorInWindow by remember { mutableStateOf(Rect.Zero) }
    val latestOnClick by rememberUpdatedState(onClick)

    val interactiveButton = Modifier
        .size(size)
        .onGloballyPositioned { anchorInWindow = it.boundsInWindow() }
        .semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = "稍后再看"
            semanticsClick { latestOnClick(); true }
        }
        .watchLaterPressGesture(
            longPressTimeoutMs = 240L,
            onLongPress = {
                haptics.longPress()
                menuVisible = true
            },
            onTap = { latestOnClick() },
        )

    WatchLaterButtonSurface(interactiveButton) {
        Icon(
            imageVector = ImageVector.vectorResource(id = R.drawable.ic_nav_watch_later_filled),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.size(TeakFloatingTabBarDefaults.DetachedIconSize),
        )
    }

    WatchLaterQuickMenu(
        visible = menuVisible,
        anchorInWindow = anchorInWindow,
        onDismiss = { menuVisible = false },
        onSelect = { navigate ->
            menuVisible = false
            haptics.tap()
            navigate(context)
        },
    )
}

private fun Modifier.watchLaterPressGesture(
    longPressTimeoutMs: Long,
    onLongPress: () -> Unit,
    onTap: () -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var cancelled = false
        val finishedBeforeTimeout = withTimeoutOrNull(longPressTimeoutMs) {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    break
                }
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    cancelled = true
                    break
                }
            }
            true
        }
        when {
            finishedBeforeTimeout == null -> {
                onLongPress()
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
            !cancelled -> onTap()
        }
    }
}

@Composable
private fun WatchLaterButtonSurface(
    modifier: Modifier,
    icon: @Composable () -> Unit,
) {
    when (LocalTeakThemeMode.current) {
        ThemeMode.Origin -> TeakGlassSurface(
            modifier = modifier.systemMaterial(interactive = true),
            shape = TeakLensCapsule,
            neutralChrome = true,
        ) { icon() }
        ThemeMode.Color -> Box(
            modifier = modifier.systemMaterial(interactive = true),
            contentAlignment = Alignment.Center,
        ) { icon() }
        else -> {
            val recipe = TeakGlassRecipes.floatingNavigation(LocalTeakMaterialSpec.current.fineTuning)
            TeakGlassSurface(
                modifier = modifier,
                shape = CircleShape,
                recipe = recipe,
                backdrop = LocalTeakBackdrop.current,
            ) { icon() }
        }
    }
}

@Composable
private fun WatchLaterQuickMenu(
    visible: Boolean,
    anchorInWindow: Rect,
    onDismiss: () -> Unit,
    onSelect: ((android.content.Context) -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val menuGapPx = with(density) { 5.dp.toPx() }
    val menuStartOffsetPx = with(density) { 10.dp.toPx() }
    val menuAnchor = if (anchorInWindow == Rect.Zero) {
        Rect.Zero
    } else {
        val anchorY = (anchorInWindow.top - menuGapPx).coerceAtLeast(0f)
        Rect(
            left = anchorInWindow.left + menuStartOffsetPx,
            top = anchorY,
            right = anchorInWindow.right + menuStartOffsetPx,
            bottom = anchorY,
        )
    }

    TeakGlassMenu(
        visible = visible,
        onDismiss = onDismiss,
        anchorInWindow = menuAnchor,
        minWidth = 108.dp,
        maxWidth = 120.dp,
    ) {
        WatchLaterQuickMenuItem("离线缓存") { onSelect(::navigateToCache) }
        WatchLaterQuickMenuItem("历史记录") { onSelect(::navigateToHistory) }
        WatchLaterQuickMenuItem("我的收藏") { onSelect(::navigateToLibrary) }
        WatchLaterQuickMenuItem("软件设置") { onSelect(::navigateToSettings) }
    }
}

@Composable
private fun WatchLaterQuickMenuItem(
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}