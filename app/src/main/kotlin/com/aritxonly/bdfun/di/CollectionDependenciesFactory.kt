package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.feature.relations.application.FollowMenuCoordinator
import com.aritxonly.bdfun.infra.bili.BiliBackend
import com.aritxonly.bdfun.infra.bili.BiliFavoriteFolderRepository
import com.aritxonly.bdfun.infra.bili.BiliFollowGroupRepository
import com.aritxonly.bdfun.ui.CollectionDependencies

internal fun createCollectionDependencies(api: BiliBackend) = CollectionDependencies(
    groups = BiliFollowGroupRepository(api),
    folders = BiliFavoriteFolderRepository(api),
    followActions = FollowMenuCoordinator(api.followResults),
)
