package com.aritxonly.bdfun.ui

import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.aritxonly.bdfun.deviceCornerRadius
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.CompositingStrategy
import com.aritxonly.teakui.material.LocalTeakBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

internal val LocalPhotoCovered = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.State<Boolean>?> { null }

/** 在原窗口中直接变换图片，高清图和预览共用一个坐标系。 */
@Composable
internal fun PhotoViewerRoot(
    animationsEnabled: Boolean,
    state: PhotoViewerStateHolder = remember { PhotoViewerStateHolder() },
    content: @Composable () -> Unit,
) {
    val view = remember { PhotoViewerTransitionState() }
    val cornerRadius = deviceCornerRadius()
    view.animationsEnabled = animationsEnabled
    val covered = remember(view) { androidx.compose.runtime.derivedStateOf { view.displayed != null } }
    Box(Modifier.fillMaxSize().onSizeChanged { view.size = it }) {
        Box(Modifier.fillMaxSize().photoBackdrop(view, cornerRadius)) {
            CompositionLocalProvider(LocalPhotoViewer provides state, LocalPhotoCovered provides covered) { content() }
        }
        PhotoViewerHost(state, view)
    }
}

@Composable
private fun PhotoViewerHost(state: PhotoViewerStateHolder, view: PhotoViewerTransitionState) {
    val incoming = state.request
    LaunchedEffect(incoming, view.animationsEnabled) {
        if (incoming != null && incoming !== view.displayed) {
            view.footerExpandedOnOpen = incoming.footerExpandedOnOpen
            view.resetTransient()
            view.pageIndex = incoming.index
            view.progress.floatValue = 0f
            view.displayed = incoming
        }
        if (view.displayed == null) return@LaunchedEffect
        view.closing = incoming == null
        if (view.closing) view.menuVisible = false
        view.animatePhoto(open = incoming != null)
        if (incoming == null && state.request == null) {
            view.displayed = null
            view.resetTransient()
        }
    }
    val request = view.displayed ?: return
    val source = request.source
    val locals = if (source.owner === LocalView.current) source.locals else currentCompositionLocalContext
    CompositionLocalProvider(locals) {
        key(request) {
            PhotoBack(view, state)
            BindPhotoRotation(view)
            val primary = rememberOpeningPhoto(request, view.size)
            val backdrop = rememberLayerBackdrop {
                drawRect(androidx.compose.ui.graphics.Color.Black)
                drawContent()
            }
            PhotoViewerLayer(request, view, state, backdrop, primary)
            Box(Modifier.fillMaxSize().graphicsLayer {
                compositingStrategy = CompositingStrategy.ModulateAlpha
                alpha = view.controlsAlpha.floatValue
            }) {
                PhotoViewerChrome(request, view, state::close)
            }
        }
    }
}

@Composable
private fun PhotoBack(view: PhotoViewerTransitionState, state: PhotoViewerStateHolder) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val preview = view.animationsEnabled && com.aritxonly.bdfun.AppGraph.settings.predictiveBackEnabled
    var restore by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    androidx.activity.compose.PredictiveBackHandler(enabled = !view.menuVisible) { events ->
        val follow = preview && !view.closing && (view.progress.floatValue == 1f || restore?.isActive == true)
        restore?.cancel()
        val start = view.progress.floatValue
        try {
            events.collect {
                if (follow) {
                    view.progress.floatValue = start * (1f - .8f * it.progress.coerceIn(0f, 1f))
                    view.controlsAlpha.floatValue = (1f - it.progress * 4f).coerceIn(0f, 1f)
                }
            }
            state.close()
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            if (follow && state.request != null) restore = scope.launch { view.animatePhoto(true) }
            throw cancel
        }
    }
}

private suspend fun PhotoViewerTransitionState.animatePhoto(open: Boolean) {
    val start = progress.floatValue
    val target = if (open) 1f else 0f
    val initialAlpha = controlsAlpha.floatValue
    val duration = if (open) PhotoViewerMotion.OpenDurationMs else PhotoViewerMotion.CloseDurationMs
    if (animationsEnabled && start != target) {
        androidx.compose.animation.core.animate(0f, 1f, animationSpec = tween(
            durationMillis = (duration * kotlin.math.sqrt(kotlin.math.abs(target - start))).toInt().coerceAtLeast(1),
            easing = androidx.compose.animation.core.LinearEasing,
        )) { fraction, _ ->
            val time = duration * fraction
            progress.floatValue = start + (target - start) * PhotoViewerMotion.progressAt(time, duration)
            val fade = com.aritxonly.bdfun.Scale203.fade(time / 1000f - if (open) .1f else 0f)
            controlsAlpha.floatValue = if (fade >= .999f) target else initialAlpha + (target - initialAlpha) * fade
        }
    }
    progress.floatValue = target
    controlsAlpha.floatValue = target
}

@Composable
private fun BindPhotoRotation(view: PhotoViewerTransitionState) {
    val rotation = remember(view.pageIndex) { Animatable(0f) }
    val quarter = view.rotationQuarter
    LaunchedEffect(rotation, quarter, view.animationsEnabled) {
        val target = quarter * 90f
        if (rotation.value == target) return@LaunchedEffect
        if (view.animationsEnabled) rotation.animateTo(target, tween(220))
        else rotation.snapTo(target)
    }
    val rotationState = remember(rotation) { rotation.asState() }
    androidx.compose.runtime.SideEffect { view.rotation = rotationState }
}

@Composable
private fun PhotoViewerLayer(
    request: PhotoViewerRequest,
    view: PhotoViewerTransitionState,
    state: PhotoViewerStateHolder,
    viewerBackdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop,
    primary: coil.compose.AsyncImagePainter?,
) {
    // 和 Telegram 一样画在同一个窗口里；楼中楼有自己的宿主层。
    CompositionLocalProvider(LocalTeakBackdrop provides viewerBackdrop) {
        Box(
            Modifier.fillMaxSize().then(
                if (view.menuVisible) Modifier.layerBackdrop(viewerBackdrop) else Modifier,
            ),
        ) {
            PhotoViewerOverlay(
                request = request,
                view = view,
                onDismiss = state::close,
                primary = primary,
                onPageChanged = {
                    if (view.pageIndex != it) {
                        view.pageIndex = it
                        view.rotationQuarter = 0
                    }
                },
            )
        }
    }
}

internal class PhotoViewerTransitionState {
    var animationsEnabled by mutableStateOf(true)
    var displayed by mutableStateOf<PhotoViewerRequest?>(null)
    var closing by mutableStateOf(false)
    val controlsAlpha = mutableFloatStateOf(0f)
    var pageIndex by mutableIntStateOf(0)
    val progress = mutableFloatStateOf(0f)
    var dragY by mutableFloatStateOf(0f)
    var zoom by mutableFloatStateOf(1f)
    var informationVisible by mutableStateOf(true)
    var footerExpandedOnOpen by mutableStateOf(true)
    var size by mutableStateOf(IntSize.Zero)
    var menuVisible by mutableStateOf(false)
    /** 用户手动旋转的第几个 90°：图片查看器不再跟随传感器转向，只认这个值。 */
    var rotationQuarter by mutableIntStateOf(0)
    var rotation: androidx.compose.runtime.State<Float> by mutableStateOf(mutableFloatStateOf(0f))
    val backdropProgress: Float
        get() = PhotoViewerMotion.backdrop(progress.floatValue, dismissProgress)

    val dismissProgress: Float
        get() = photoDismissProgress(dragY, size.height.toFloat())

    /** 打开/关闭一次结束后复位手势态，避免下一次打开沿用上次的位移和缩放。 */
    fun resetTransient() {
        dragY = 0f
        zoom = 1f
        informationVisible = footerExpandedOnOpen
        menuVisible = false
        rotationQuarter = 0
        closing = false
        controlsAlpha.floatValue = 0f
    }
}
