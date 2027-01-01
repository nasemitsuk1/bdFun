@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.aritxonly.bdfun

import android.app.Instrumentation
import kotlinx.coroutines.cancel
import android.os.SystemClock
import android.view.SurfaceView
import android.view.TextureView
import androidx.media3.ui.PlayerView

internal fun Instrumentation.verifyMirrorOutput() {
    val result = runCatching {
        val video = startActivitySync(android.content.Intent(targetContext, SettingsActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) as SettingsActivity
        try { verifyMirrorFrames(video) } finally { runOnMainSync { video.finish() } }
    }
    finish(if (result.isSuccess) -1 else 0, android.os.Bundle().apply {
        putString("stream", result.exceptionOrNull()?.stackTraceToString() ?: "OK mirror")
    })
}

private fun Instrumentation.verifyMirrorFrames(video: SettingsActivity) {
    fun <T> main(block: () -> T): T {
        var result: Result<T>? = null
        runOnMainSync { result = runCatching(block) }
        return checkNotNull(result).getOrThrow()
    }
    val scope = kotlinx.coroutines.MainScope()
    val page = main { AppGraph.videoPageState(scope) }
    val platform = main { page.dependencies.createPlayback(video, 0) }
    val output = main { platform.createOutput(video).also { video.setContentView(it.view) } }
    fun current() = (output.view as android.view.ViewGroup).getChildAt(0) as PlayerView
    // 用本地左白右黑视频排除网络、片头黑场及弹幕对称导致的误判。
    val clip = java.io.File.createTempFile("mirror", ".mp4", targetContext.cacheDir)
    context.assets.open("mirror-halves.mp4").use { input -> clip.outputStream().use { input.copyTo(it) } }
    val player = main {
        checkNotNull(current().player).apply {
            setMediaItem(androidx.media3.common.MediaItem.fromUri(android.net.Uri.fromFile(clip)))
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            prepare()
            play()
        }
    }
    fun verify(mirror: Boolean) {
        main { output.mirrored = mirror }
        SystemClock.sleep(1100)
        val rect = main {
            val surface = checkNotNull(current().videoSurfaceView)
            check(current().player === player)
            check(if (mirror) surface is TextureView && surface.scaleX == -1f else surface is SurfaceView)
            android.graphics.Rect().also { check(surface.getGlobalVisibleRect(it)) }
        }
        val screen = checkNotNull(uiAutomation.takeScreenshot())
        try {
            fun sample(x: Int) = (3..7).map { n ->
                android.graphics.Color.green(screen.getPixel(x, rect.top + n * rect.height() / 10))
            }.sorted()[2]
            val left = sample(rect.left + rect.width() / 4)
            val right = sample(rect.right - rect.width() / 4)
            val report = "mirror=$mirror left=$left right=$right"
            android.util.Log.i("MirrorTest", report)
            check(if (mirror) right - left > 100 else left - right > 100) { report }
        } finally { screen.recycle() }
    }
    try {
        verify(false)
        verify(true)
        verify(false)
    } finally {
        main {
            output.mirrored = false
            output.release()
            platform.release()
            page.readCache.close(null)
            scope.cancel()
        }
        clip.delete()
    }
}
