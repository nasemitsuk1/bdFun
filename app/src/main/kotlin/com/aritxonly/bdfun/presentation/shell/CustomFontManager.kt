package com.aritxonly.bdfun

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import java.io.File

private const val CUSTOM_FONT_DIR = "custom_fonts"
private const val MAX_FONT_BYTES = 64L * 1024L * 1024L

internal data class ImportedCustomFont(
    val path: String,
    val displayName: String,
)

/**
 * 将用户通过 OpenDocument 选中的 .ttf / .otf 字体拷贝到应用私有目录并校验可用性。
 *
 * 每次导入写入带时间戳的新文件名，既能触发 Compose 按路径立即重组生效（免重启），
 * 又能确保写入失败时不会覆盖当前正常使用的字体文件。
 */
internal fun importCustomFont(context: Context, uri: Uri): Result<ImportedCustomFont> {
    val rawName = resolveDocumentName(context, uri)
    val ext = rawName.substringAfterLast('.', "").lowercase()
    if (ext != "ttf" && ext != "otf") {
        return Result.failure(IllegalArgumentException("仅支持 .ttf 或 .otf 格式的字体文件"))
    }
    val dir = File(context.filesDir, CUSTOM_FONT_DIR).apply { mkdirs() }
    val target = File(dir, "font_${System.currentTimeMillis()}.$ext")
    return runCatching {
        copyWithLimit(context, uri, target)
        // 预先通过系统 Typeface 校验，防止损坏或伪装后缀的文件在排版阶段崩溃。
        if (Typeface.Builder(target).build() == null) {
            error("字体文件无效或已损坏")
        }
        dir.listFiles()?.forEach { old -> if (old != target) old.delete() }
        val displayName = rawName.substringBeforeLast('.').ifBlank { "自定义字体" }
        ImportedCustomFont(path = target.absolutePath, displayName = displayName)
    }.onFailure {
        target.delete()
    }
}

internal fun clearCustomFontFiles(context: Context) {
    val dir = File(context.filesDir, CUSTOM_FONT_DIR)
    dir.listFiles()?.forEach { it.delete() }
}

/**
 * 加载私有目录中的自定义字体；文件缺失或损坏时返回 null 自动回退系统默认字体。
 *
 * 显式声明常用字重并写入 wght 变体轴：可变字体（VF）会按真实字重渲染，
 * 静态单字重字体会被系统忽略不支持的轴而不报错。
 */
internal fun loadCustomFontFamily(path: String): FontFamily? {
    if (path.isBlank()) return null
    val file = File(path).takeIf { it.isFile && it.length() > 0L } ?: return null
    return runCatching {
        if (Typeface.Builder(file).build() == null) return null
        val weights = listOf(
            FontWeight.Light,
            FontWeight.Normal,
            FontWeight.Medium,
            FontWeight.SemiBold,
            FontWeight.Bold,
            FontWeight.ExtraBold,
        )
        FontFamily(
            weights.map { weight ->
                Font(
                    file = file,
                    weight = weight,
                    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
                )
            },
        )
    }.getOrNull()
}

@Composable
internal fun rememberCustomFontFamily(path: String): FontFamily? =
    remember(path) { loadCustomFontFamily(path) }

private fun resolveDocumentName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() }?.let { return it }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':').orEmpty()
}

private fun copyWithLimit(context: Context, uri: Uri, target: File) {
    val input = context.contentResolver.openInputStream(uri)
        ?: error("无法读取所选字体文件")
    input.use { src ->
        target.outputStream().use { dst ->
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = src.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_FONT_BYTES) error("字体文件过大（上限 64MB）")
                dst.write(buffer, 0, read)
            }
            if (total == 0L) error("字体文件为空")
        }
    }
}
