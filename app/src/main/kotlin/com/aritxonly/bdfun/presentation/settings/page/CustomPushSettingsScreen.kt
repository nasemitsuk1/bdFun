package com.aritxonly.bdfun.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aritxonly.bdfun.push.BdFunNotificationDispatcher
import com.aritxonly.bdfun.push.CustomPushConfig
import com.aritxonly.bdfun.push.ImportedPushConfig
import com.aritxonly.bdfun.push.PushChannelMode
import com.aritxonly.bdfun.push.PushConfigStore
import com.aritxonly.bdfun.push.PushIngressRouter
import com.aritxonly.bdfun.push.fcm.FcmAvailability
import com.aritxonly.bdfun.push.fcm.FcmPushController
import com.aritxonly.bdfun.push.fcm.FcmTokenResult
import com.aritxonly.teak.common.settings.TeakSettingsActionRow
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsPage
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import com.aritxonly.teak.common.settings.TeakSettingsValueRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class CustomPushScreenController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val requestPermission: () -> Unit,
) {
    var fcmAvailability by mutableStateOf<FcmAvailability>(FcmAvailability.Ready)
    var statusMessage by mutableStateOf<String?>(null)
    var isFcmFetching by mutableStateOf(false)
    var showRelayDialog by mutableStateOf(false)
    var showRotateKeyConfirm by mutableStateOf(false)
    var showLogsDialog by mutableStateOf(false)
    var showQrExportDialog by mutableStateOf(false)
    var showImportDialog by mutableStateOf(false)
    var pendingImportedConfig by mutableStateOf<ImportedPushConfig?>(null)
    var pendingTestEncrypted by mutableStateOf<Boolean?>(null)

    fun refreshEnvironment() {
        fcmAvailability = FcmPushController.checkAvailability(context)
        BdFunNotificationDispatcher.ensureChannels(context)
    }

    fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "已复制$label", Toast.LENGTH_SHORT).show()
    }

    fun runSelfTest(encrypted: Boolean) {
        scope.launch {
            val outcome = PushIngressRouter.runLocalSelfTest(context, encryptedLoopback = encrypted)
            statusMessage = if (outcome.accepted) "自测成功：${outcome.detail}" else "自测被拦截：${outcome.detail}"
        }
    }

    fun triggerSelfTest(encrypted: Boolean) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            runSelfTest(encrypted)
        } else {
            pendingTestEncrypted = encrypted
            requestPermission()
        }
    }

    fun fetchFcmToken(enableChannelAfterFetch: Boolean) {
        if (isFcmFetching) return
        scope.launch {
            isFcmFetching = true
            when (val result = FcmPushController.fetchAndStoreToken(context)) {
                is FcmTokenResult.Success -> {
                    if (enableChannelAfterFetch) PushConfigStore.setMode(context, PushChannelMode.FCM_RELAY)
                    statusMessage = "已获取 FCM Token（${maskShortValue(result.token)}）"
                }
                is FcmTokenResult.Failure -> statusMessage = result.reason
            }
            isFcmFetching = false
        }
    }

    fun toggleEnabled(config: CustomPushConfig, enabled: Boolean) {
        if (!enabled) {
            PushConfigStore.setMode(context, PushChannelMode.DISABLED)
            FcmPushController.setAutoInitEnabled(context, false)
        } else if (config.fcmToken.isBlank()) {
            fetchFcmToken(enableChannelAfterFetch = true)
        } else {
            PushConfigStore.setMode(context, PushChannelMode.FCM_RELAY)
            FcmPushController.setAutoInitEnabled(context, true)
        }
    }
}

@Composable
internal fun CustomPushSettingsScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val config by remember(context) { PushConfigStore.observeConfig(context) }
        .collectAsState(initial = CustomPushConfig())

    var controllerRef by remember { mutableStateOf<CustomPushScreenController?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val ctrl = controllerRef ?: return@rememberLauncherForActivityResult
        val pendingEncrypted = ctrl.pendingTestEncrypted
        ctrl.pendingTestEncrypted = null
        if (granted && pendingEncrypted != null) ctrl.runSelfTest(pendingEncrypted)
        else if (!granted) ctrl.statusMessage = "未授予通知权限，请先在系统设置中允许发送通知"
    }
    val controller = remember(context, scope) {
        CustomPushScreenController(context, scope) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }.also { controllerRef = it }
    }

    LaunchedEffect(Unit) {
        PushConfigStore.ensureInitialized(context)
        controller.refreshEnvironment()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) controller.refreshEnvironment()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CustomPushSettingsList(context = context, config = config, controller = controller)
    CustomPushDialogsHost(context = context, config = config, controller = controller)
}

@Composable
private fun CustomPushSettingsList(
    context: Context,
    config: CustomPushConfig,
    controller: CustomPushScreenController,
) {
    TeakSettingsPage(title = "FCM 自建推送") {
        controller.statusMessage?.let { msg ->
            item(key = "push-status-banner") { PushStatusBanner(message = msg) }
        }
        item(key = "push-channel-card") {
            PushChannelSection(
                config = config,
                availability = controller.fcmAvailability,
                isFcmFetching = controller.isFcmFetching,
                onToggleEnabled = { controller.toggleEnabled(config, it) },
                onRefreshToken = { controller.fetchFcmToken(enableChannelAfterFetch = false) },
                onCopyToken = {
                    if (config.fcmToken.isBlank()) controller.statusMessage = "尚未获取 FCM Token，请先点击刷新"
                    else controller.copyText("FCM Token", config.fcmToken)
                },
                onEditRelayUrl = { controller.showRelayDialog = true },
            )
        }
        item(key = "push-security-card") {
            PushSecuritySection(
                config = config,
                onCopySecret = {
                    if (config.secretKeyBase64.isNotBlank()) controller.copyText("AES-256 密钥", config.secretKeyBase64)
                },
                onRotateKey = { controller.showRotateKeyConfirm = true },
                onTogglePlaintext = { PushConfigStore.setAllowPlaintext(context, it) },
                onCopyServerJson = { controller.copyText("服务端配置 JSON", PushConfigStore.exportServerConfigJson(config)) },
                onShowQrExport = { controller.showQrExportDialog = true },
                onShowImport = { controller.showImportDialog = true },
            )
        }
        item(key = "push-diagnostics-card") {
            PushDiagnosticsSection(
                logCount = config.deliveryLogs.size,
                onPlainTest = { controller.triggerSelfTest(encrypted = false) },
                onEncryptedTest = { controller.triggerSelfTest(encrypted = true) },
                onOpenSystemChannels = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    runCatching { context.startActivity(intent) }
                },
                onShowLogs = { controller.showLogsDialog = true },
            )
        }
    }
}

@Composable
private fun PushStatusBanner(message: String) {
    val colors = MiuixTheme.colorScheme
    TeakSettingsCard(title = "当前提示") {
        Text(
            text = message,
            color = colors.onBackground,
            fontSize = 13.5.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun PushChannelSection(
    config: CustomPushConfig,
    availability: FcmAvailability,
    isFcmFetching: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onRefreshToken: () -> Unit,
    onCopyToken: () -> Unit,
    onEditRelayUrl: () -> Unit,
) {
    val availabilityText = when (availability) {
        FcmAvailability.Ready -> "GMS 与 Firebase 配置就绪"
        FcmAvailability.MissingPlayServices -> "缺少 Google Play 服务"
        FcmAvailability.MissingFirebaseConfig -> "缺少 google-services.json"
    }
    TeakSettingsCard(title = "FCM 通道与设备凭证") {
        TeakSettingsSwitchRow(
            title = "启用 FCM 自建推送",
            description = "接收端到端加密的 data-only 推送并直达对应页面",
            checked = config.mode == PushChannelMode.FCM_RELAY,
            onCheckedChange = onToggleEnabled,
        )
        TeakSettingsValueRow(title = "环境状态", value = availabilityText)
        TeakSettingsActionRow(
            title = if (isFcmFetching) "正在获取 FCM Token..." else "刷新 FCM Token",
            trailing = if (config.fcmToken.isBlank()) "未获取" else maskShortValue(config.fcmToken),
            onClick = onRefreshToken,
        )
        TeakSettingsActionRow(
            title = "复制 FCM Token",
            trailing = if (config.fcmToken.isBlank()) "暂无" else "复制",
            onClick = onCopyToken,
        )
        TeakSettingsActionRow(
            title = "FCM 中转网关 URL",
            trailing = if (config.fcmRelayUrl.isBlank()) "未设置" else maskShortValue(config.fcmRelayUrl),
            onClick = onEditRelayUrl,
        )
    }
}

@Composable
private fun PushSecuritySection(
    config: CustomPushConfig,
    onCopySecret: () -> Unit,
    onRotateKey: () -> Unit,
    onTogglePlaintext: (Boolean) -> Unit,
    onCopyServerJson: () -> Unit,
    onShowQrExport: () -> Unit,
    onShowImport: () -> Unit,
) {
    TeakSettingsCard(title = "安全密钥与配置同步") {
        TeakSettingsActionRow(
            title = "复制 AES-256 共享密钥",
            trailing = if (config.secretKeyBase64.isBlank()) "未初始化" else maskShortValue(config.secretKeyBase64),
            onClick = onCopySecret,
        )
        TeakSettingsActionRow(
            title = "轮换 AES-256 密钥",
            color = Color(0xFFE5484D),
            onClick = onRotateKey,
        )
        TeakSettingsSwitchRow(
            title = "允许接收明文调试消息",
            description = "仅建议在排查联调时临时开启，平时保持关闭",
            checked = config.allowPlaintext,
            onCheckedChange = onTogglePlaintext,
        )
        TeakSettingsActionRow(title = "复制服务端配置 JSON", trailing = "导出", onClick = onCopyServerJson)
        TeakSettingsActionRow(title = "生成配置二维码", trailing = "扫码同步", onClick = onShowQrExport)
        TeakSettingsActionRow(title = "导入配置 JSON", trailing = "粘贴", onClick = onShowImport)
    }
}

@Composable
private fun PushDiagnosticsSection(
    logCount: Int,
    onPlainTest: () -> Unit,
    onEncryptedTest: () -> Unit,
    onOpenSystemChannels: () -> Unit,
    onShowLogs: () -> Unit,
) {
    TeakSettingsCard(title = "自测与投递诊断") {
        TeakSettingsActionRow(title = "发送本地测试通知", trailing = "明文", onClick = onPlainTest)
        TeakSettingsActionRow(title = "发送加密回环测试", trailing = "AES-GCM", onClick = onEncryptedTest)
        TeakSettingsActionRow(title = "系统通知渠道设置", onClick = onOpenSystemChannels)
        TeakSettingsActionRow(
            title = "最近投递记录",
            trailing = if (logCount == 0) "暂无" else "${logCount} 条",
            onClick = onShowLogs,
        )
    }
}

internal fun maskShortValue(value: String): String {
    if (value.length <= 16) return value
    return "${value.take(8)}…${value.takeLast(6)}"
}
