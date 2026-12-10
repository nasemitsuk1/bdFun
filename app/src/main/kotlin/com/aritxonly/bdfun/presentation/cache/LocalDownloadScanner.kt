package com.aritxonly.bdfun.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class LocalMediaFile(
    val path: String,
    val name: String,
    val folderTag: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val isAudio: Boolean,
)

private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "mov", "m4v", "avi", "ts", "flv", "3gp", "mpeg", "mpg", "wmv")
private val AUDIO_EXTS = setOf("mp3", "m4a", "flac", "aac", "ogg", "wav", "opus")

internal fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

internal fun openAllFilesAccessSettings(context: Context) {
    val specific = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(specific) }.onFailure {
        val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

@Suppress("DEPRECATION")
internal suspend fun scanDownloadMedia(maxDepth: Int = 3): List<LocalMediaFile> = withContext(Dispatchers.IO) {
    val root = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    if (!root.exists() || !root.isDirectory) return@withContext emptyList()
    val result = ArrayList<LocalMediaFile>()
    collectMediaFiles(dir = root, folderTag = "", depth = 0, maxDepth = maxDepth, out = result)
    result.sortByDescending { it.lastModified }
    result
}

private fun collectMediaFiles(
    dir: File,
    folderTag: String,
    depth: Int,
    maxDepth: Int,
    out: MutableList<LocalMediaFile>,
) {
    val children = dir.listFiles() ?: return
    for (file in children) {
        if (file.name.startsWith(".")) continue
        if (file.isDirectory) {
            if (depth < maxDepth) {
                val childTag = if (folderTag.isEmpty()) file.name else "$folderTag/${file.name}"
                collectMediaFiles(file, childTag, depth + 1, maxDepth, out)
            }
            continue
        }
        val size = file.length()
        if (size <= 0L) continue
        val ext = file.extension.lowercase(Locale.ROOT)
        val isVideo = ext in VIDEO_EXTS
        val isAudio = ext in AUDIO_EXTS
        if (!isVideo && !isAudio) continue
        out += LocalMediaFile(
            path = file.absolutePath,
            name = file.name,
            folderTag = folderTag,
            sizeBytes = size,
            lastModified = file.lastModified(),
            isAudio = isAudio,
        )
    }
}

internal fun formatLocalTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(epochMs))
}
