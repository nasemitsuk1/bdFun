package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aritxonly.bdfun.core.application.AudioPreviewController
import com.aritxonly.bdfun.core.application.AudioPreviewStatus
import com.aritxonly.bdfun.core.model.video.VideoMusicMv
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.feature.video.application.VideoAudioPreview
import com.aritxonly.teakui.TeakSlider
import kotlinx.coroutines.*

/** 页面持有播放器，列表头只在可见且播放时读取进度。 */
internal class MusicPreview(
    private val scope: CoroutineScope,
    private val resolve: suspend () -> String?,
    private val create: ((AudioPreviewStatus) -> Unit) -> AudioPreviewController,
    private val pauseOthers: () -> Unit,
) {
    var status by mutableStateOf(AudioPreviewStatus.Idle)
        private set
    private var player: AudioPreviewController? = null
    private var request: Job? = null
    val position get() = player?.positionMs ?: 0L
    val duration get() = player?.durationMs ?: 0L
    fun seek(ms: Long) { player?.seekTo(ms) }

    fun toggle() {
        when (status) {
            AudioPreviewStatus.Loading -> release()
            AudioPreviewStatus.Playing -> player?.pause()
            AudioPreviewStatus.Paused -> { pauseOthers(); player?.play() }
            else -> {
                release()
                status = AudioPreviewStatus.Loading
                request = scope.launch {
                    try {
                        val url = resolve()
                        ensureActive()
                        if (url == null) {
                            status = AudioPreviewStatus.Failed
                            return@launch
                        }
                        player = create { status = it }
                        pauseOthers()
                        player?.start(url)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        player?.close()
                        player = null
                        status = AudioPreviewStatus.Failed
                    }
                }
            }
        }
    }

    fun release() {
        request?.cancel()
        request = null
        player?.close()
        player = null
        status = AudioPreviewStatus.Idle
    }
}

@Composable
internal fun rememberMusicPreview(
    mv: VideoMusicMv?, resolver: VideoAudioPreview, settings: SettingsBindings,
    create: (String, (AudioPreviewStatus) -> Unit) -> AudioPreviewController,
    pauseOthers: () -> Unit,
): MusicPreview? {
    if (mv == null || mv.bvid.isBlank()) return null
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = remember(mv, resolver) {
        MusicPreview(scope, { resolver.resolve(mv, settings.codecPreference, settings.cdnService) },
            { listener -> create(mv.bvid, listener) }, pauseOthers)
    }
    DisposableEffect(lifecycle, preview) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) preview.release()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); preview.release() }
    }
    return preview
}

@Composable
internal fun MusicProgress(preview: MusicPreview?) {
    if (preview == null) return
    val status = preview.status
    var position by remember(preview) { mutableLongStateOf(0L) }
    var duration by remember(preview) { mutableLongStateOf(0L) }
    var scrub by remember(preview) { mutableStateOf<Float?>(null) }
    LaunchedEffect(preview, status) {
        do {
            position = preview.position
            duration = preview.duration
            if (status != AudioPreviewStatus.Playing) break
            delay(500)
        } while (isActive)
    }
    LaunchedEffect(scrub) {
        val fraction = scrub ?: return@LaunchedEffect
        delay(120)
        position = (duration * fraction).toLong()
        preview.seek(position)
        scrub = null
    }
    val action = when (status) {
        AudioPreviewStatus.Playing -> "暂停"
        AudioPreviewStatus.Loading -> "取消加载"
        AudioPreviewStatus.Failed -> "音轨不可用，重试"
        AudioPreviewStatus.Paused -> "播放"
        AudioPreviewStatus.Idle -> "播放 MV 音频"
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(action, Modifier.clickable(onClick = preview::toggle).padding(vertical = 12.dp),
            color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackground, fontSize = 13.sp)
        TeakSlider(value = scrub ?: (position.toFloat() / duration.coerceAtLeast(1)).coerceIn(0f, 1f),
            onValueChange = { scrub = it }, enabled = duration > 0, modifier = Modifier.weight(1f))
        if (duration > 0) {
            val current = (scrub?.let { (it * duration).toLong() } ?: position) / 1000
            Text(formatDuration(current.toInt()) + " / " + formatDuration((duration / 1000).toInt()),
                color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackground.copy(alpha = .8f), fontSize = 11.sp)
        }
    }
}
