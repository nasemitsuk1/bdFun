package com.aritxonly.bdfun.feature.video.application

/**
 * 播完自动续播的一次性起播许可，绑定目标分 P。
 *
 * 自动续播切页前 [request]，目标分 P 的播放源准备好后 [consume] 并起播一次；
 * 取源失败或用户主动选集时 [cancel]，避免失败请求残留、被下一次手动播放误消费。
 */
class PlaybackContinuationStateHolder {
    private var targetCid: Long? = null

    fun request(cid: Long) {
        if (cid > 0L) targetCid = cid
    }

    /** 目标分 P 的播放源已准备好：取出许可并清除，只有第一次返回 true。 */
    fun consume(cid: Long): Boolean {
        if (targetCid != cid) return false
        targetCid = null
        return true
    }

    /** 取消待消费许可；传 [cid] 时仅取消该分 P，避免误清另一次切页的许可。 */
    fun cancel(cid: Long? = null) {
        if (cid == null || targetCid == cid) targetCid = null
    }
}
