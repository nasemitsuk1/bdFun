package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.common.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class BiliCommentImageRepositoryTest {
    @Test fun uploadForwardsReferenceAndKeepsEncodedBodyUnchanged() = runBlocking {
        var received = ""
        val raw = "  encoded-pictures  "
        val repository = BiliCommentImageRepository { reference -> received = reference; raw }
        assertEquals(Outcome.Success(raw), repository.upload("content://picker/图片%20a"))
        assertEquals("content://picker/图片%20a", received)
    }
    @Test fun nullableBackendFailureRemainsNullAndExceptionsBecomeOutcomeFailure() = runBlocking {
        assertEquals(Outcome.Success(null), BiliCommentImageRepository { null }.upload("one"))
        assertTrue(BiliCommentImageRepository { error("offline") }.upload("one") is Outcome.Failure)
    }
    @Test fun cancellationPropagates() = runBlocking {
        try {
            BiliCommentImageRepository { throw CancellationException("leave") }.upload("one")
            fail("取消必须传播")
        } catch (cancel: CancellationException) { assertEquals("leave", cancel.message) }
    }
    @Test fun picturePayloadParsingToleratesEscapesAndGarbage() {
        val repository = BiliCommentImageRepository { null }
        assertEquals(
            listOf("https://example.com/a.jpg?x=1&y=2"),
            repository.pictureUrls("""[{"url":"https:\/\/example.com\/a.jpg?x=1\u0026y=2"}]"""),
        )
        assertEquals(emptyList<String>(), repository.pictureUrls(null))
        assertEquals(emptyList<String>(), repository.pictureUrls("not json"))
        assertEquals(emptyList<String>(), repository.pictureUrls("""[{"img_src":""}]"""))
    }
    @Test fun ignoresNestedLinksAndKeepsPictureOrder() {
        val payload = """[{"img_src":"https://example.com/a.jpg","url":"other","meta":{"url":"nested"}},
            {"img_src":"","url":"https://example.com/b.jpg"},42]"""
        assertEquals(listOf("https://example.com/a.jpg", "https://example.com/b.jpg"),
            BiliCommentImageRepository { null }.pictureUrls(payload))
    }
}
