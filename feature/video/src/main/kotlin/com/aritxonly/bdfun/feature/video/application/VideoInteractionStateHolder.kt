package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.*
import com.aritxonly.bdfun.core.domain.VideoActionsRepository
import com.aritxonly.bdfun.core.model.library.FavoriteFolder
import com.aritxonly.bdfun.core.model.video.VideoDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthorRelation(val followed: Boolean = false, val mutual: Boolean = false)
data class StaffRelationToken(val detailRevision: Long, val members: Map<Long, Long>)
data class VideoRelations(
    val author: AuthorRelation = AuthorRelation(),
    val members: Map<Long, AuthorRelation> = emptyMap(),
)

data class VideoInteractionState(
    val detail: VideoDetail? = null,
    val liked: Boolean = false, val disliked: Boolean = false, val likeCount: Long = 0,
    val coined: Boolean = false, val coinCount: Long = 0,
    val favorited: Boolean = false, val favoriteCount: Long = 0, val shareCount: Long = 0,
    val relations: VideoRelations = VideoRelations(),
    val favorites: VideoFavoriteState = VideoFavoriteState(), val busy: Boolean = false,
) {
    val relation get() = relations.author
    val memberRelations get() = relations.members
    val followed get() = relations.author.followed
    val mutual get() = relations.author.mutual
    val season get() = favorites.season
    val seasonFav get() = season.selected
    val seasonFavBusy get() = season.busy
    val folders get() = favorites.folders
    val folderIds get() = favorites.folderIds
    val favoritesLoading get() = favorites.favoritesLoading
    val favoritesLoaded get() = favorites.favoritesLoaded
    val pendingFolder get() = favorites.pendingFolder
}

data class SeasonFavoriteState(val selected: Boolean? = null, val busy: Boolean = false)

data class VideoFavoriteState(
    val folders: List<FavoriteFolder> = emptyList(), val folderIds: Set<Long> = emptySet(),
    val favoritesLoading: Boolean = false, val favoritesLoaded: Boolean = false,
    val pendingFolder: Long? = null,
    val season: SeasonFavoriteState = SeasonFavoriteState(),
)

/** 写操作按视频隔离；失败或取消撤销乐观状态，旧单集响应不能回写当前单集。 */
class VideoInteractionStateHolder(private val repository: VideoActionsRepository) {
    private val mutableState = MutableStateFlow(VideoInteractionState())
    val state = mutableState.asStateFlow()
    private var revision = 0L
    private var relationRevision = 0L
    private val staffRelationRevisions = mutableMapOf<Long, Long>()
    private var actionRelationRevision = 0L
    private var favoriteReadRevision = 0L
    private var seasonFavoriteRevision = 0L

    fun bind(detail: VideoDetail) {
        if (mutableState.value.detail?.bvid == detail.bvid) return
        revision++
        relationRevision++
        staffRelationRevisions.clear()
        actionRelationRevision++
        favoriteReadRevision++
        seasonFavoriteRevision++
        mutableState.value = VideoInteractionState(
            detail, detail.liked, false, detail.like, detail.coined, detail.coin,
            detail.favorited, detail.favorite, detail.share,
            VideoRelations(author = AuthorRelation(detail.isFollowed)),
        )
    }

    suspend fun loadVideoRelation() {
        if (mutableState.value.busy) return
        val detail = mutableState.value.detail ?: return
        if (detail.isPgc || detail.aid <= 0) return
        val version = revision
        val readVersion = ++actionRelationRevision
        val seasonVersion = seasonFavoriteRevision
        val result = repository.videoRelation(detail.aid, detail.bvid)
        if (version == revision && readVersion == actionRelationRevision && result is Outcome.Success) {
            val relation = result.value
            mutableState.update { it.copy(liked = relation.liked, disliked = relation.disliked,
                coined = relation.coined, favorited = relation.favorited,
                favorites = if (detail.ugcSeasonId > 0 && relation.seasonFavorite != null && seasonVersion == seasonFavoriteRevision)
                    it.favorites.copy(season = it.season.copy(selected = relation.seasonFavorite)) else it.favorites) }
        }
    }

    fun invalidateVideoRelation() { actionRelationRevision++ }

    fun clearSeasonFavorite() {
        seasonFavoriteRevision++
        mutableState.update { it.copy(favorites = it.favorites.copy(season = SeasonFavoriteState())) }
    }

    suspend fun loadSeasonFavorite() {
        val detail = mutableState.value.detail ?: return
        if ((if (detail.isPgc) detail.seasonId else detail.ugcSeasonId) <= 0) return
        val version = revision
        val readVersion = ++seasonFavoriteRevision
        val result = if (detail.isPgc) repository.pgcFollowed(detail.seasonId) else repository.seasonFavorite(detail.bvid)
        if (version == revision && readVersion == seasonFavoriteRevision && result is Outcome.Success) mutableState.update { it.copy(favorites = it.favorites.copy(season = it.season.copy(selected = result.value))) }
    }

    suspend fun toggleSeasonFavorite(): String? {
        val current = mutableState.value
        val detail = current.detail ?: return "合集不可用"
        val selected = current.seasonFav ?: return "订阅状态尚未加载"
        val id = if (detail.isPgc) detail.seasonId else detail.ugcSeasonId
        if (id <= 0 || current.seasonFavBusy) return "合集不可用"
        val version = revision
        val actionVersion = ++seasonFavoriteRevision
        mutableState.update { it.copy(favorites = it.favorites.copy(season = it.season.copy(busy = true))) }
        try {
            val result = if (detail.isPgc) repository.setPgcFollowed(id, !selected) else repository.setSeasonFavorite(id, !selected)
            return when (result) {
                is Outcome.Success -> { if (version == revision && actionVersion == seasonFavoriteRevision) mutableState.update { it.copy(favorites = it.favorites.copy(season = it.season.copy(selected = !selected))) }; null }
                is Outcome.Failure -> result.error.messageOr("订阅操作失败")
            }
        } finally {
            if (version == revision && actionVersion == seasonFavoriteRevision) mutableState.update { it.copy(favorites = it.favorites.copy(season = it.season.copy(busy = false))) }
        }
    }

    fun recordShare() {
        if (mutableState.value.detail != null) mutableState.update { it.copy(shareCount = it.shareCount + 1) }
    }

    fun relationToken(): Long = relationRevision
    fun staffRelationToken(): StaffRelationToken = StaffRelationToken(revision, staffRelationRevisions.toMap())
    fun restoreStaffRelations(relations: Map<Long, AuthorRelation>, token: StaffRelationToken) {
        if (token.detailRevision != revision) return
        val accepted = relations.filter { (mid, _) ->
            (staffRelationRevisions[mid] ?: 0L) == (token.members[mid] ?: 0L)
        }
        if (accepted.isNotEmpty()) mutableState.update {
            it.copy(relations = it.relations.copy(members = it.relations.members + accepted))
        }
    }
    fun restoreFollowed(value: Boolean, token: Long, mutual: Boolean = false) {
        if (token == relationRevision) mutableState.update {
            it.copy(relations = it.relations.copy(author = AuthorRelation(value, mutual)))
        }
    }

    fun folderCreated(folder: FavoriteFolder) {
        mutableState.update { state ->
            val folders = state.folders
            if (folders.any { it.id == folder.id }) state
            else state.copy(favorites = state.favorites.copy(folders = folders + folder))
        }
    }

    suspend fun loadFavorites() {
        val initial = mutableState.value
        val detail = initial.detail ?: return
        if (initial.favoritesLoading || initial.favoritesLoaded) return
        val version = revision
        val readVersion = ++favoriteReadRevision
        mutableState.update { it.copy(
            favorites = it.favorites.copy(
                favoritesLoading = true,
            ),
        ) }
        try {
            val folders = repository.videoFolders(detail.aid)
            if (folders !is Outcome.Success) return
            if (version == revision && readVersion == favoriteReadRevision) mutableState.update { it.copy(
                favorites = it.favorites.copy(
                    folders = folders.value.folders,
                    folderIds = folders.value.selected,
                    favoritesLoaded = true,
                ),
            ) }
        } finally {
            if (version == revision && readVersion == favoriteReadRevision) mutableState.update { it.copy(
                favorites = it.favorites.copy(
                    favoritesLoading = false,
                ),
            ) }
        }
    }

    suspend fun toggleLike(): String? = optimistic(
        { it.copy(liked = !it.liked, disliked = false,
            likeCount = (it.likeCount + if (it.liked) -1 else 1).coerceAtLeast(0)) },
        { repository.like(it.detail!!.aid, it.liked) },
        { if (it.liked) "点赞成功" else "已取消赞" }, "点赞失败",
    )

    suspend fun toggleDislike(): String? = optimistic(
        { it.copy(disliked = !it.disliked, liked = if (!it.disliked) false else it.liked,
            likeCount = (it.likeCount - if (!it.disliked && it.liked) 1 else 0).coerceAtLeast(0)) },
        { repository.dislike(it.detail!!.aid, it.disliked) },
        { if (it.disliked) "感谢反馈" else "已取消反馈" }, "操作失败",
    )

    suspend fun toggleFollow(mid: Long): String? {
        relationRevision++
        return optimistic({ it.copy(relations = it.relations.copy(author = it.relations.author.copy(followed = !it.followed))) },
            { repository.follow(mid, it.followed) },
            { if (it.followed) "关注成功" else "已取消关注" }, "操作失败")
    }

    suspend fun toggleStaffFollow(mid: Long): String? {
        if (mid <= 0) return null
        staffRelationRevisions[mid] = (staffRelationRevisions[mid] ?: 0L) + 1L
        val before = mutableState.value.memberRelations[mid] ?: AuthorRelation()
        return optimistic(
            { it.copy(relations = it.relations.copy(members = it.relations.members + (mid to before.copy(followed = !before.followed)))) },
            { repository.follow(mid, it.memberRelations[mid]?.followed == true) },
            { if (it.memberRelations[mid]?.followed == true) "关注成功" else "已取消关注" },
            "操作失败",
        )
    }

    private suspend fun optimistic(
        transform: (VideoInteractionState) -> VideoInteractionState,
        action: suspend (VideoInteractionState) -> Outcome<Unit>,
        message: (VideoInteractionState) -> String,
        fallback: String,
    ): String? {
        val before = mutableState.value
        if (before.detail == null || before.busy) return null
        val version = revision
        actionRelationRevision++
        val next = transform(before)
        mutableState.value = next.copy(busy = true)
        try {
            val result = action(next)
            if (version != revision) return null
            return when (result) {
                is Outcome.Success -> message(next)
                is Outcome.Failure -> { mutableState.value = before; result.error.messageOr(fallback) }
            }
        } catch (cancelled: CancellationException) {
            if (version == revision) mutableState.value = before
            throw cancelled
        } finally {
            if (version == revision) mutableState.update { it.copy(busy = false) }
        }
    }

    private suspend fun perform(action: suspend (VideoInteractionState, Long) -> String?): String? {
        val before = mutableState.value
        if (before.busy || before.detail == null) return null
        val version = revision
        actionRelationRevision++
        mutableState.update { it.copy(busy = true) }
        try { return action(before, version).takeIf { version == revision } }
        finally { if (version == revision) mutableState.update { it.copy(
            busy = false,
            favorites = it.favorites.copy(
                pendingFolder = null,
            ),
        ) } }
    }

    suspend fun coin(count: Int, alsoLike: Boolean = false): String? = perform { before, version ->
        val result = repository.coin(before.detail!!.aid, count, alsoLike)
        if (result is Outcome.Success && version == revision) {
            mutableState.update {
                // select_like=1 时服务端会顺带点赞，界面要跟上，否则看起来没生效。
                val likeDelta = if (alsoLike && !it.liked) 1 else 0
                it.copy(
                    coined = true,
                    coinCount = it.coinCount + count,
                    liked = it.liked || alsoLike,
                    likeCount = it.likeCount + likeDelta,
                )
            }
        }
        if (result is Outcome.Success) "投币成功" else "投币失败"
    }

    suspend fun watchLater(): String? = perform { before, _ ->
        val result = repository.watchLater(before.detail!!.aid)
        if (result is Outcome.Success && result.value) "已添加到稍后再看" else "添加稍后再看失败"
    }

    suspend fun toggleFolder(folderId: Long): String? = perform { before, version ->
        val contains = folderId in before.folderIds
        mutableState.update { it.copy(
            favorites = it.favorites.copy(
                pendingFolder = folderId,
            ),
        ) }
        val result = repository.setFavorite(before.detail!!.aid, folderId, !contains)
        if (result is Outcome.Success && result.value && version == revision) {
            mutableState.update { it.copy(
                favorites = it.favorites.copy(
                    folderIds = if (contains) it.folderIds - folderId else it.folderIds + folderId,
                ),
                favorited = if (contains) (it.folderIds - folderId).isNotEmpty() else true,
                favoriteCount = (it.favoriteCount + if (contains) -1 else 1).coerceAtLeast(0),
            ) }
            if (contains) "已取消收藏" else "已收藏"
        } else if (contains) "取消收藏失败" else "收藏失败"
    }

    /**
     * 「选完收藏夹再点完成」：把当前选择与已有收藏夹做 diff，逐个提交后一次性回写状态。
     * 不做逐次 toggle 的乐观动画，避免用户连续勾选时每个勾都发一次请求。
     */
    suspend fun applyFolders(desired: Set<Long>): String? = perform { before, version ->
        val aid = before.detail!!.aid
        val current = before.folderIds
        val added = desired - current
        val removed = current - desired
        if (added.isEmpty() && removed.isEmpty()) return@perform null
        var ok = true
        val applied = current.toMutableSet()
        for (id in added) {
            if (repository.setFavorite(aid, id, true) != Outcome.Success(true)) ok = false else applied += id
        }
        for (id in removed) {
            if (repository.setFavorite(aid, id, false) != Outcome.Success(true)) ok = false else applied -= id
        }
        if (version == revision) {
            val countDelta = when {
                before.folderIds.isEmpty() && applied.isNotEmpty() -> 1
                before.folderIds.isNotEmpty() && applied.isEmpty() -> -1
                else -> 0
            }
            mutableState.update {
                it.copy(
                    favorites = it.favorites.copy(folderIds = applied),
                    favorited = applied.isNotEmpty(),
                    favoriteCount = (it.favoriteCount + countDelta).coerceAtLeast(0),
                )
            }
        }
        if (ok) "已更新收藏" else "部分收藏夹保存失败"
    }

    suspend fun removeFavorites(): String? = perform { before, version ->
        val aid = before.detail!!.aid
        val ids = before.folderIds.ifEmpty {
            when (val folders = repository.videoFolders(aid)) {
                is Outcome.Success -> folders.value.selected
                is Outcome.Failure -> return@perform folders.error.messageOr("获取收藏夹失败")
            }
        }
        if (version != revision) return@perform null
        if (ids.isEmpty()) return@perform "未查到该视频所在的收藏夹，请稍后重试"
        // 取消期间，较早发起的预取不能再写回旧勾选。
        favoriteReadRevision++
        mutableState.update { it.copy(favorites = it.favorites.copy(favoritesLoading = false)) }
        val result = repository.removeFavorites(aid, ids)
        val remaining = mutableSetOf<Long>()
        if (result is Outcome.Failure) {
            for (id in ids) {
                if (version != revision) return@perform null
                if (repository.setFavorite(aid, id, false) != Outcome.Success(true)) remaining += id
            }
            if (remaining.size == ids.size) return@perform "取消收藏失败：${result.error.messageOr("未知错误")}"
        }
        if (version != revision) return@perform null
        mutableState.update { it.copy(
            favorites = it.favorites.copy(folderIds = remaining),
            favorited = remaining.isNotEmpty(),
            favoriteCount = if (remaining.isEmpty()) (it.favoriteCount - 1).coerceAtLeast(0) else it.favoriteCount,
        ) }
        if (remaining.isEmpty()) "已取消收藏" else "部分收藏夹取消失败"
    }

    suspend fun tripleAction(onSuccess: () -> Unit = {}): String? = perform { before, version ->
        when (val result = repository.triple(before.detail!!.aid)) {
            is Outcome.Failure -> "一键三连失败：${result.error.messageOr("未知错误")}"
            is Outcome.Success -> {
                val value = result.value
                if (version == revision && value.favorite) favoriteReadRevision++
                if (version == revision) mutableState.update {
                    it.copy(favorites = if (value.favorite) it.favorites.copy(folderIds = emptySet(), favoritesLoaded = false, favoritesLoading = false) else it.favorites,
                        liked = it.liked || value.like,
                        likeCount = it.likeCount + if (value.like && !it.liked) 1 else 0,
                        disliked = if (value.like) false else it.disliked,
                        coined = it.coined || value.coin,
                        coinCount = it.coinCount + if (value.coin && !it.coined) value.multiply else 0,
                        favorited = it.favorited || value.favorite,
                        favoriteCount = it.favoriteCount + if (value.favorite && !it.favorited) 1 else 0)
                }
                val complete = (before.liked || value.like) && (before.coined || value.coin) &&
                    (before.favorited || value.favorite)
                if (complete && version == revision) onSuccess()
                if (complete) "已一键三连" else "一键三连部分失败"
            }
        }
    }
}
