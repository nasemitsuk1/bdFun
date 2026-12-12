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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.defaultTextStyles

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

@Composable
internal fun ApplyCustomFont(customFontPath: String, content: @Composable () -> Unit) {
    val fontFamily = rememberCustomFontFamily(customFontPath)
    if (fontFamily == null) {
        content()
        return
    }
    val baseMiuixStyles = MiuixTheme.textStyles
    val baseMaterialTypography = MaterialTheme.typography
    val miuixTextStyles = remember(baseMiuixStyles, fontFamily) {
        miuixTextStylesWithFont(baseMiuixStyles, fontFamily)
    }
    val materialTypography = remember(baseMaterialTypography, fontFamily) {
        materialTypographyWithFont(baseMaterialTypography, fontFamily)
    }
    MiuixTheme(colors = MiuixTheme.colorScheme, textStyles = miuixTextStyles) {
        MaterialTheme(colorScheme = MaterialTheme.colorScheme, typography = materialTypography) {
            val baseTextStyle = LocalTextStyle.current
            val resolvedTextStyle = remember(baseTextStyle, fontFamily) {
                baseTextStyle.copy(fontFamily = fontFamily)
            }
            CompositionLocalProvider(LocalTextStyle provides resolvedTextStyle, content = content)
        }
    }
}

private fun miuixTextStylesWithFont(base: TextStyles, fontFamily: FontFamily): TextStyles =
    defaultTextStyles(
        main = base.main.copy(fontFamily = fontFamily),
        paragraph = base.paragraph.copy(fontFamily = fontFamily),
        body1 = base.body1.copy(fontFamily = fontFamily),
        body2 = base.body2.copy(fontFamily = fontFamily),
        button = base.button.copy(fontFamily = fontFamily),
        footnote1 = base.footnote1.copy(fontFamily = fontFamily),
        footnote2 = base.footnote2.copy(fontFamily = fontFamily),
        headline1 = base.headline1.copy(fontFamily = fontFamily),
        headline2 = base.headline2.copy(fontFamily = fontFamily),
        subtitle = base.subtitle.copy(fontFamily = fontFamily),
        title1 = base.title1.copy(fontFamily = fontFamily),
        title2 = base.title2.copy(fontFamily = fontFamily),
        title3 = base.title3.copy(fontFamily = fontFamily),
        title4 = base.title4.copy(fontFamily = fontFamily),
    )

private fun materialTypographyWithFont(base: Typography, fontFamily: FontFamily): Typography =
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily),
    )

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
