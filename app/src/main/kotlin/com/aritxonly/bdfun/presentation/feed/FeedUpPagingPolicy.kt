package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.model.feed.FeedAuthor

/** 一次打开期间保留已有头像的位置，作者分页只在末尾追加。 */
internal fun mergeFeedUpAuthors(
    previous: List<FeedAuthor>,
    incoming: List<FeedAuthor>,
): List<FeedAuthor> {
    val latest = incoming.associateBy { it.mid }
    val existing = previous.mapTo(HashSet()) { it.mid }
    return previous.map { latest[it.mid] ?: it } + incoming.distinctBy { it.mid }.filterNot { it.mid in existing }
}

internal fun feedUpSwipeTarget(
    origin: Int,
    pageCount: Int,
    displacement: Float,
    velocity: Float,
    pageSize: Float,
    minimumFlingVelocity: Float,
): Int {
    val direction = when {
        displacement > 0f && (displacement >= pageSize * 0.25f || velocity >= minimumFlingVelocity) -> 1
        displacement < 0f && (-displacement >= pageSize * 0.25f || velocity <= -minimumFlingVelocity) -> -1
        else -> 0
    }
    return (origin + direction).coerceIn(0, pageCount - 1)
}
