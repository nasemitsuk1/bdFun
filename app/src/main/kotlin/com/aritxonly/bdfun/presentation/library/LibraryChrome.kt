package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.chrome.TeakTopGlassButton
import com.aritxonly.teakui.chrome.teakGlassGlyphColor
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.aritxonly.teakui.material.LocalTeakBackdrop
import com.aritxonly.teakui.material.LocalTeakMaterialSpec
import com.aritxonly.teakui.material.TeakGlassRecipes
import com.aritxonly.teakui.material.TeakGlassSurface
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.chrome.isWideFoldTopBar
import com.aritxonly.teakui.navigation.TeakFloatingTabBarDefaults
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import com.aritxonly.bdfun.feature.library.application.LibraryUiState
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.MoveFile
import top.yukonga.miuix.kmp.icon.extended.Share
import com.aritxonly.teakui.navigation.TeakMorphMenuAnchor
import com.aritxonly.teakui.navigation.TeakMorphMenuState
import com.aritxonly.teakui.TeakMenuItem
import com.aritxonly.bdfun.core.domain.supportsAutoContinue

@Composable
fun LibraryTopActions(menuState: TeakMorphMenuState) {
    val LibraryPageBus = LocalPageChromeState.current

    com.aritxonly.teakui.chrome.TeakToolGroup {
        TeakTopGlassButton(onClick = { LibraryPageBus.requestSearch() }) {
            LibrarySearchGlyph()
        }
        // 省略号现在走 BiliPai 同款形变菜单：按钮被吸进玻璃，菜单从按钮位置长出来。
        TeakMorphMenuAnchor(menuState) { onClick ->
            TeakTopGlassButton(onClick = onClick) {
                LibraryThreeDotsGlyph()
            }
        }
    }
}

@Composable
fun LibraryMorphMenuContent(mode: Int, onCreate: () -> Unit, dismiss: (after: () -> Unit) -> Unit) {
    val LibraryPageBus = LocalPageChromeState.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var enabled by androidx.compose.runtime.remember(mode) { androidx.compose.runtime.mutableStateOf(libraryAutoContinue(context, mode)) }

    if (libraryPlaybackSource(mode).supportsAutoContinue()) TeakMenuItem(
        text = "自动续播",
        selected = enabled,
        onClick = { dismiss { enabled = !enabled; setLibraryAutoContinue(context, mode, enabled) } },
    )

    if (mode == 0) TeakMenuItem(text = "新建收藏夹", onClick = { dismiss(onCreate) })
    TeakMenuItem(
        text = "回到顶部",
        onClick = { dismiss { LibraryPageBus.requestScrollTop() } },
    )
    TeakMenuItem(
        text = "批量管理",
        onClick = { dismiss { LibraryPageBus.requestBatch() } },
    )
}

@Composable
internal fun LibraryEditButton(cancel: Boolean, editor: CollectionEditor? = null) {
    val chrome = LocalPageChromeState.current
    TeakTopGlassButton(onClick = {
        if (editor?.selection?.state?.value?.active == true) {
            if (cancel) editor.close() else editor.toggleAll()
        } else chrome.sendBatchAction(if (cancel) "cancel" else "all")
    }) {
        val icon = when {
            cancel -> teakIcons.Close
            LocalTeakThemeMode.current == ThemeMode.Origin -> MiuixIcons.Demibold.SelectAll
            else -> MiuixIcons.Regular.SelectAll
        }
        Icon(icon, if (cancel) "取消" else "全选", Modifier.size(TeakChromeDefaults.currentTopBarIconSize),
            tint = teakGlassGlyphColor())
    }
}

internal fun libraryLink(bvid: String, epId: Long) = if (epId > 0)
    "https://www.bilibili.com/bangumi/play/ep$epId" else "https://www.bilibili.com/video/$bvid"

internal fun LibraryUiState.selectedLinks(mode: Int, ids: Set<String>): String {
    if (mode == 0) {
        return favorites.videos.filter { it.bvid in ids }
            .joinToString("\n") { libraryLink(it.bvid, it.recommendationEpisodeId) }
    }
    val rows = if (mode == 1) history.entries else watchLater
    return rows.filter { it.bvid in ids }.joinToString("\n") { libraryLink(it.bvid, it.epId) }
}

@Composable
internal fun LibraryBatchOverlay(runtime: LibraryRuntime?, raised: Boolean) {
    val chrome = LocalPageChromeState.current
    val panel = rememberSharePanel()
    if (runtime == null) return
    val enabled = chrome.batchCount > 0
    val transfer = runtime.currentMode == 0
    BatchActionDock(chrome.batchVisible, raised, if (transfer) 3 else 2) {
        EditAction(if (transfer) "发送" else "分享", MiuixIcons.Share, enabled) {
            runtime.data.state.value.selectedLinks(runtime.currentMode, runtime.interaction.state.value.selected)
                .takeIf { it.isNotBlank() }?.let { panel.open(it) }
        }
        if (transfer) {
            EditAction("移动", MiuixIcons.MoveFile, enabled) { chrome.sendBatchAction("move") }
        }
        EditAction("删除", MiuixIcons.Delete, enabled) { chrome.sendBatchAction("delete") }
    }
}

@Composable
internal fun CollectionDeleteDock(editor: CollectionEditor, raised: Boolean) {
    val state by editor.selection.state.collectAsState()
    BatchActionDock(state.active, raised, 1) {
        EditAction("删除", MiuixIcons.Delete, state.checked.isNotEmpty() && !state.busy) {
            editor.askDelete()
        }
    }
    CollectionDeleteConfirmation(editor)
}

@Composable
private fun BatchActionDock(visible: Boolean, raised: Boolean, count: Int, actions: @Composable RowScope.() -> Unit) {
    val baseSpacing = if (isWideFoldTopBar() || LocalTeakThemeMode.current == ThemeMode.Origin) 0.dp else 4.dp
    val bottomSpacing = if (raised) baseSpacing + TeakChromeDefaults.RaisedBottomBarExtra else baseSpacing
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        androidx.compose.animation.AnimatedVisibility(
            visible = visible,
            enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut(),
        ) {
            TeakGlassSurface(
                modifier = Modifier.navigationBarsPadding().padding(bottom = bottomSpacing)
                    .widthIn(max = TeakFloatingTabBarDefaults.maximumDockWidth(count))
                    .fillMaxWidth().height(TeakFloatingTabBarDefaults.CurrentHeight),
                shape = TeakFloatingTabBarDefaults.ContainerShape,
                recipe = TeakGlassRecipes.floatingNavigation(LocalTeakMaterialSpec.current.fineTuning),
                backdrop = LocalTeakBackdrop.current,
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = TeakFloatingTabBarDefaults.HorizontalContentPadding)) {
                    actions()
                }
            }
        }
    }
}

@Composable
private fun RowScope.EditAction(label: String, icon: ImageVector, enabled: Boolean, action: () -> Unit) {
    val color = teakGlassGlyphColor().let { if (enabled) it else it.copy(alpha = .38f) }
    Column(Modifier.weight(1f).fillMaxHeight().clickable(enabled = enabled, onClick = action),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(TeakFloatingTabBarDefaults.TabIconSize), tint = color)
        Text(label, color = color, fontSize = 10.sp, lineHeight = 11.sp, maxLines = 1)
    }
}

@Composable
internal fun LibrarySearchGlyph() {
    top.yukonga.miuix.kmp.basic.Icon(
        imageVector = teakIcons.Search,
        contentDescription = "搜索",
        tint = teakGlassGlyphColor(),
        modifier = Modifier.size(TeakChromeDefaults.currentTopBarIconSize),
    )
}

@Composable
internal fun LibraryThreeDotsGlyph() {
    top.yukonga.miuix.kmp.basic.Icon(
        imageVector = teakIcons.More,
        contentDescription = "更多",
        tint = teakGlassGlyphColor(),
        modifier = Modifier.size(TeakChromeDefaults.currentTopBarIconSize),
    )
}
