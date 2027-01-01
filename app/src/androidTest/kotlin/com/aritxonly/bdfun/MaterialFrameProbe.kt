package com.aritxonly.bdfun

import com.aritxonly.bdfun.data.SettingsStore
import com.aritxonly.bdfun.core.domain.rollout.SettingExposure
import com.aritxonly.bdfun.core.domain.rollout.SettingsExposure
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.LocalTeakThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.AdaptiveDock
import com.aritxonly.teakui.AdaptiveDockItem
import com.aritxonly.teakui.chrome.*
import com.aritxonly.teakui.icons.TeakIcons
import com.aritxonly.teakui.material.LocalTeakBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

/** 仅用于独立实验包。固定背景与运动速度，避免网络、解码和手指速度干扰。 */
internal class MaterialFrameProbe(private val test: Instrumentation) {
    fun run(spec: String) {
        val result = runCatching {
            check(test.targetContext.packageName == "com.aritxonly.materialbench")
            test.runOnMainSync { AppGraph.ensure(test.targetContext.applicationContext) }
            val settings = test.probeSettings()
            val params = spec.split("-").map(String::toInt)
            val (theme, quality) = params
            val rounds = params.getOrElse(2) { 1 }
            require(theme in 1..3 && quality in 0..2 && rounds in 1..10)
            val still = params.getOrNull(3) == 1
            val intent = Intent(test.targetContext, SettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val activity = test.startActivitySync(intent) as SettingsActivity
            try {
                test.runOnMainSync {
                    settings.designStyle = theme
                    settings.materialQuality = quality
                    activity.setContent {
                        BdFunTheme(settings, false) {
                            val expected = listOf(ThemeMode.Hyper, ThemeMode.Color, ThemeMode.Origin)[theme - 1]
                            check(LocalTeakThemeMode.current == expected)
                            ProbeScene(still)
                        }
                    }
                }
                SystemClock.sleep(1800)
                if (still) captureDock(theme, quality)
                else (1..rounds).joinToString("\n") { sample(activity.window) }
            } finally {
                test.runOnMainSync { activity.finish(); settings.close() }
            }
        }
        test.finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
            Bundle().apply { putString("stream", result.getOrElse { it.stackTraceToString() }) })
    }

    private fun captureDock(theme: Int, quality: Int): String {
        val bitmap = checkNotNull(test.uiAutomation.takeScreenshot())
        val name = "adaptive-device-dock-$theme-$quality.png"
        try {
            java.io.File(test.targetContext.cacheDir, name).outputStream().use {
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
        return name
    }

    private fun sample(window: Window): String {
        val frames = ArrayList<String>(600)
        var dropped = 0
        val listener = Window.OnFrameMetricsAvailableListener { _, frame, skipped ->
            dropped += skipped
            val total = frame.getMetric(FrameMetrics.TOTAL_DURATION)
            val deadline = frame.getMetric(FrameMetrics.DEADLINE)
            val draw = frame.getMetric(FrameMetrics.DRAW_DURATION)
            val gpu = frame.getMetric(FrameMetrics.GPU_DURATION)
            frames.add("$total,$deadline,$draw,$gpu")
        }
        test.runOnMainSync { window.addOnFrameMetricsAvailableListener(listener, Handler(Looper.getMainLooper())) }
        SystemClock.sleep(4000)
        lateinit var snapshot: List<String>
        var missing = 0
        test.runOnMainSync {
            window.removeOnFrameMetricsAvailableListener(listener)
            snapshot = frames.toList()
            missing = dropped
        }
        check(snapshot.size >= 10) { "样本不足" }
        return "frames_ns total,deadline,draw,gpu dropped=$missing\n" + snapshot.joinToString("\n")
    }
}

@Composable
private fun ProbeScene(still: Boolean) {
    val backdrop = rememberLayerBackdrop { drawContent() }
    val phase = remember { mutableFloatStateOf(if (still) .46f else 0f) }
    if (!still) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { phase.floatValue = (it - start) % 2_000_000_000L / 2_000_000_000f }
    }
    CompositionLocalProvider(LocalTeakBackdrop provides backdrop) {
        TeakRootLayerPage(Modifier.fillMaxSize(), backdrop) {
            TeakPageSourceBox(Modifier.fillMaxSize().teakPageCapture().layerBackdrop(backdrop)) {
                Canvas(Modifier.fillMaxSize()) {
                    val h = size.height / 10f
                    for (i in 0..12) {
                        val color = if (i % 2 == 0) Color(0xffb8e0fe) else Color(0xffffc3aa)
                        drawRect(color, Offset(0f, (i - phase.floatValue * 2f) * h), Size(size.width, h + 1f))
                    }
                }
            }
            val tabs = listOf(AdaptiveDockItem("a", "首页", TeakIcons.Home),
                AdaptiveDockItem("b", "消息", TeakIcons.Messages), AdaptiveDockItem("c", "设置", TeakIcons.Settings))
            AdaptiveDock(tabs, "a", {}, Modifier.align(Alignment.BottomCenter).padding(24.dp).fillMaxWidth())
        }
    }
}

// 在测试包内显式开放设计风格，防止线上灰度把三个测试用例都回退到 Hyper。
internal fun Instrumentation.probeSettings(): SettingsStore {
    check(targetContext.packageName == "com.aritxonly.materialbench")
    val exposure = SettingsExposure(mapOf("design_style" to SettingExposure(visible = true)))
    lateinit var store: SettingsStore
    runOnMainSync { store = SettingsStore(targetContext.applicationContext, MutableStateFlow(exposure)) }
    return store
}

// 只挂载引导的基础设置步骤，测试不会确认用户协议或改写引导完成状态。
internal fun SettingsActivity.showBasicMaterialProbe(settings: SettingsStore) {
    setContent {
        BdFunTheme(settings, false) {
            val scope = rememberCoroutineScope()
            val controller = remember(settings) {
                com.aritxonly.bdfun.feature.onboarding.application.OnboardingStateHolder(
                    settings.appearance, settings.general, kotlinx.coroutines.flow.emptyFlow(), scope,
                )
            }
            DisposableEffect(controller) { onDispose { controller.close() } }
            val uiState by controller.state.collectAsState()
            com.aritxonly.bdfun.ui.BasicPage(uiState.settings,
                com.aritxonly.bdfun.ui.OnboardingActions(controller, {}, settings.indexed), {}, {})
        }
    }
}
