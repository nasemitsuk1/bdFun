package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.chrome.TeakScrollContainer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.data.SearchUser
import com.aritxonly.bdfun.data.VideoItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SearchResultList(
    page: Int, presentation: SearchResultsPresentation,
    content: com.aritxonly.bdfun.feature.search.application.SearchUiState,
    onOpenVideo: (VideoItem) -> Unit, onOpenUser: (SearchUser) -> Unit,
    onLoadMore: () -> Unit = {},
    onLoadMoreUsers: () -> Unit = {},
    onLoadMoreLive: () -> Unit = {},
) {
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    val pageColors = MiuixTheme.colorScheme
    val listState = presentation.listStates[page.coerceIn(0, presentation.listStates.lastIndex)]
    val currentContent by androidx.compose.runtime.rememberUpdatedState(content)
    val loadMore by androidx.compose.runtime.rememberUpdatedState(onLoadMore)
    val loadMoreLive by androidx.compose.runtime.rememberUpdatedState(onLoadMoreLive)
    val loadMoreUsers by androidx.compose.runtime.rememberUpdatedState(onLoadMoreUsers)
    if (page == 0 || page == 1 || page == 4) {
        LaunchedEffect(listState, page) {
            snapshotFlow {
                val layout = listState.layoutInfo
                Triple(layout.visibleItemsInfo.lastOrNull()?.index ?: -1, layout.totalItemsCount,
                    (when (page) { 0 -> currentContent.results.size; 4 -> currentContent.users.size; else -> currentContent.live.rooms.size }) to (if (page == 1) currentContent.live.loading || currentContent.live.error != null else currentContent.loading))
            }.collect { (last, total, data) ->
                val (size, loading) = data
                if (!loading && size > 0 && total > 0 && last >= total - 4) {
                    when (page) { 0 -> loadMore(); 4 -> loadMoreUsers(); else -> loadMoreLive() }
                }
            }
        }
    }
    val firstLoading = when (page) {
        0 -> content.loading && !content.loadedOnce
        1 -> !content.live.loaded && content.live.error == null && content.live.rooms.isEmpty()
        2 -> content.pgc.loading && content.pgc.bangumi.isEmpty()
        3 -> content.pgc.loading && content.pgc.films.isEmpty()
        else -> content.loading && content.users.isEmpty()
    }
    if (firstLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MiuixLoadingRow(verticalPadding = 0.dp, label = null)
        }
        return
    }
    TeakScrollContainer(listState, Modifier.fillMaxSize(), maxWidth = com.aritxonly.bdfun.ui.videoListMaxWidth()) {
    LazyVerticalGrid(
        columns = com.aritxonly.bdfun.ui.videoListGridCells(wide, if (page == 1) 2 else 1),
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            // 顶栏 + Tab 栏 + 一点间距
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                HomeTopBarHeight + if (useSingleRowSearchResults()) 6.dp else 54.dp,
            bottom = 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        if (page == 0) searchResultStatusItems(content, pageColors)
        when (page) {
            0 -> {
                popularSearchUserItems(content.popularUsers, onOpenUser, onOpenVideo)
                searchVideoResultItems(content, pageColors, onOpenVideo)
                searchVideoPageFooter(content, pageColors)
            }
            1 -> searchLiveResultItems(content, pageColors, onLoadMoreLive)
            2 -> searchPgcResultItems(content.pgc.bangumi, content, pageColors, "番剧")
            3 -> searchPgcResultItems(content.pgc.films, content, pageColors, "影视")
            else -> searchUserResultItems(content, pageColors, onOpenUser)
        }

    }
    }
}
