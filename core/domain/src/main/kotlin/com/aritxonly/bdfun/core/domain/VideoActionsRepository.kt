package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.library.FavoriteFolder

data class TripleResult(val like: Boolean, val coin: Boolean, val favorite: Boolean, val multiply: Int)

data class VideoActionRelation(val liked: Boolean, val coined: Boolean, val favorited: Boolean, val disliked: Boolean, val seasonFavorite: Boolean? = null)

data class VideoFolders(val folders: List<FavoriteFolder>, val selected: Set<Long>)

interface VideoActionsRepository {
    suspend fun videoRelation(aid: Long, bvid: String): Outcome<VideoActionRelation> = Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("不支持"))
    suspend fun triple(aid: Long): Outcome<TripleResult>
    suspend fun seasonFavorite(bvid: String): Outcome<Boolean> = Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("不支持合集订阅"))
    suspend fun pgcFollowed(seasonId: Long): Outcome<Boolean> = Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("未获取追番状态"))
    suspend fun setPgcFollowed(seasonId: Long, enabled: Boolean): Outcome<Unit> = Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("追番不可用"))
    suspend fun setSeasonFavorite(seasonId: Long, enabled: Boolean): Outcome<Unit> = Outcome.Failure(com.aritxonly.bdfun.core.common.AppError.Unknown("不支持合集订阅"))
    suspend fun like(aid: Long, enabled: Boolean): Outcome<Unit>
    suspend fun dislike(aid: Long, enabled: Boolean): Outcome<Unit>
    /** 投币；[alsoLike] 对应 B 站 `select_like`，投币时同时点赞。 */
    suspend fun coin(aid: Long, count: Int, alsoLike: Boolean = false): Outcome<Unit>
    suspend fun follow(mid: Long, enabled: Boolean): Outcome<Unit>
    suspend fun watchLater(aid: Long): Outcome<Boolean>
    suspend fun videoFolders(aid: Long): Outcome<VideoFolders>
    suspend fun setFavorite(aid: Long, folderId: Long, enabled: Boolean): Outcome<Boolean>
    suspend fun removeFavorites(aid: Long, folderIds: Set<Long>): Outcome<Unit>
}
