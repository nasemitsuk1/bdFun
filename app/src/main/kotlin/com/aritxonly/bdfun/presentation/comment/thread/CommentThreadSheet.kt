package com.aritxonly.bdfun.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import com.aritxonly.teakui.chrome.TeakMotion

@Stable
internal class ThreadMotion(visible: Boolean) : State<Float> {
    override var value by mutableFloatStateOf(if (visible) 1f else 0f)
        private set
    var dragging by mutableStateOf(false)
        private set
    var revision by mutableIntStateOf(0)
        private set
    private var origin = 1f

    fun preview(distance: Float) {
        if (!dragging) origin = value
        dragging = true
        value = origin * (1f - distance.coerceIn(0f, 1f))
    }

    fun release() {
        if (dragging) {
            dragging = false
            revision++
        }
    }

    fun reset() {
        dragging = false
        value = 1f
        revision++
    }

    suspend fun settle(visible: Boolean, enabled: Boolean) {
        val end = if (visible) 1f else 0f
        if (!enabled || value == end) {
            value = end
            return
        }
        val duration = ((if (visible) 300 else 240) * kotlin.math.sqrt(kotlin.math.abs(end - value))).toInt()
        val curve = if (visible) CubicBezierEasing(.2f, .72f, .28f, 1f)
            else CubicBezierEasing(.26f, .08f, .3f, 1f)
        animate(value, end, animationSpec = tween(duration.coerceAtLeast(90), easing = curve)) { v, _ ->
            if (!dragging) value = v
        }
    }
}

@Composable
internal fun rememberCommentThreadProgress(visible: Boolean, animationsEnabled: Boolean = TeakMotion.enabled): ThreadMotion {
    val motion = remember { ThreadMotion(visible) }
    LaunchedEffect(visible, animationsEnabled, motion.dragging, motion.revision) {
        if ((!visible || !animationsEnabled) && motion.dragging) {
            motion.release()
            return@LaunchedEffect
        }
        if (!motion.dragging) motion.settle(visible, animationsEnabled)
    }
    return motion
}

/** 展开窗口继续跟随播放器底边。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun CommentThreadSheet(
    input: CommentThreadInput, viewport: CommentThreadViewport, navigation: CommentThreadNavigation,
    runtime: CommentPageRuntime,
    /** 和主评论区同一套左右留白：视频详情是平铺列表（4dp），其它入口 12dp。 */
    flatList: Boolean = false,
    animationsEnabled: Boolean = true,
    fullscreenProgress: ThreadMotion? = null,
) {
    val thread = rememberCommentThreadRuntime(input)
    DisposableEffect(runtime, thread.controller) {
        runtime.threadController = thread.controller
        onDispose { if (runtime.threadController === thread.controller) runtime.threadController = null }
    }
    val state by key(thread.controller) { thread.controller.state.collectAsState() }
    val page = LocalVideoPageState.current
    val navBottom = rememberNavigationBarBottom()
    // 只有输入法真的占了高度才算「键盘弹起」：部分 ROM/模拟器会报 isImeVisible=true 但 inset 为 0，
    // 这时若按键盘态去掉导航栏留白，输入框会压到导航栏底下（楼中楼改成页内覆盖层后尤其明显）。
    val imeVisible = WindowInsets.isImeVisible &&
        WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val overlayHost = LocalCommentThreadOverlayHost.current
    val mount = remember { CommentThreadMountStateHolder() }
    LaunchedEffect(Unit) { mount.mounted = true }
    val motion = fullscreenProgress ?: rememberCommentThreadProgress(input.visible && mount.mounted, animationsEnabled)
    val progress = motion.value
    // 让玻璃采样层保持到楼中楼完全移出可见区域。
    SideEffect {
        page.commentThreadVisible = input.visible || progress > 0.005f
        overlayHost?.backdropProgress = progress
    }
    DisposableEffect(page, overlayHost) {
        onDispose {
            page.commentThreadVisible = false
            overlayHost?.backdropProgress = 0f
        }
    }
    if (!input.visible && progress <= 0.005f) return
    val preview = animationsEnabled && com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings.current.predictiveBackEnabled
    FingerBackHandler(
        enabled = !page.replyEditing && page.replyTarget.name == null,
        onPreview = { if (preview && input.visible) motion.preview(it) },
        onCancel = motion::release,
        onCommit = {
            motion.release()
            if (input.visible) {
                thread.transient.consumedFocusRpid = 0L
                navigation.onDismiss()
            }
        },
    )
    val connection = rememberCommentThreadCollapseConnection(page)
    val allReplies = remember(input.replies, input.sortHot, state.extra, state.deleted) {
        mergeThreadReplies(orderThreadReplies(input.replies, input.sortHot), state.extra, state.deleted)
    }
    CommentThreadEffects(thread, input, viewport, allReplies, state.latestLocalRpid, state.localRevision, navigation)
    // 展开页里的根评论、回复行共用同一个高亮目标；定位失败时也能退化到根评论。
    androidx.compose.runtime.CompositionLocalProvider(
        LocalCommentParticles provides runtime.menu.particle,
        LocalCommentFlashTarget provides CommentFlashTarget(
            thread.transient.flashRpid, thread.transient.flashSeq,
        ),
    ) {
        CommentThreadDialog(
            runtime = runtime,
            content = ThreadSheetContent(input.comment, allReplies, state.extra.size, input.loading, input.end,
                input.sortHot),
            layout = ThreadSheetLayout(progress, viewport.minTopPx, viewport.playerBottomDp, viewport.paneWidth,
                imeVisible, navBottom, flatList, paneEnd = viewport.paneEnd),
            transient = thread.transient, listState = thread.listState, playerCollapseConnection = connection,
            callbacks = ThreadSheetCallbacks({
                thread.transient.consumedFocusRpid = 0L
                navigation.onDismiss()
            }, navigation.onToggleSort, thread::toggleLike),
            animationsEnabled = animationsEnabled,
        )
    }
}
