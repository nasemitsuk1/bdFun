package com.aritxonly.bdfun.core.model.library

data class HistoryItem(
    val bvid: String,
    val title: String,
    val cover: String,
    val author: String,
    val viewedAt: Long,
    val progress: Int,
    val duration: Int,
    val metrics: HistoryVideoMetrics = HistoryVideoMetrics(),
    /** 稿件 aid：批量删除历史 / 稍后再看时要用；历史游标接口放在 history.oid 里。 */
    val aid: Long = 0,
    val cid: Long = 0,
    /** 历史接口的 history.business：archive / article / live / pgc 等，用于分类。 */
    val business: String = "",
    /** 历史记录顶层 kid；剧集可能与 history.oid 不同。 */
    val historyKid: Long = 0,
) {
    val play get() = metrics.play
    val danmaku get() = metrics.danmaku
    val isCharge get() = metrics.isCharge
}

data class HistoryVideoMetrics(val play: Int = 0, val danmaku: Int = 0, val isCharge: Boolean = false)
