package com.aritxonly.bdfun

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.FavoriteFolderRepository
import com.aritxonly.bdfun.core.domain.FollowGroupRepository
import com.aritxonly.bdfun.core.domain.FollowSettings
import com.aritxonly.bdfun.feature.relations.application.FollowActions
import com.aritxonly.bdfun.core.model.user.FollowingGroup
import com.aritxonly.bdfun.design.FollowChip
import com.aritxonly.bdfun.ui.CollectionDependencies
import com.aritxonly.bdfun.ui.LocalCollectionDependencies
import com.aritxonly.bdfun.ui.TeakBareTheme
import com.aritxonly.teakui.modal.TeakModalHost
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class FollowMenuFixture(private val initial: Boolean = true) :
    FollowGroupRepository, FavoriteFolderRepository, FollowActions {
    private val followed = androidx.compose.runtime.mutableStateOf(initial)
    @Volatile var requested = false
    @Volatile var confirmed = initial
    @Volatile var special = false
    @Volatile var saved = emptySet<Long>()
    override suspend fun ensureFollowed(mid: Long, request: suspend () -> Unit): Outcome<Unit> {
        check(!initial && !requested)
        request()
        kotlinx.coroutines.delay(350)
        check(requested)
        confirmed = true
        return Outcome.Success(Unit)
    }
    override suspend fun settings(mid: Long) = Outcome.Success(FollowSettings(false, setOf(1L)))
    override suspend fun groups() = Outcome.Success(listOf(FollowingGroup(1, "音乐", 3)))
    override suspend fun setSpecial(mid: Long, enabled: Boolean): Outcome<Unit> {
        check(!initial && confirmed)
        special = enabled
        return Outcome.Success(Unit)
    }
    override suspend fun setGroups(mid: Long, ids: Set<Long>): Outcome<Unit> {
        check(confirmed)
        saved = ids
        return Outcome.Success(Unit)
    }
    override suspend fun deleteGroup(id: Long) = error("unexpected delete")
    override suspend fun deleteFolder(folder: com.aritxonly.bdfun.core.model.library.FavoriteFolder) = error("unexpected delete")
    override suspend fun createGroup(name: String) = Outcome.Success(2L)
    override suspend fun createFolder(name: String, privateFolder: Boolean) = error("意外创建收藏夹")

    fun show(activity: SettingsActivity) = activity.setContent {
        TeakBareTheme(AppGraph.settings) { _, _ ->
            CompositionLocalProvider(LocalCollectionDependencies provides
                CollectionDependencies(this@FollowMenuFixture, this@FollowMenuFixture, this@FollowMenuFixture)) {
                TeakModalHost {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val colors = MiuixTheme.colorScheme
                        FollowChip(followed.value, colors.surface, colors.primary, colors.onSurface,
                            onClick = { check(!initial && !requested); requested = true; followed.value = true }, mid = 123L)
                    }
                }
            }
        }
    }
}
