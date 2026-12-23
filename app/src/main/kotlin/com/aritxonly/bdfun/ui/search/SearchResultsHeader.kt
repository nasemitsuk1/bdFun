package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.domain.SearchFilterState
import com.aritxonly.teakui.icons.AppGlyph
import com.aritxonly.teakui.navigation.TeakMorphMenuAnchor
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val SearchTabLabels = listOf("视频", "直播", "番剧", "影视", "用户")
private val SearchTabAccent = Color(0xFFFB7299)

@Composable
internal fun ResultsTabHeader(
    tab: Int,
    onTabChange: (Int) -> Unit,
    position: androidx.compose.runtime.State<Float>,
    filterMenu: SearchFilterMenuController,
    filters: SearchFilterState,
    onFiltersChange: (SearchFilterState) -> Unit,
    onApplyFilters: (SearchFilterState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    val inactiveColor = MiuixTheme.colorScheme.onBackgroundVariant
    Box(
        modifier = modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier
                .align(if (wide) Alignment.CenterEnd else Alignment.Center)
                .padding(end = if (wide) 64.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchTabLabels.forEachIndexed { index, label ->
                val selected = index == tab
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabChange(index) },
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) SearchTabAccent else inactiveColor,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .background(
                                color = if (selected) SearchTabAccent else Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                            ),
                    )
                }
            }
        }
        // 水平居中对准搜索框右侧「×」，垂直中线对准左侧 4 个分类文字。
        TeakMorphMenuAnchor(
            state = filterMenu.state,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            onClick = filterMenu::requestOpen,
            autoOpen = false,
        ) { onClick ->
            Box(
                modifier = Modifier
                    .size(TeakChromeDefaults.currentTopBarButtonSize)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                    .padding(bottom = 6.5.dp),
                contentAlignment = Alignment.Center,
            ) {
                FunnelGlyph()
            }
        }
    }
}

@Composable
internal fun FunnelGlyph() {
    AppGlyph(teakIcons.Filter, MiuixTheme.colorScheme.onBackgroundVariant, size = TeakChromeDefaults.currentTopBarIconSize, contentDescription = "筛选")
}