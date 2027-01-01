package com.aritxonly.bdfun.infra.bili

import android.net.Uri
import com.aritxonly.bdfun.core.domain.CommentImageRepository

class BiliCommentImageRepository(private val uploadImage: suspend (String) -> String?) : CommentImageRepository {
    constructor(backend: BiliBackend) : this({ reference -> backend.uploadCommentImage(Uri.parse(reference)) })
    override suspend fun upload(reference: String) = biliOutcome { uploadImage(reference) }
    /** 发送已成功。损坏的本地附件信息不应影响文字回显。 */
    fun pictureUrls(payload: String?): List<String> {
        if (payload.isNullOrBlank()) return emptyList()
        return try {
            com.aritxonly.bdfun.infra.bili.mapper.commentPictures(org.json.JSONArray(payload))
        } catch (_: org.json.JSONException) {
            emptyList()
        }
    }
}
