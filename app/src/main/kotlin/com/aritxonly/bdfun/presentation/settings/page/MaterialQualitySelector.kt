package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.R
import com.aritxonly.bdfun.core.model.settings.Setting
import com.aritxonly.bdfun.core.model.settings.SettingValue
import com.aritxonly.bdfun.feature.settings.application.IndexedSettingsStateHolder
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.chrome.TeakLargeTitle
import com.aritxonly.teakui.chrome.TrackTeakPageScroll
import com.aritxonly.teakui.settings.TeakSettingsActionRow
import com.aritxonly.teakui.settings.TeakSettingsCard
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal const val MaterialQualityKey = "material_quality"

@Composable
internal fun MaterialQualityEntry(original: Setting, value: SettingValue, open: () -> Unit) {
    val current = original.options.firstOrNull { it.value == value }
    TeakSettingsActionRow(original.title, trailing = current?.title.orEmpty(), onClick = open)
}

@Composable
internal fun MaterialQualityPage(controller: IndexedSettingsStateHolder, runtime: SettingsPageRuntime) {
    val state by controller.state.collectAsState()
    val original = controller.index.settings.getValue(MaterialQualityKey)
    val entry = state.exposure.project(original)
    val list = rememberLazyListState()
    TrackTeakPageScroll(list)
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = settingsListPadding()) {
        item { TeakLargeTitle(original.title) }
        item {
            if (entry == null) {
                Text("该设置当前不可用", modifier = Modifier.padding(20.dp))
            } else {
                TeakSettingsCard(modifier = Modifier.fillMaxWidth()) {
                    MaterialQualitySelector(entry, original, state.values[MaterialQualityKey] ?: original.default,
                        showTitle = false) { updateIndexedSetting(controller, runtime, MaterialQualityKey, it) }
                }
            }
        }
    }
}

@Composable
internal fun MaterialQualitySelector(
    entry: Setting,
    original: Setting,
    value: SettingValue,
    showTitle: Boolean = true,
    onSelect: (SettingValue) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val current = original.options.firstOrNull { it.value == value }
    val theme = LocalTeakThemeMode.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).selectableGroup()) {
        if (showTitle) {
            Text(entry.title, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                fontSize = 16.sp, color = colors.onBackground)
        }
        for (option in entry.options) {
            val tier = (option.value as? SettingValue.Number)?.value ?: continue
            MaterialPreviewRow(
                materialPreview(theme, tier), option.title, materialDescription(theme, tier),
                checked = option.value == value, compact = showTitle,
                onClick = { onSelect(option.value) },
            )
        }
        // 灰度撤回已保存的档位时，保留名称，不把另一行标成已选。
        if (entry.options.none { it.value == value } && current != null) {
            Text("当前档位为${current.title}", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontSize = 14.sp, color = colors.onBackgroundVariant)
        }
    }
}

@Composable
private fun MaterialPreviewRow(
    image: Int,
    label: String,
    description: String,
    checked: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accent = colors.primary
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().selectable(checked, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (compact) 6.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(painterResource(image), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.width(if (compact) 96.dp else 114.dp).aspectRatio(1.5f)
                .border(if (checked) 2.dp else 1.dp, if (checked) accent else colors.onBackground.copy(alpha = .1f), shape)
                .padding(4.dp).clip(RoundedCornerShape(10.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = if (checked) accent else colors.onBackground, fontSize = 16.sp)
            Text(description, color = colors.onBackgroundVariant, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Box(Modifier.size(19.dp).border(if (checked) 6.dp else 1.5.dp,
            if (checked) accent else colors.onBackgroundVariant.copy(alpha = .65f), CircleShape))
    }
}

internal fun materialDescription(theme: ThemeMode, tier: Int): String = when (tier) {
    0 -> "关闭玻璃效果，优先流畅"
    2 -> when (theme) {
        ThemeMode.Origin -> "按压放大，实时折射"
        ThemeMode.Color -> "双层边光与跟手光晕"
        else -> "玻璃折射与边缘色散"
    }
    else -> when (theme) {
        ThemeMode.Origin -> "按压时模拟透镜效果"
        ThemeMode.Color -> "背景模糊，简化边光"
        else -> "柔光玻璃与细描边"
    }
}

// 按持久化值映射，云控过滤选项后下标可能改变。预览只读取底栏截图，不启动材质渲染。
internal fun materialPreview(theme: ThemeMode, tier: Int): Int = when (theme) {
    ThemeMode.Color -> when (tier) {
        0 -> R.drawable.dock_color_smooth
        2 -> R.drawable.dock_color_premium
        else -> R.drawable.dock_color_balanced
    }
    ThemeMode.Origin -> when (tier) {
        0 -> R.drawable.dock_origin_smooth
        2 -> R.drawable.dock_origin_premium
        else -> R.drawable.dock_origin_balanced
    }
    ThemeMode.Hyper, ThemeMode.Material3 -> when (tier) {
        0 -> R.drawable.dock_hyper_smooth
        2 -> R.drawable.dock_hyper_premium
        else -> R.drawable.dock_hyper_balanced
    }
}
