package com.aritxonly.bdfun

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.aritxonly.bdfun.core.model.user.UserProfile
import com.aritxonly.bdfun.feature.home.presentation.HomeFeedState
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow

/** 首页首屏加载完成后加载当前动态分类，已加载时复用同一份状态。 */
@Composable
internal fun PrefetchDynamicOnHome(active: Boolean, home: HomeFeedState, session: UserProfile?, tab: String) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val revision = AppGraph.session.identity.revision
    val sessionReady = AppGraph.session.resolved && !AppGraph.session.refreshing
    LaunchedEffect(active, home, session, tab, revision, lifecycle, sessionReady) {
        if (!active || session == null || !sessionReady) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // 优先让首页完成首屏；非推荐起始页、空结果或慢网也不能无限阻塞动态。
            kotlinx.coroutines.withTimeoutOrNull(1500L) {
                snapshotFlow {
                    !home.loading && !home.refreshing && (home.videos.isNotEmpty() || home.error != null)
                }.first { it }
            }
            AppGraph.dynamicFeedStateFor(tab).ensureLoaded(true)
        }
    }
}
