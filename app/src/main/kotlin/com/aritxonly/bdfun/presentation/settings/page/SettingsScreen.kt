package com.aritxonly.bdfun.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch

@Composable
internal fun SettingsScreen(settings: SettingsBindings, navigation: SettingsNavigation, dependencies: SettingsDependencies, loggedIn: Boolean, indexed: com.aritxonly.bdfun.feature.settings.application.IndexedSettingsStateHolder,
    extensions: Map<String, @Composable (com.aritxonly.bdfun.core.model.settings.Setting) -> Unit> = emptyMap()) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val cdn = remember(dependencies) { dependencies.createCdn() }
    val cdnState by cdn.state.collectAsState()
    androidx.compose.runtime.DisposableEffect(cdn) { onDispose { cdn.close() } }
    LaunchedEffect(cdn) { cdn.load() }
    val context = LocalContext.current
    val pickWallpaper = rememberSettingsWallpaperPicker(settings)
    val pickFont = rememberSettingsFontPicker(settings, scope, navigation.onNotify)
    val clearFont = {
        com.aritxonly.bdfun.clearCustomFontFiles(context)
        settings.customFontPath = ""
        settings.customFontName = ""
        navigation.onNotify("已恢复默认字体")
    }
    val runtime = SettingsPageRuntime(settings, cdn, cdnState, navigation, scope, pickWallpaper, dependencies.mineLayout, pickFont, clearFont, extensions)
    val browser = rememberSettingsBrowser()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val smaller = remember(density) { androidx.compose.ui.unit.Density(density.density, density.fontScale * 15.5f / 16f) }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides smaller) {
        SettingsBrowser(indexed, runtime, loggedIn, browser)
    }
}

@Composable
private fun rememberSettingsWallpaperPicker(settings: SettingsBindings): () -> Unit {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            settings.splashWallpaper = uri.toString()
        }
    }
    return { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

@Composable
private fun rememberSettingsFontPicker(
    settings: SettingsBindings,
    scope: kotlinx.coroutines.CoroutineScope,
    onNotify: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.aritxonly.bdfun.importCustomFont(context, uri)
            }
            result.onSuccess { imported ->
                settings.customFontPath = imported.path
                settings.customFontName = imported.displayName
                onNotify("已应用字体：${imported.displayName}")
            }.onFailure { err ->
                onNotify(err.message ?: "导入字体失败")
            }
        }
    }
    // 部分 ROM 文件管理器对 .ttf/.otf 的 MIME 识别不统一，使用 */* 并在导入后校验扩展名与 Typeface。
    return { picker.launch(arrayOf("*/*")) }
}
