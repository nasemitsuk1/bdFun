package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.domain.FavoriteFolderRepository
import com.aritxonly.bdfun.core.domain.FollowGroupRepository
import com.aritxonly.bdfun.feature.relations.application.FollowActions
import androidx.compose.runtime.staticCompositionLocalOf
import com.aritxonly.bdfun.AppGraph

/** 关注与收藏相关页面显式接收的能力组，页面只依赖所需窄接口。 */
internal data class CollectionDependencies(
    val groups: FollowGroupRepository,
    val folders: FavoriteFolderRepository,
    val followActions: FollowActions,
)

internal val LocalCollectionDependencies = staticCompositionLocalOf {
    AppGraph.collectionDependencies
}
