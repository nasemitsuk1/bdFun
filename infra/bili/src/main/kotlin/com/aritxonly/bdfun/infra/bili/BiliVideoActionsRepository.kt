package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.VideoActionsRepository

class BiliVideoActionsRepository(private val backend: BiliBackend) : VideoActionsRepository {
    override suspend fun pgcFollowed(seasonId: Long) = biliOutcome { backend.api.pgcFollowed(seasonId) }
    override suspend fun setPgcFollowed(seasonId: Long, enabled: Boolean) = biliOutcome { backend.api.setPgcFollowed(seasonId, enabled) }
    override suspend fun seasonFavorite(bvid: String) = biliOutcome { backend.api.seasonFavorite(bvid) }
    override suspend fun setSeasonFavorite(seasonId: Long, enabled: Boolean) = biliOutcome { backend.api.setSeasonFavorite(seasonId, enabled) }
    override suspend fun videoRelation(aid: Long, bvid: String) = biliOutcome { backend.api.videoActionRelation(aid, bvid) }
    override suspend fun triple(aid: Long) = biliOutcome { backend.triple(aid) }
    override suspend fun like(aid: Long, enabled: Boolean) = biliOutcome { backend.likeVideo(aid, enabled); Unit }
    override suspend fun dislike(aid: Long, enabled: Boolean) = biliOutcome { backend.dislikeVideo(aid, enabled); Unit }
    override suspend fun coin(aid: Long, count: Int, alsoLike: Boolean) =
        biliOutcome { backend.coinVideo(aid, count, alsoLike); Unit }
    override suspend fun follow(mid: Long, enabled: Boolean) = biliOutcome { backend.followUser(mid, enabled); Unit }
    override suspend fun watchLater(aid: Long) = biliOutcome { backend.addWatchLater(aid) }
    override suspend fun videoFolders(aid: Long) = biliOutcome { backend.api.videoFolders(aid) }
    override suspend fun setFavorite(aid: Long, folderId: Long, enabled: Boolean) =
        biliOutcome { backend.setFavorite(aid, folderId, enabled) }
    override suspend fun removeFavorites(aid: Long, folderIds: Set<Long>) =
        biliOutcome { backend.removeFavoriteAll(aid, folderIds); Unit }
}
