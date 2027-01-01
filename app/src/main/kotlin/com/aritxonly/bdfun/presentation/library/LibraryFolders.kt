package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.library.FavoriteFolder
import com.aritxonly.bdfun.feature.library.application.*
import com.aritxonly.teakui.navigation.TeakChip
import com.aritxonly.teakui.navigation.TeakSlidingChipRow
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 网格内容边距：标签行要抵消它，才能铺到屏幕左右边缘。 */
private val LibraryGridInset = 12.dp

/**
 * 收藏夹标签：和直播分区同一套 [TeakSlidingChipRow]——胶囊彼此分开，
 * 选中底色用弹簧在它们之间滑动，不再是点谁谁瞬间变色。
 */
@Composable
internal fun LibraryFolderBar(
    folders: List<FavoriteFolder>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDeleted: suspend (Set<Long>) -> Unit,
) {
    val selectedId = folders.getOrNull(selectedIndex)?.id
    // 稳定 chips 列表，避免每次重组都让 TeakSlidingChipRow 重新量文字。
    val chips = remember(folders) { folders.map { TeakChip(it.id, "${it.title} ${it.count}") } }
    val foldersRepository = LocalCollectionDependencies.current.folders
    EditableCollectionChips(
        eligible = folders.filter { it.canDelete }.map { it.id }.toSet(),
        delete = { id -> foldersRepository.deleteFolder(folders.first { it.id == id }) },
        onDeleted = onDeleted,
        selectedKey = selectedId,
        onSelect = { chip ->
            folders.indexOfFirst { it.id == chip.key }.takeIf { it >= 0 }?.let(onSelect)
        },
        chips = chips,
    )
}

/** 历史页分类胶囊：与收藏夹胶囊同一套滑动指示器，只负责筛选当前已加载的历史条目。 */
@Composable
internal fun LibraryHistoryCategoryBar(
    selected: HistoryCategory,
    onSelect: (HistoryCategory) -> Unit,
) {
    val categories = HistoryCategory.entries
    val chips = remember { categories.map { TeakChip(it.name, it.label) } }
    LibraryChipRow(
        selectedKey = selected.name,
        onSelect = { chip -> categories.firstOrNull { it.name == chip.key }?.let(onSelect) },
        chips = chips,
    )
}

/**
 * 分类标签行：滚动/裁切区域左右各多出网格的 12dp，直接铺到屏幕边缘；
 * 起点用内容边距把这段偏移补回来，所以第一枚标签仍停在原来的位置，
 * 只是右侧不再被截在内容区里。
 *
 * 以前用 `bleed = 12.dp` 让组件自己偏移，但那个偏移只把容器整体挪走，
 * 右边界还是停在内容区（比屏幕少 12dp），最后一枚胶囊就被截在那儿。
 */
@Composable
internal fun LibraryChipRow(
    chips: List<TeakChip>,
    selectedKey: Any?,
    onSelect: (TeakChip) -> Unit,
    inset: androidx.compose.ui.unit.Dp = LibraryGridInset,
    onLongClick: ((TeakChip) -> Unit)? = null,
    particles: com.aritxonly.teakui.motion.TeakParticleBurstState? = null,
    badge: (@Composable androidx.compose.foundation.layout.BoxScope.(TeakChip) -> Unit)? = null,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fullWidth = maxWidth + inset * 2
        TeakSlidingChipRow(
            elasticTravel = true,
            onLongClick = onLongClick, particles = particles, badge = badge,
            chips = chips,
            selectedKey = selectedKey,
            onSelect = onSelect,
            bleed = 0.dp,
            // requiredWidth 已经居中向两边扩展，补回左边距即可。
            contentStartPadding = inset,
            verticalPadding = 6.dp,
            modifier = Modifier.requiredWidth(fullWidth),
        )
    }
}
