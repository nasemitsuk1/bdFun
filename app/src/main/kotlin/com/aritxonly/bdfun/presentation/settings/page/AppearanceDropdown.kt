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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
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
        // 与 Hyper 的下拉设置使用同一尾部图标，保留菜单退场后才切换主题的时序。
        BasicComponent(
            title = title,
            role = Role.DropdownList,
            onClick = { if (pending == null) expanded = true },
            endActions = {
                val color = MiuixTheme.colorScheme.onSurfaceVariantActions
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = closedValue ?: options.getOrNull(selected).orEmpty(),
                        modifier = Modifier.padding(end = 8.dp).weight(1f, fill = false),
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = color,
                        textAlign = TextAlign.End,
                    )
                    DropdownArrowEndAction(actionColor = color)
                }
            },
        )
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
