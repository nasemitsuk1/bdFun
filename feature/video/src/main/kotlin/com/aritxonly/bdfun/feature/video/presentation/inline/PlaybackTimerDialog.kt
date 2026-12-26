package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.modal.MiuixBottomSheet
import com.kyant.shapes.Capsule

internal fun customTimerMinutes(text: String): Int? {
    if (text.isEmpty() || text.any { it !in '0'..'9' }) return null
    return text.toIntOrNull()?.takeIf { it in 1..1440 }
}

fun timerLabel(deadline: Long): String {
    val remaining = deadline - System.currentTimeMillis()
    return if (remaining > 0) "剩余${(remaining + 59_999) / 60_000}分钟" else "不开启"
}

@Composable
fun rememberPlaybackTimer(deadline: Long, onChange: (Long) -> Unit): () -> Unit {
    var open by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    MiuixBottomSheet(
        show = open, title = "定时关闭", onDismissRequest = { open = false },
        maxBodyHeight = 320.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        contentFadeHeight = 0.dp,
    ) { padding ->
        val minutes = customTimerMinutes(input)
        fun applyMinutes(value: Int) {
            onChange(if (value == 0) 0L else System.currentTimeMillis() + value * 60_000L)
            open = false
        }
        Column(Modifier.fillMaxWidth().padding(padding).imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(15, 30, 60).forEach { value ->
                        TextButton(onClick = { applyMinutes(value) }) { Text("${value}分钟") }
                    }
                }
                OutlinedTextField(
                    value = input, onValueChange = { input = it }, singleLine = true,
                    shape = Capsule(),
                    label = { Text("自定义分钟数（1–1440）") },
                    isError = input.isNotEmpty() && minutes == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                    if (deadline > 0) TextButton(onClick = { applyMinutes(0) }) { Text("关闭定时") }
                    TextButton(onClick = { open = false }) { Text("取消") }
                    TextButton(enabled = minutes != null, onClick = { minutes?.let(::applyMinutes) }) { Text("确定") }
                }
        }
    }
    return { input = ""; open = true }
}
