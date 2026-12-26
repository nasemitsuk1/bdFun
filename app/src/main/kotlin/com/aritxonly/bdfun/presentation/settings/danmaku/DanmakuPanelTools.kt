package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.AppAccent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.core.domain.DanmakuRuleKind
import com.aritxonly.bdfun.feature.video.application.DanmakuModerationStateHolder
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.aritxonly.bdfun.AppGraph
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.feature.settings.application.*

@Composable
internal fun DanmakuPanelTools(runtime: DanmakuPanelRuntime) {
    val settings = runtime.settings
    val onInteract = runtime.onInteract
    val danmakuItems = runtime.items
    DmGroup(title = "更多工具") {
        DmSwitchRow(
            title = "弹幕观看屏蔽词",
            description = "仅对我不展示特定弹幕",
            checked = settings.danmakuKeywordFilter,
            onInteract = onInteract,
        ) { settings.danmakuKeywordFilter = it }

        DanmakuKeywordManager(runtime)

        if (!runtime.liveMode) {
            DmActionRow(
                title = "当前弹幕列表",
                trailing = "${danmakuItems.size}",
                onClick = {
                    onInteract()
                    runtime.controller.toggleList()
                },
            )
            if (runtime.ui.showList) DanmakuCurrentList(runtime)
        }
    }
}

private val keywordSync = Mutex()

// 本地集合保留未上传的词。上传确认后由账号规则接管，避免官网删词后又被自动加回。
internal suspend fun syncDanmakuWords(controller: DanmakuModerationStateHolder): Boolean = keywordSync.withLock {
    val identity = AppGraph.session.identity
    val settings = AppGraph.settings
    controller.syncKeywords(settings.danmakuKeywords, { AppGraph.session.identity == identity && AppGraph.api.csrf.isNotBlank() }) { confirmed ->
        if (confirmed.isNotEmpty()) settings.danmakuKeywords = settings.danmakuKeywords - confirmed
    }
}

@Composable
private fun DanmakuKeywordManager(runtime: DanmakuPanelRuntime) {
    val settings = runtime.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = if (runtime.liveMode) {
        remember(AppGraph.session.identity) { AppGraph.liveDanmakuRules() }
    } else LocalVideoPageState.current.danmakuModeration
    val rules = controller?.state?.collectAsState()?.value?.rules.orEmpty()
    val cloud = remember(rules) { rules.filter { it.kind == DanmakuRuleKind.Keyword }.associateBy { it.value } }
    val local = settings.danmakuKeywords
    val words = remember(local, cloud) { (local + cloud.keys).sorted() }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<String?>(null) }
    var additions by remember { mutableStateOf(0) }
    LaunchedEffect(controller, runtime.ui.showKeywords, additions) {
        if (controller != null && runtime.ui.showKeywords && AppGraph.api.csrf.isNotBlank()) {
            busy = true
            try { failed = !syncDanmakuWords(controller) } finally { busy = false }
        }
    }
    DmActionRow(
        title = "屏蔽词管理",
        trailing = if (busy) "同步中…" else "${words.size} 个",
        onClick = { runtime.onInteract(); runtime.controller.toggleKeywords() },
    )
    if (!runtime.ui.showKeywords) return
    DanmakuKeywordEditor(runtime, !busy) { additions++ }
    val hint = when {
        AppGraph.api.csrf.isBlank() -> "未登录，新增词保存在本机"
        failed -> "同步未完成，稍后自动重试"
        else -> "自动同步至 B 站，移除后两端都将生效"
    }
    Text(hint, color = LocalDanmakuPanelPalette.current.muted, fontSize = 11.sp)
    LazyColumn(Modifier.fillMaxWidth().height(minOf(200, words.size * 40).dp)) {
        items(words, key = { it }) { word ->
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(word, color = DmText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
                if (confirming == word) {
                    Text("取消", color = DmText, modifier = Modifier.clickable { confirming = null }.padding(8.dp))
                }
                Text(if (confirming == word) "确认移除" else "移除", color = AppAccent, fontSize = 12.sp,
                    modifier = Modifier.clickable(enabled = !busy) {
                        runtime.onInteract()
                        if (confirming != word) confirming = word else {
                            confirming = null
                            busy = true
                            scope.launch {
                                try {
                                    val rule = cloud[word]
                                    if (rule == null || controller?.deleteRule(rule.id) == true) {
                                        settings.danmakuKeywords = settings.danmakuKeywords - word
                                    } else context.showToast("移除失败，已保留屏蔽词")
                                } finally { busy = false }
                            }
                        }
                    }.padding(8.dp))
            }
        }
    }
}

@Composable
private fun DanmakuKeywordEditor(runtime: DanmakuPanelRuntime, enabled: Boolean, onAdded: () -> Unit) {
    val palette = LocalDanmakuPanelPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = runtime.ui.keyword,
            onValueChange = { runtime.controller.changeKeyword(it) },
            singleLine = true,
            textStyle = TextStyle(color = DmText, fontSize = 12.sp),
            cursorBrush = SolidColor(AppAccent),
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .background(palette.chipActive, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            decorationBox = { inner ->
                Box {
                    if (runtime.ui.keyword.isEmpty()) {
                        Text(
                            "输入要屏蔽的词",
                            color = palette.muted,
                            fontSize = 12.sp,
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "添加",
            color = AppAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
            ) {
                runtime.controller.addKeyword()
                onAdded()
            },
        )
    }

}

@Composable
internal fun DanmakuCurrentList(runtime: DanmakuPanelRuntime) {
    val danmakuItems = runtime.items
    val palette = LocalDanmakuPanelPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        danmakuItems.take(60).forEach { item ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(
                    text = formatPlayTime(item.timeMs),
                    color = palette.muted,
                    fontSize = 10.sp,
                    modifier = Modifier.width(48.dp),
                )
                Text(
                    text = item.text,
                    color = palette.text.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
