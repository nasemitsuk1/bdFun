package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.teakui.material.TeakSlotButton
import com.aritxonly.teakui.modal.MiuixBottomSheet
import com.aritxonly.teakui.settings.TeakCheckbox
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CreateCollectionSheet(
    show: Boolean, group: Boolean, onDismiss: () -> Unit, onCreated: (Long, String) -> Unit,
) {
    val store = LocalCollectionDependencies.current
    val noun = if (group) "分组" else "收藏夹"
    val field = rememberTextFieldState()
    val name = field.text.toString()
    var isPublic by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val colors = MiuixTheme.colorScheme
    LaunchedEffect(name) { error = null }
    LaunchedEffect(show) {
        if (show) { field.clearText(); isPublic = true; error = null }
    }
    MiuixBottomSheet(show = show, title = "新建$noun", onDismissRequest = onDismiss,
        allowDismiss = !busy, maxBodyHeight = 340.dp,
    ) { padding ->
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(padding).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            BasicTextField(state = field, enabled = !busy,
                lineLimits = TextFieldLineLimits.SingleLine, textStyle = TextStyle(color = colors.onSurface, fontSize = 16.sp),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth().squircleSurface(colors.surface, 20.dp).padding(16.dp),
                decorator = { input ->
                    Box {
                        if (name.isEmpty()) Text("请输入${noun}名称", color = colors.onSurfaceVariantSummary)
                        input()
                    }
                })
            if (!group) Row(Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null, enabled = !busy) { isPublic = !isPublic }
                .padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("公开收藏夹", Modifier.weight(1f), color = colors.onSurface)
                TeakCheckbox(state = if (isPublic) ToggleableState.On else ToggleableState.Off,
                    onClick = null, enabled = !busy)
            }
            error?.let { Text(it, color = colors.onSurfaceVariantSummary) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TeakSlotButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Text("取消")
                }
                TeakSlotButton(enabled = !busy && name.isNotBlank(), modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = colors.primary, disabledColor = colors.primary,
                        contentColor = colors.onPrimary, disabledContentColor = colors.onPrimary.copy(alpha = .65f)), onClick = {
                        if (busy) return@TeakSlotButton
                        val title = name.trim()
                        busy = true
                        scope.launch {
                            try {
                                val result = if (group) store.groups.createGroup(title)
                                else store.folders.createFolder(title, !isPublic)
                                when (result) {
                                    is Outcome.Success -> { onCreated(result.value, title); onDismiss() }
                                    is Outcome.Failure -> error = result.error.messageOr("新建${noun}失败")
                                }
                            } finally { busy = false }
                        }
                    }) { Text(if (busy) "正在创建…" else "创建", color = colors.onPrimary.copy(alpha = if (busy || name.isBlank()) .65f else 1f)) }
            }
        }
    }
}
