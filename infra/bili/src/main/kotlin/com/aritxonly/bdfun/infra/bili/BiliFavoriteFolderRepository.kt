package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.FavoriteFolderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BiliFavoriteFolderRepository(private val backend: BiliBackend) : FavoriteFolderRepository {
    override suspend fun createFolder(name: String, privateFolder: Boolean) = relationResult("新建收藏夹失败") {
        withContext(Dispatchers.IO) {
            val api = backend.api
            check(api.isLoggedIn && api.csrf.isNotBlank()) { "请先登录" }
            api.postRequest(
                "/x/v3/fav/folder/add",
                mapOf(
                    "title" to name.trim(),
                    "intro" to "",
                    "cover" to "",
                    "privacy" to if (privateFolder) "1" else "0",
                    "csrf" to api.csrf,
                ),
                tolerateEmptyBody = false,
            )
        }.getLong("id")
    }

    override suspend fun deleteFolder(folder: com.aritxonly.bdfun.core.model.library.FavoriteFolder) =
        relationResult("删除收藏夹失败") {
            require(folder.canDelete && folder.id > 0L) { "默认收藏夹不可删除" }
            withContext(Dispatchers.IO) {
                val api = backend.api
                check(api.isLoggedIn && api.csrf.isNotBlank()) { "请先登录" }
                api.postRequest(
                    "/x/v3/fav/folder/del",
                    mapOf(
                        "media_ids" to folder.id.toString(),
                        "platform" to "web",
                        "csrf" to api.csrf,
                    ),
                    tolerateEmptyBody = false,
                )
            }
            Unit
        }
}
