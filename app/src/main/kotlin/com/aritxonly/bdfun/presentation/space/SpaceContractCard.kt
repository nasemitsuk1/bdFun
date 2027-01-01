package com.aritxonly.bdfun

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teakui.modal.AlertDialog
import com.aritxonly.teakui.modal.TextButton
import com.aritxonly.teakui.teakContainerShape
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 原始粉丝入口卡 + 签订浮层，对齐官方 contract_card / ContractDrawer：
 * 只有主页响应带 contract_resource 时才出现，点击拉 layer_info 后确认签订。
 */
@Composable
internal fun SpaceContractCard(content: SpaceScreenContent, actions: SpaceScreenActions) {
    val resource = content.snapshot.profile.space?.contract ?: return
    if (content.isSelf) return
    val colors = MiuixTheme.colorScheme
    val contract = content.snapshot.contract
    val entryText = when {
        contract.signed && contract.layer == null -> "已签约"
        contract.busy && contract.layer == null -> "加载中…"
        contract.busy -> "处理中…"
        else -> "成为原始粉丝 ›"
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth().clip(teakContainerShape(14.dp))
            .background(colors.surfaceContainer)
            .clickable(enabled = !contract.signed && !contract.busy) { actions.onContract() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(resource.title, color = colors.onBackground, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(resource.subtitle, color = colors.onBackgroundVariant, fontSize = 12.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(entryText,
            color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
    val layer = contract.layer ?: return
    val summary = buildString {
        if (layer.desc.isNotBlank()) append(layer.desc)
        layer.rewards.forEach { reward ->
            append("\n\n").append(reward.title)
            if (reward.desc.isNotBlank()) append("\n").append(reward.desc)
            if (reward.remark.isNotBlank()) append("\n").append(reward.remark)
        }
        if (layer.rules.isNotEmpty()) append("\n\n").append(layer.rules.joinToString("\n"))
    }.trim()
    AlertDialog(
        show = true,
        onDismissRequest = { if (!contract.signing) actions.onContractClose() },
        miuixTitle = layer.title.ifBlank { resource.title },
        miuixSummary = summary.ifBlank { resource.subtitle },
        confirmButton = {
            TextButton(
                enabled = !contract.busy && !contract.signed,
                miuixText = when {
                    contract.busy -> "处理中…"
                    contract.signed -> layer.buttonSucceed
                    else -> layer.buttonDesc
                },
                onClick = { actions.onContractSign() },
            ) {
                Text(when {
                    contract.busy -> "处理中…"
                    contract.signed -> layer.buttonSucceed
                    else -> layer.buttonDesc
                })
            }
        },
        dismissButton = {
            TextButton(enabled = !contract.signing, miuixText = "取消",
                onClick = { actions.onContractClose() }) { MiuixText("取消") }
        },
    )
}
