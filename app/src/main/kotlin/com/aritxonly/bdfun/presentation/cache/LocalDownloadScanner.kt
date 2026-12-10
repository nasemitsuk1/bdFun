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
    val rootFolder: String,
    val folderTag: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val isAudio: Boolean,
)

internal enum class LocalSortMode(val label: String) {
    Name("名称"),
    Time("最新"),
}

internal const val LOCAL_ROOT_LABEL = "根目录"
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
    collectMediaFiles(dir = root, rootFolder = LOCAL_ROOT_LABEL, folderTag = "", depth = 0, maxDepth = maxDepth, out = result)
    result
}

private fun collectMediaFiles(
    dir: File,
    rootFolder: String,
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
                val childRoot = if (depth == 0) file.name else rootFolder
                val childTag = if (folderTag.isEmpty()) file.name else "$folderTag/${file.name}"
                collectMediaFiles(file, childRoot, childTag, depth + 1, maxDepth, out)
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
            rootFolder = rootFolder,
            folderTag = folderTag,
            sizeBytes = size,
            lastModified = file.lastModified(),
            isAudio = isAudio,
        )
    }
}

internal fun sortLocalMedia(items: List<LocalMediaFile>, folderFilter: String, mode: LocalSortMode): List<LocalMediaFile> {
    val filtered = if (folderFilter == "全部") items else items.filter { it.rootFolder == folderFilter }
    return when (mode) {
        LocalSortMode.Time -> filtered.sortedByDescending { it.lastModified }
        LocalSortMode.Name -> filtered.sortedWith(::compareGroupedNatural)
    }
}

internal fun compareFolderLabels(a: String, b: String): Int {
    if (a == b) return 0
    if (a == LOCAL_ROOT_LABEL) return -1
    if (b == LOCAL_ROOT_LABEL) return 1
    return compareNaturalStrings(a, b)
}

private fun compareGroupedNatural(a: LocalMediaFile, b: LocalMediaFile): Int {
    val rootCmp = compareFolderLabels(a.rootFolder, b.rootFolder)
    if (rootCmp != 0) return rootCmp
    val subCmp = compareNaturalStrings(a.folderTag, b.folderTag)
    if (subCmp != 0) return subCmp
    return compareNaturalStrings(a.name, b.name)
}

internal fun compareNaturalStrings(a: String, b: String): Int {
    var i = 0
    var j = 0
    while (i < a.length && j < b.length) {
        val ca = a[i]
        val cb = b[j]
        if (ca.isAsciiDigit() && cb.isAsciiDigit()) {
            val na = readDigitsEnd(a, i)
            val nb = readDigitsEnd(b, j)
            val cmp = compareDigitSlices(a, i, na, b, j, nb)
            if (cmp != 0) return cmp
            i = na
            j = nb
        } else {
            val lc = ca.lowercaseChar().compareTo(cb.lowercaseChar())
            if (lc != 0) return lc
            i++
            j++
        }
    }
    return (a.length - i).compareTo(b.length - j)
}

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

private fun readDigitsEnd(s: String, start: Int): Int {
    var idx = start
    while (idx < s.length && s[idx].isAsciiDigit()) idx++
    return idx
}

private fun compareDigitSlices(a: String, sa: Int, ea: Int, b: String, sb: Int, eb: Int): Int {
    var za = sa
    while (za < ea && a[za] == '0') za++
    var zb = sb
    while (zb < eb && b[zb] == '0') zb++
    val lenCmp = (ea - za).compareTo(eb - zb)
    if (lenCmp != 0) return lenCmp
    for (k in 0 until (ea - za)) {
        val c = a[za + k].compareTo(b[zb + k])
        if (c != 0) return c
    }
    return (ea - sa).compareTo(eb - sb)
}

internal fun formatLocalTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(epochMs))
}
