package com.aritxonly.bdfun.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aritxonly.bdfun.LocalPlayerActivity
import com.aritxonly.bdfun.localplayer.LocalPlaybackQueue
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import com.aritxonly.bdfun.presentation.common.TeakCapsuleChip
import com.aritxonly.teak.common.navigation.TeakChip
import com.aritxonly.teak.common.navigation.TeakSlidingChipRow

internal data class LocalDownloadUiState(
    val granted: Boolean = false,
    val loading: Boolean = false,
    val items: List<LocalMediaFile> = emptyList(),
    val folder: String = "全部",
    val sort: LocalSortMode = LocalSortMode.Name,
    val onSelectFolder: (String) -> Unit = {},
    val onToggleSort: () -> Unit = {},
) {
    val folders: List<String>
        get() {
            val buckets = items.map { it.rootFolder }.distinct().sortedWith(::compareFolderLabels)
            return if (buckets.any { it != LOCAL_ROOT_LABEL }) listOf("全部") + buckets else listOf("全部")
        }

    val visible: List<LocalMediaFile>
        get() = sortLocalMedia(items, folder, sort)
}

@Composable
internal fun rememberLocalDownloadState(active: Boolean): LocalDownloadUiState {
    var granted by remember { mutableStateOf(hasAllFilesAccess()) }
    var loading by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<LocalMediaFile>>(emptyList()) }
    var folder by remember { mutableStateOf("全部") }
    var sort by remember { mutableStateOf(LocalSortMode.Name) }
    var reloadTick by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasAllFilesAccess()
                reloadTick++
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(active, granted, reloadTick) {
        if (!active || !granted) return@LaunchedEffect
        loading = true
        items = scanDownloadMedia()
        if (folder != "全部" && items.none { it.rootFolder == folder }) folder = "全部"
        loading = false
    }

    return LocalDownloadUiState(
        granted = granted,
        loading = loading,
        items = items,
        folder = folder,
        sort = sort,
        onSelectFolder = { folder = it },
        onToggleSort = { sort = if (sort == LocalSortMode.Name) LocalSortMode.Time else LocalSortMode.Name },
    )
}

internal fun LazyListScope.localDownloadItems(state: LocalDownloadUiState, context: Context) {
    if (!state.granted) {
        item(key = "local-permission") { LocalPermissionCard { openAllFilesAccessSettings(context) } }
        return
    }
    if (state.loading && state.items.isEmpty()) {
        item(key = "local-loading") { LocalStatusRow("正在扫描 /Download ...") }
        return
    }
    if (state.items.isEmpty()) {
        item(key = "local-empty") { LocalStatusRow("/Download 目录下暂无音视频文件") }
        return
    }
    item(key = "local-filter-row") { LocalFilterRow(state) }
    val visible = state.visible
    itemsIndexed(visible, key = { _, item -> item.path }) { index, item ->
        LocalDownloadRow(item) { openLocalMedia(context, visible, index) }
    }
}

private fun openLocalMedia(context: Context, playlist: List<LocalMediaFile>, index: Int) {
    val target = playlist.getOrNull(index) ?: return
    if (!File(target.path).isFile) {
        context.showToast("文件不存在或已被移除")
        return
    }
    val paths = playlist.map { it.path }
    LocalPlaybackQueue.set(paths, index)
    val intent = Intent(context, LocalPlayerActivity::class.java)
        .putExtra("local_path", target.path)
        .putExtra("local_index", index)
    if (paths.size <= 100) {
        intent.putStringArrayListExtra("local_playlist", ArrayList(paths))
    }
    context.startActivity(intent)
}

@Composable
private fun LocalFilterRow(state: LocalDownloadUiState) {
    val folders = state.folders
    val chips = remember(folders) { folders.map { TeakChip(it, it) } }
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (folders.size > 1) {
            TeakSlidingChipRow(
                chips = chips,
                selectedKey = state.folder,
                onSelect = { chip -> state.onSelectFolder(chip.key as String) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
        } else {
            Spacer(Modifier.weight(1f))
        }
        TeakCapsuleChip(
            text = "${state.sort.label} ⇅",
            // 用中性底色避免和左侧选中目录抢主色焦点；如需高亮可改为 true
            selected = false,
            onClick = state.onToggleSort,
            horizontalPadding = 12.dp,
        )
    }
}

@Composable
private fun LocalChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            color = if (selected) colors.primary else colors.onBackgroundVariant,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun LocalDownloadRow(item: LocalMediaFile, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                color = colors.onBackground,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            val tag = if (item.isAudio) "音频" else "视频"
            val folderPrefix = if (item.folderTag.isNotEmpty()) "${item.folderTag} · " else ""
            val timeSuffix = formatLocalTime(item.lastModified).let { if (it.isNotEmpty()) " · $it" else "" }
            Text(
                text = "$folderPrefix$tag · ${formatCacheSize(item.sizeBytes)}$timeSuffix",
                color = colors.onBackgroundVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LocalPermissionCard(onGrant: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("需要「所有文件访问」权限以扫描 /Download", color = colors.onBackgroundVariant, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.primary)
                .clickable(onClick = onGrant)
                .padding(horizontal = 22.dp, vertical = 10.dp),
        ) {
            Text("前往授权", color = Color.White, fontSize = 14.sp)
        }
    }
}

@Composable
private fun LocalStatusRow(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = MiuixTheme.colorScheme.onBackgroundVariant, fontSize = 13.sp)
    }
}
