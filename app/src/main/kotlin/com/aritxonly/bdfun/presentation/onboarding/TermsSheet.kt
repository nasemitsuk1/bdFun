package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teakui.TeakIconButton
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.material.TeakSlotButton
import com.aritxonly.teakui.modal.MiuixBottomSheet
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun TermsSheet(show: Boolean, onDismiss: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    MiuixBottomSheet(
        show = show,
        title = "使用条款与免责声明",
        onDismissRequest = onDismiss,
        startAction = {
            TeakIconButton(onClick = onDismiss) { Icon(teakIcons.Close, "关闭") }
        },
        bottomBar = {
            TeakSlotButton(
                onClick = onDismiss, colors = ButtonDefaults.buttonColorsPrimary(), cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            ) { Text("完成", color = colors.onPrimary) }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(TERMS_SECTIONS) { section ->
                Text(section, color = colors.onSurfaceVariantSummary, fontSize = 14.sp, lineHeight = 23.sp)
            }
            item { Spacer(Modifier.height(4.dp)) }
        }
    }
}
