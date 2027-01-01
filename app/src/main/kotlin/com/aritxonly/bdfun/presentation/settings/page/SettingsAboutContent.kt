package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.R
import com.aritxonly.bdfun.core.model.settings.SettingValue
import com.aritxonly.bdfun.feature.settings.application.IndexedSettingsStateHolder
import com.aritxonly.teakui.chrome.TrackTeakPageScroll
import com.aritxonly.teakui.chrome.TeakLargeTitle
import com.aritxonly.teakui.chrome.centeredListWidth
import com.aritxonly.teakui.settings.TeakNavigationPreference
import com.aritxonly.teakui.settings.TeakSettingsGroupCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SettingsAboutContent(session: SettingsBrowserSession, values: Map<String, SettingValue>,
                                  runtime: SettingsPageRuntime, controller: IndexedSettingsStateHolder, modifier: Modifier) {
    val category = session.selected ?: return
    val scroll = rememberScrollState()
    if (!session.navigation.searching) TrackTeakPageScroll(scroll)
    // 参考 HyperIsland：光晕在 389dp 的滚动距离内淡出。
    val distance = with(LocalDensity.current) { AboutFadeDistance.toPx() }
    val progress by remember(scroll, distance) { derivedStateOf { (scroll.value / distance).coerceIn(0f, 1f) } }
    val containerAlpha = .5f + progress * .5f
    val topSpacing = com.aritxonly.teakui.theme.TeakUiStyle.design.contentInset(12.dp)
    val headerGroups = remember(category.groups) {
        category.groups.filter { it.settings.all { s -> s.type == "app_identity" } }
    }
    val developerGroups = remember(category.groups) {
        category.groups.filter { it.title == "开发者" }
    }
    val otherGroups = remember(category.groups) {
        category.groups.filter { it !in headerGroups && it !in developerGroups }
    }
    Box(modifier) {
        if (com.aritxonly.teakui.theme.TeakUiStyle.isClassic) {
            // 经典样式不铺动态光晕背景，保持平面底色。
            Box(Modifier.matchParentSize().background(MiuixTheme.colorScheme.background))
        } else {
            SettingsAboutFloatingBackground(Modifier.matchParentSize(), { 1f - progress }, runtime.settings.animationsEnabled)
        }
        Column(Modifier.fillMaxSize().centeredListWidth().verticalScroll(scroll).padding(settingsListPadding())) {
            TeakLargeTitle(category.name)
            headerGroups.forEach { group ->
                SettingsIndexedGroup(group, session, values, runtime, controller,
                    containerAlpha = containerAlpha, topSpacing = topSpacing)
            }
            SettingsModifiedByGroup(containerAlpha, topSpacing, runtime.navigation.onDeveloper)
            otherGroups.forEach { group ->
                SettingsIndexedGroup(group, session, values, runtime, controller,
                    containerAlpha = containerAlpha, topSpacing = topSpacing)
            }
            developerGroups.forEach { group ->
                SettingsIndexedGroup(group, session, values, runtime, controller,
                    containerAlpha = containerAlpha, topSpacing = topSpacing)
            }
        }
    }
}

@Composable
private fun SettingsModifiedByGroup(
    containerAlpha: Float,
    topSpacing: Dp,
    onOpen: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    TeakSettingsGroupCard("Modified by", containerAlpha = containerAlpha, topSpacing = topSpacing) {
        item("modified_by_aster") {
            TeakNavigationPreference(
                title = "Aster G. Chiu",
                startAction = {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black),
                    )
                },
                onClick = { onOpen("https://github.com/nasemitsuk1") },
            )
        }
        item("modified_by_gemini") {
            TeakNavigationPreference(
                title = "Gemini",
                startAction = {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .padding(5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_nav_gemini_search),
                            contentDescription = "Gemini",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                },
                onClick = { onOpen("https://gemini.google.com") },
            )
        }
    }
}