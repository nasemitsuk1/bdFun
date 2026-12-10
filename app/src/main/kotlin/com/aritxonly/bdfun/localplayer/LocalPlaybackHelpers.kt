package com.aritxonly.bdfun.localplayer

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** 进程内本地播放列表轻量传参容器，避免大目录触发 Binder TransactionTooLargeException。 */
internal object LocalPlaybackQueue {
    @Volatile
    private var snapshot: Pair<List<String>, Int> = emptyList<String>() to 0

    fun set(paths: List<String>, index: Int) {
        snapshot = paths.toList() to index
    }

    fun consumeOrPeek(): Pair<List<String>, Int> = snapshot
}

/** 独立本地断点续播存储，不触碰上游 SettingsStore。 */
internal class LocalProgressStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("bdfun_local_progress", Context.MODE_PRIVATE)

    fun read(key: String): Long = prefs.getLong(key, 0L)

    fun save(key: String, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        if (positionMs < 3_000L || positionMs >= (durationMs * 0.95f).toLong()) {
            clear(key)
        } else {
            prefs.edit().putLong(key, positionMs).apply()
        }
    }

    fun clear(key: String) {
        prefs.edit().remove(key).apply()
    }
}

internal fun toggleLocalPlayerPlayback(player: ExoPlayer) {
    if (player.playbackState == Player.STATE_ENDED) {
        player.seekTo(0L)
        player.play()
    } else if (player.isPlaying) {
        player.pause()
    } else {
        player.play()
    }
}

internal fun resolveLocalDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0)
                if (!name.isNullOrBlank()) return name
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "本地媒体" }
}

internal fun buzzLocalLongPress(activity: Activity?) {
    runCatching {
        @Suppress("DEPRECATION")
        activity?.window?.decorView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

internal fun readLocalBrightness(activity: Activity?): Float {
    val window = activity?.window ?: return 0.5f
    val explicit = window.attributes.screenBrightness
    if (explicit >= 0f) return explicit
    val raw = runCatching {
        Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    }.getOrDefault(128)
    return (raw / 255f).coerceIn(0.02f, 1f)
}

internal fun applyLocalBrightness(activity: Activity?, value: Float) {
    val window = activity?.window ?: return
    window.attributes = window.attributes.apply {
        screenBrightness = value.coerceIn(0.02f, 1f)
    }
}

internal fun readLocalVolume(audio: AudioManager?): Float {
    if (audio == null) return 0.5f
    val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    return audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
}

internal fun applyLocalVolume(audio: AudioManager?, ratio: Float) {
    if (audio == null) return
    val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    audio.setStreamVolume(AudioManager.STREAM_MUSIC, (ratio * max).toInt().coerceIn(0, max), 0)
}
