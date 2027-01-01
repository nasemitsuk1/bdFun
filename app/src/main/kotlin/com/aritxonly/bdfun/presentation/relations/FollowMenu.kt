package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.bdfun.core.domain.FollowSettings
import com.aritxonly.bdfun.core.model.user.FollowingGroup
import com.aritxonly.bdfun.feature.library.presentation.FavoriteFolderOption
import com.aritxonly.bdfun.feature.library.presentation.FavoriteFolderSheet
import com.aritxonly.bdfun.feature.library.presentation.FavoriteFolderSheetUiState
import com.aritxonly.teakui.modal.MiuixBottomSheet
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalGroupsChanged = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
internal fun followMenu(mid: Long, followed: Boolean, toggle: () -> Unit): () -> Unit {
    var open by remember(mid) { mutableStateOf(false) }
    if (open) key(mid) { FollowOptions(mid, followed, toggle) { open = false } }
    return { open = true }
}

@Composable
private fun FollowOptions(mid: Long, followed: Boolean, toggle: () -> Unit, close: () -> Unit) {
    val dependencies = LocalCollectionDependencies.current
    val groups = dependencies.groups
    val groupsChanged = LocalGroupsChanged.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    var show by remember { mutableStateOf(true) }
    var grouping by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf<FollowSettings?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var autoFollowing by remember { mutableStateOf(false) }
    LaunchedEffect(followed, retry) {
        if (autoFollowing) return@LaunchedEffect
        settings = null
        error = null
        if (followed) when (val result = groups.settings(mid)) {
            is Outcome.Success -> settings = result.value
            is Outcome.Failure -> error = result.error.messageOr("读取失败")
        }
    }
    fun message(text: String) = android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
    suspend fun ensureFollowed(): String? {
        if (followed) return null
        autoFollowing = true
        try {
            return when (val result = dependencies.followActions.ensureFollowed(mid) { toggle() }) {
                is Outcome.Success -> {
                    settings = FollowSettings(false, emptySet())
                    groupsChanged()
                    null
                }
                is Outcome.Failure -> result.error.messageOr("关注失败")
            }
        } finally { autoFollowing = false }
    }
    val special = settings?.special == true
    val ready = !followed || settings != null
    MiuixBottomSheet(show = show, title = "关注选项", maxBodyHeight = 360.dp, allowDismiss = !busy,
        onDismissRequest = { show = false }, onDismissFinished = close) { padding ->
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(padding)
            .padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FollowOption(busy, if (followed) "取消关注" else "关注", danger = followed) { show = false; toggle() }
            FollowOption(busy, if (special) "取消特别关注" else "加入特别关注", ready, primary = !special) {
                busy = true
                scope.launch {
                    try {
                        if (!special) ensureFollowed()?.let { message(it); return@launch }
                        when (val result = groups.setSpecial(mid, !special)) {
                            is Outcome.Success -> {
                                groupsChanged()
                                message(if (special) "已取消特别关注" else "已加入特别关注")
                                show = false
                            }
                            is Outcome.Failure -> message(result.error.messageOr("设置失败"))
                        }
                    } finally { busy = false }
                }
            }
            FollowOption(busy, "设置分组", ready) { grouping = true }
            if (followed && error != null) Text("$error，点击重试", Modifier.clickable { retry++ }, color = colors.primary)
            else if (followed && settings == null) Text("正在读取关注信息…", color = colors.onSurfaceVariantSummary)
        }
    }
    GroupPicker(grouping, mid, settings?.groupIds.orEmpty(), ensureFollowed = { ensureFollowed() }, onDismiss = { grouping = false },
            onSaved = { groupsChanged(); grouping = false; show = false; message("分组已保存") })
}

@Composable
private fun FollowOption(busy: Boolean, title: String, enabled: Boolean = true, danger: Boolean = false,
    primary: Boolean = false, action: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val background = if (enabled && primary) colors.primary else colors.surface.copy(alpha = .65f)
    Text(title, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = when {
        !enabled -> colors.onSurfaceVariantSummary
        danger -> androidx.compose.ui.graphics.Color(0xFFFF3B30)
        primary -> colors.onPrimary
        else -> colors.onSurface
    },
        modifier = Modifier.fillMaxWidth().squircleSurface(background, 20.dp)
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = action).padding(16.dp))
}

@Composable
private fun GroupPicker(show: Boolean, mid: Long, initial: Set<Long>, ensureFollowed: suspend () -> String?, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val store = LocalCollectionDependencies.current.groups
    val activity = androidx.activity.compose.LocalActivity.current as? com.aritxonly.bdfun.VideoActivity
    val page = if (activity != null) LocalVideoPageState.current else null
    val videoHeight = rememberVideoSheetMaxHeight(page?.playerBottomPx ?: 0f, page?.fullscreen ?: false)
    val groupsChanged = LocalGroupsChanged.current
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf(emptyList<FollowingGroup>()) }
    var selected by remember { mutableStateOf(initial) }
    var creating by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(show) {
        if (show) {
            loading = true
            selected = initial
            error = null
            when (val result = store.groups()) {
                is Outcome.Success -> groups = result.value.filter { it.id > 0 }
                is Outcome.Failure -> error = result.error.messageOr("分组加载失败，请重新打开")
            }
            loading = false
        }
    }
    FavoriteFolderSheet(show = show, state = FavoriteFolderSheetUiState(
        title = "设置分组", description = error ?: "可选择多个分组，取消全部勾选可移回默认分组",
        folders = groups.map { FavoriteFolderOption(it.id, it.name, it.count, it.id in selected, "人") },
        loading = loading, pendingFolderId = if (saving) -1L else null, emptyMessage = "还没有自定义分组",
    ), onDismiss = onDismiss, onSelect = { id -> selected = if (id in selected) selected - id else selected + id },
        createLabel = "新建分组", maxBodyHeight = videoHeight.takeIf { activity != null }, onCreate = { creating = true }, onConfirm = {
            if (selected == initial) onDismiss()
            else if (!saving) {
                saving = true
                scope.launch {
                    try {
                        val ids = selected
                        ensureFollowed()?.let { error = it; return@launch }
                        when (val result = store.setGroups(mid, ids)) {
                            is Outcome.Success -> onSaved()
                            is Outcome.Failure -> error = result.error.messageOr("分组保存失败")
                        }
                    } finally { saving = false }
                }
            }
        })
    CreateCollectionSheet(creating, group = true, onDismiss = { creating = false }) { id, name ->
        groupsChanged()
        groups = groups + FollowingGroup(id, name, 0)
        selected = selected + id
    }
}
