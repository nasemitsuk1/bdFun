package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.MembershipRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** 用户搜索缺少会员标记。只补查已显示的账号，相同 mid 合并请求，失败不当成非会员。 */
class BiliMembershipRepository(private val backend: BiliBackend) : MembershipRepository {
    private data class MembershipEntry(val active: Boolean, val timestamp: Long)
    private val entries = object : LinkedHashMap<Long, MembershipEntry>(512, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, MembershipEntry>) = size > 512
    }
    private val locks = Array(32) { Mutex() }
    private val slots = Semaphore(2)

    override fun cached(mid: Long): Boolean? = synchronized(entries) {
        entries[mid]?.takeIf { System.nanoTime() - it.timestamp < 600_000_000_000L }?.active
    }

    override suspend fun isVip(mid: Long): Boolean? {
        if (mid <= 0) return null
        return locks[(mid % locks.size).toInt()].withLock {
            cached(mid) ?: slots.withPermit {
                withContext(Dispatchers.IO) {
                    cancellableCatching {
                        val data = backend.api.dataRequest("/x/web-interface/card", mapOf("mid" to mid.toString()))
                        activeMembership(data.optJSONObject("card"))
                    }.getOrNull()?.also { active ->
                        synchronized(entries) { entries[mid] = MembershipEntry(active, System.nanoTime()) }
                    }
                }
            }
        }
    }
}

internal fun activeMembership(card: JSONObject?): Boolean? {
    val vip = card?.optJSONObject("vip") ?: return null
    val status = vip.optInt("status", vip.optInt("vipStatus", -1))
    return if (status < 0) null else status == 1
}
