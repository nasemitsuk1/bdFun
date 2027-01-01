package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.design.AdaptiveCardShape
import com.aritxonly.bdfun.design.CardBoundary
import com.aritxonly.bdfun.design.rememberCardShape
import com.aritxonly.bdfun.design.rememberMediaCardShape
import com.aritxonly.bdfun.feature.home.presentation.HomeCardLayout
import com.aritxonly.bdfun.ui.FeedCardShape
import com.aritxonly.bdfun.ui.homeFeedCardShape
import com.aritxonly.teakui.LocalTeakCornerRadius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.math.abs

/** 所有结果在主线程读取，避免把坐标变化转成 Compose 状态。 */
private class RadiusSample {
    var shape: AdaptiveCardShape? = null
    var coordinates: LayoutCoordinates? = null
    var density: Density? = null

    fun radiusDp(): Float {
        val density = checkNotNull(density)
        val coordinates = checkNotNull(coordinates)
        check(coordinates.isAttached) { "sample was detached" }
        return checkNotNull(shape).radiusPx(coordinates, density) / density.density
    }
}

private class RadiusSamples {
    val values = mutableMapOf<String, RadiusSample>()
    fun get(name: String) = values.getOrPut(name) { RadiusSample() }
}

private class RadiusFixture {
    var parentEnabled by mutableStateOf(true)
    var flat by mutableStateOf(false)
    var parentHeight by mutableStateOf(150.dp)
    var globalRadius by mutableStateOf(22.dp)
    var items by mutableStateOf((0 until 50).toList())
    var childState: Any? = null
    val list = LazyListState()
    val samples = RadiusSamples()
}

@Composable
private fun RadiusProbe(
    name: String,
    shape: AdaptiveCardShape,
    samples: RadiusSamples,
    width: Dp = 84.dp,
    height: Dp = 56.dp,
) {
    val sample = samples.get(name)
    val density = LocalDensity.current
    SideEffect { sample.shape = shape; sample.density = density }
    DisposableEffect(sample) {
        onDispose { sample.coordinates = null }
    }
    Box(Modifier.size(width, height).onPlaced { sample.coordinates = it })
}

@Composable
private fun RadiusFixtureContent(fixture: RadiusFixture) {
    val samples = fixture.samples
    CompositionLocalProvider(LocalTeakCornerRadius provides fixture.globalRadius) {
        Column {
            val root = rememberCardShape()
            Row {
                RadiusProbe("root", root, samples)
                HomeCardLayout.entries.forEach { RadiusProbe(it.name, homeFeedCardShape(it), samples, width = 68.dp) }
            }
            CardBoundary(root, enabled = fixture.parentEnabled) {
                // 无关包装必须保持子级圆角，根节点高度变化不得影响它。
                Box(Modifier.height(fixture.parentHeight).padding(2.dp)) {
                    Column {
                        val child = rememberCardShape()
                        val state = remember { Any() }
                        SideEffect { fixture.childState = state }
                        Row {
                            RadiusProbe("child", child, samples)
                            // 层级来自外部边界，但局部主题必须优先于默认形状缓存。
                            CompositionLocalProvider(LocalTeakCornerRadius provides 20.dp) {
                                RadiusProbe("override", rememberCardShape(), samples)
                            }
                        }
                        CardBoundary(child, enabled = !fixture.flat) {
                            Row {
                                RadiusProbe("nested", rememberCardShape(), samples)
                                RadiusProbe("grid", FeedCardShape, samples)
                                RadiusProbe("media", rememberMediaCardShape(), samples)
                            }
                        }
                    }
                }
            }
            // 无父容器时，独立媒体继续使用 Inner。
            RadiusProbe("independent-media", rememberMediaCardShape(), samples)
            LazyColumn(Modifier.height(190.dp), state = fixture.list) {
                items(fixture.items, key = { it }, contentType = { "card" }) { id ->
                    val parent = rememberCardShape()
                    CardBoundary(parent, enabled = id % 2 == 0) {
                        RadiusProbe("lazy-$id", rememberCardShape(), samples)
                    }
                }
            }
        }
    }
}

private fun checkDefaultRadii(expect: (String, Float) -> Unit) {
    expect("root", 22f)
    expect("TwoColumn", 18f)
    expect("Large", 22f)
    expect("Adaptive", 18f)
    expect("child", 17.5f)
    expect("nested", 14f)
    expect("media", 14f)
    expect("grid", 22f)
    expect("independent-media", 17.5f)
    expect("lazy-0", 17.5f)
    expect("lazy-1", 22f)
    expect("override", 16f)
}

/** suite=auto-card-radius，在独立游客测试包执行。 */
internal fun Instrumentation.verifyAutoCardRadius() {
    var activity: SettingsActivity? = null
    val result = runCatching {
        val target = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        activity = target
        val fixture = RadiusFixture()
        runOnMainSync { target.setContent { RadiusFixtureContent(fixture) } }
        fun settle() { waitForIdleSync(); SystemClock.sleep(300); waitForIdleSync() }
        fun expect(name: String, expected: Float) {
            var actual = Float.NaN
            runOnMainSync {
                val sample = fixture.samples.values[name]
                if (sample?.coordinates?.isAttached == true) actual = sample.radiusDp()
            }
            check(abs(actual - expected) < 0.01f) { "$name expected $expected dp, actual $actual dp" }
        }
        settle()
        checkDefaultRadii(::expect)
        lateinit var childState: Any
        runOnMainSync {
            childState = checkNotNull(fixture.childState)
            val shapes = fixture.samples.values
            check(shapes.getValue("TwoColumn").shape === shapes.getValue("Adaptive").shape)
            check(shapes.getValue("Large").shape === shapes.getValue("grid").shape)
            check(shapes.getValue("child").shape === shapes.getValue("independent-media").shape)
            check(shapes.getValue("nested").shape === shapes.getValue("media").shape)
        }

        runOnMainSync { fixture.parentHeight = 180.dp }
        settle()
        expect("child", 17.5f)
        expect("nested", 14f)
        runOnMainSync { fixture.parentEnabled = false }
        settle()
        expect("child", 22f)
        expect("override", 20f)
        runOnMainSync { check(fixture.childState === childState) }
        expect("nested", 17.5f)
        expect("media", 17.5f)
        runOnMainSync { fixture.parentEnabled = true; fixture.flat = true }
        settle()
        expect("child", 17.5f)
        expect("nested", 22f)
        expect("media", 17.5f)
        runOnMainSync { fixture.flat = false; fixture.globalRadius = 16.dp }
        settle()
        expect("root", 16f)
        expect("TwoColumn", 16f)
        expect("Adaptive", 16f)
        expect("Large", 16f)
        expect("child", 13f)
        expect("override", 16f)
        runOnMainSync { check(fixture.childState === childState) }
        expect("nested", 10f)
        expect("grid", 16f)
        expect("independent-media", 13f)

        runBlocking(Dispatchers.Main) { fixture.list.scrollToItem(40) }
        settle()
        expect("lazy-40", 13f)
        expect("lazy-41", 16f)
        runOnMainSync { fixture.items = fixture.items.reversed() }
        settle()
        runBlocking(Dispatchers.Main) { fixture.list.scrollToItem(0) }
        settle()
        expect("lazy-49", 16f)
        expect("lazy-48", 13f)
        "home two-column and adaptive 18, large 22, automatic levels, flat, parent resizing, theme and lazy reuse OK"
    }
    activity?.let { target -> runOnMainSync { target.finish() } }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}
