package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.common.*
import com.aritxonly.bdfun.core.domain.RelationRepository
import kotlinx.coroutines.CancellationException
import com.aritxonly.bdfun.core.model.user.FollowingGroup
import com.aritxonly.bdfun.infra.bili.mapper.mapFollowingGroups
import com.aritxonly.bdfun.infra.bili.mapper.mapGroupMembers

class BiliRelationRepository(private val backend: BiliBackend) : RelationRepository {
    private suspend fun groupRows(path: String, params: Map<String, String>): org.json.JSONArray {
        val root = backend.api.rawRequest(path, params)
        val code = root.getInt("code")
        if (code != 0) throw BiliException(code, apiMessage(code, root.optString("message")))
        return if (root.isNull("data")) org.json.JSONArray() else root.getJSONArray("data")
    }

    override suspend fun followingGroups() = relationResult("分组加载失败") {
        mapFollowingGroups(groupRows("/x/relation/tags", emptyMap()))
    }

    override suspend fun groupMembers(mid: Long, group: FollowingGroup, page: Int, frequent: Boolean) =
        relationResult("分组成员加载失败") {
            val rows = groupRows("/x/relation/tag", mapOf(
                "mid" to mid.toString(), "tagid" to group.id.toString(), "pn" to page.toString(),
                "ps" to "20", "order_type" to if (frequent) "attention" else "",
            ))
            mapGroupMembers(rows, group.count, page)
        }

    override suspend fun users(mid: Long, fans: Boolean, page: Int, frequent: Boolean) =
        relationResult("加载失败，请重试") { backend.relationUsers(mid, fans, page, frequent) }
    override suspend fun searchFollowings(mid: Long, keyword: String, page: Int) = relationResult("搜索失败，请重试") {
        val data = backend.api.dataRequest("/x/relation/followings/search", mapOf(
            "vmid" to mid.toString(), "pn" to page.toString(), "ps" to "20", "name" to keyword,
            "order" to "desc", "order_type" to "attention", "gaia_source" to "main_web", "web_location" to "333.999",
        ), signed = true)
        com.aritxonly.bdfun.infra.bili.mapper.mapRelationPage(data, null, { true }, page)
    }
    override suspend fun attribute(mid: Long) = relationResult("操作失败，请重试") { backend.relation(mid) }
    override suspend fun attributes(mids: List<Long>) = relationResult("操作失败，请重试") { backend.relations(mids) }
    override suspend fun follow(mid: Long, followed: Boolean) = relationResult("操作失败，请重试") {
        backend.followUser(mid, followed); Unit
    }
}
/** 关系页只展示原异常文案；不把原空串变成统一错误提示。 */
internal suspend fun <T> relationResult(fallback: String, block: suspend () -> T): Outcome<T> = try {
    Outcome.Success(block())
} catch (cancel: CancellationException) {
    throw cancel
} catch (failure: Exception) {
    Outcome.Failure(AppError.Unknown(failure.message ?: fallback))
}
