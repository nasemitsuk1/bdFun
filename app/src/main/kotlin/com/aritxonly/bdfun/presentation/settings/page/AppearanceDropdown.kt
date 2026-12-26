package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.TeakMenuItem
import com.aritxonly.teakui.settings.TeakSettingsActionRow
import kotlinx.coroutines.launch

internal val appearanceDropdownKeys = setOf("dark_mode", "color_style", "design_style", "interface_style")

@Composable
internal fun AppearanceDropdown(
    title: String, options: List<String>, selected: Int, onSelected: (Int) -> Unit, closedValue: String? = null,
) {
    if (options.isEmpty()) return
    var anchor by remember { mutableStateOf(Rect.Zero) }
    var expanded by remember { mutableStateOf(false) }
    var pending by remember(options) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val applySelection by rememberUpdatedState(onSelected)
    Box(Modifier.fillMaxWidth().onGloballyPositioned { anchor = it.boundsInWindow() }) {
        TeakSettingsActionRow(title, closedValue ?: options.getOrNull(selected).orEmpty()) {
            if (pending == null) expanded = true
        }
    }
    TeakGlassMenu(
        visible = expanded, onDismiss = { expanded = false },
        anchorInWindow = anchor, minWidth = 220.dp, maxWidth = 220.dp,
    ) {
        // 菜单项在退场动画期间仍保留。等实际移出组合，再于下一帧切换整页主题。
        DisposableEffect(Unit) {
            onDispose {
                val choice = pending
                if (choice != null) scope.launch {
                    withFrameNanos { }
                    if (pending == choice) {
                        pending = null
                        applySelection(choice)
                    }
                }
            }
        }
        options.forEachIndexed { index, label ->
            TeakMenuItem(text = label, selected = selected == index, onClick = {
                if (expanded) {
                    if (index != selected) pending = index
                    expanded = false
                }
            })
        }
    }
}
