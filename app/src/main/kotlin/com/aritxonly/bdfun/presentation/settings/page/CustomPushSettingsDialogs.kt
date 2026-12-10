package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import com.aritxonly.bdfun.push.CustomPushConfig
import com.aritxonly.bdfun.push.ImportedPushConfig
import com.aritxonly.bdfun.push.PushChannelMode
import com.aritxonly.bdfun.push.PushConfigImportResult
import com.aritxonly.bdfun.push.PushConfigStore
import com.aritxonly.bdfun.push.PushConfigTransfer
import com.aritxonly.bdfun.push.PushDeliveryLogEntry
import com.aritxonly.teak.common.modal.AlertDialog
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun CustomPushDialogsHost(
    context: Context,
    config: CustomPushConfig,
    controller: CustomPushScreenController,
) {
    RelayUrlInputDialog(
        show = controller.showRelayDialog,
        initialUrl = config.fcmRelayUrl,
        onDismiss = { controller.showRelayDialog = false },
        onSave = { url ->
            PushConfigStore.setFcmRelayUrl(context, url)
            controller.showRelayDialog = false
            controller.statusMessage = if (url.isBlank()) "已清空 Relay 地址" else "已保存 Relay 地址"
        },
    )
    RotateKeyConfirmDialog(
        show = controller.showRotateKeyConfirm,
        onDismiss = { controller.showRotateKeyConfirm = false },
        onConfirm = {
            PushConfigStore.rotateSecretKey(context)
            controller.showRotateKeyConfirm = false
            controller.statusMessage = "已生成新的 AES-256 密钥，请同步更新服务端配置"
        },
    )
    DeliveryLogsDialog(
        show = controller.showLogsDialog,
        logs = config.deliveryLogs,
        onDismiss = { controller.showLogsDialog = false },
        onClear = { PushConfigStore.clearLogs(context) },
    )
    QrExportDialog(
        show = controller.showQrExportDialog,
        config = config,
        onDismiss = { controller.showQrExportDialog = false },
        onCopyJson = { json -> controller.copyText("推送配置 JSON", json) },
    )
    ImportConfigDialog(
        show = controller.showImportDialog,
        onDismiss = { controller.showImportDialog = false },
        onParsed = { imported ->
            controller.showImportDialog = false
            controller.pendingImportedConfig = imported
        },
    )
    ApplyImportConfirmDialog(
        pending = controller.pendingImportedConfig,
        onDismiss = { controller.pendingImportedConfig = null },
        onApply = { imported ->
            PushConfigStore.importConfig(context, imported)
            if (imported.suggestedMode == PushChannelMode.FCM_RELAY && config.fcmToken.isBlank()) {
                controller.fetchFcmToken(enableChannelAfterFetch = true)
            }
            controller.pendingImportedConfig = null
            controller.statusMessage = "已导入推送配置"
        },
    )
}

@Composable
private fun RelayUrlInputDialog(
    show: Boolean,
    initialUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var draft by remember { mutableStateOf(initialUrl) }
    LaunchedEffect(show, initialUrl) { if (show) draft = initialUrl }
    AlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        miuixTitle = "FCM 中转网关 URL",
        miuixSummary = "填写部署在 Cloudflare Workers 的中转网关地址（需 https://，留空则清除）",
        text = {
            TextField(
                value = draft,
                onValueChange = { draft = it },
                label = "https://push.example.com",
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        },
        confirmButton = {
            TextButton(text = "保存", onClick = { onSave(draft.trim()) }, modifier = Modifier.fillMaxWidth())
        },
        dismissButton = {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        },
    )
}

@Composable
private fun RotateKeyConfirmDialog(show: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        miuixTitle = "轮换 AES-256 密钥？",
        miuixSummary = "轮换后旧密钥签发的消息将被拦截，你需要同步把新密钥配置到发送端。",
        confirmButton = {
            TextButton(text = "确认轮换", onClick = onConfirm, modifier = Modifier.fillMaxWidth())
        },
        dismissButton = {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        },
    )
}

@Composable
private fun DeliveryLogsDialog(
    show: Boolean,
    logs: List<PushDeliveryLogEntry>,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }
    AlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        miuixTitle = "最近投递记录",
        text = {
            if (logs.isEmpty()) {
                Text("暂无投递记录", color = MiuixTheme.colorScheme.onSurfaceVariantActions, fontSize = 13.5.sp)
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    logs.forEach { entry ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${if (entry.accepted) "✓" else "✕"} [${entry.source}] ${entry.summary}",
                                color = if (entry.accepted) MiuixTheme.colorScheme.onBackground else Color(0xFFE5484D),
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            Text(
                                text = formatter.format(Date(entry.timestampMs)),
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        },
        dismissButton = if (logs.isNotEmpty()) {
            { TextButton(text = "清空记录", onClick = onClear, modifier = Modifier.fillMaxWidth()) }
        } else {
            null
        },
    )
}

@Composable
private fun QrExportDialog(
    show: Boolean,
    config: CustomPushConfig,
    onDismiss: () -> Unit,
    onCopyJson: (String) -> Unit,
) {
    val payload = remember(config, show) { PushConfigTransfer.encodeQrPayload(config) }
    val bitmap = remember(payload, show) { if (show) runCatching { qrBitmap(payload, 520) }.getOrNull() else null }
    AlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        miuixTitle = "导出推送配置",
        miuixSummary = "包含共享密钥与当前 FCM Token，请勿泄露给他人",
        text = {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "推送配置二维码",
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(10.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(text = "复制 JSON", onClick = { onCopyJson(payload); onDismiss() }, modifier = Modifier.fillMaxWidth())
        },
        dismissButton = {
            TextButton(text = "关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        },
    )
}

@Composable
private fun ImportConfigDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onParsed: (ImportedPushConfig) -> Unit,
) {
    var rawText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(show) {
        if (show) {
            rawText = ""
            errorText = null
        }
    }
    AlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        miuixTitle = "导入推送配置 JSON",
        miuixSummary = "粘贴包含 secretKey 或 relayUrl 的配置 JSON，不会覆盖本机 FCM Token",
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = rawText,
                    onValueChange = { rawText = it; errorText = null },
                    label = "{\"secretKey\":\"...\",\"relayUrl\":\"https://...\"}",
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                errorText?.let { err ->
                    Text(err, color = Color(0xFFE5484D), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        },
        confirmButton = {
            TextButton(
                text = "解析导入",
                onClick = {
                    when (val result = PushConfigTransfer.parseImportedPayload(rawText)) {
                        is PushConfigImportResult.Success -> onParsed(result.config)
                        is PushConfigImportResult.Invalid -> errorText = result.reason
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        },
    )
}

@Composable
private fun ApplyImportConfirmDialog(
    pending: ImportedPushConfig?,
    onDismiss: () -> Unit,
    onApply: (ImportedPushConfig) -> Unit,
) {
    val target = pending ?: return
    val summary = buildList {
        if (target.secretKeyBase64 != null) add("共享密钥：${maskShortValue(target.secretKeyBase64)}")
        if (target.fcmRelayUrl != null) add("Relay URL：${target.fcmRelayUrl}")
    }.joinToString("\n")
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = "确认应用导入的配置？",
        miuixSummary = summary,
        confirmButton = {
            TextButton(text = "应用", onClick = { onApply(target) }, modifier = Modifier.fillMaxWidth())
        },
        dismissButton = {
            TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        },
    )
}
