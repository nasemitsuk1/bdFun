package com.aritxonly.bdfun.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushCryptoAndPayloadTest {
    @Test
    fun encryptAndDecryptRoundTripWorksWithBilipaiAad() {
        val key = PushCrypto.generateKeyBase64()
        assertTrue(PushCrypto.isValidKeyBase64(key))
        val now = 1_750_000_000L
        val payload = PushPayload(
            id = "evt_1001",
            type = PushNotificationType.VIDEO,
            title = "新投稿测试",
            body = "UP主发布了新视频",
            url = "https://www.bilibili.com/video/BV1xx411c7mD",
            cover = "https://i0.hdslb.com/bfs/archive/test.jpg",
            timestampSeconds = now,
        )
        val rawPlain = PushPayloadParser.encodePlaintextJson(payload).toByteArray(Charsets.UTF_8)
        val envelope = PushCrypto.encrypt(rawPlain, key)
        val wireBytes = PushPayloadParser.encodeEncryptedEnvelopeJson(envelope).toByteArray(Charsets.UTF_8)

        val decoded = PushPayloadParser.parse(
            rawBytes = wireBytes,
            secretKeyBase64 = key,
            allowPlaintext = false,
            nowEpochSeconds = now + 30,
        )
        assertTrue(decoded is PushDecodeResult.Success)
        val success = decoded as PushDecodeResult.Success
        assertTrue(success.wasEncrypted)
        assertEquals("evt_1001", success.payload.id)
        assertEquals(PushNotificationType.VIDEO, success.payload.type)
        assertEquals("https://www.bilibili.com/video/BV1xx411c7mD", success.payload.url)
        assertEquals("https://i0.hdslb.com/bfs/archive/test.jpg", success.payload.cover)
    }

    @Test
    fun rejectsPlaintextWhenDisabledAndStripsUnsafeUrls() {
        val key = PushCrypto.generateKeyBase64()
        val now = 1_750_000_000L
        val plainJson = """{"v":1,"id":"p1","type":"dynamic","title":"测试","body":"内容","url":"https://evil.example.com/a","cover":"http://i0.hdslb.com/a.jpg","ts":$now}"""
            .toByteArray(Charsets.UTF_8)

        val rejected = PushPayloadParser.parse(plainJson, key, allowPlaintext = false, nowEpochSeconds = now)
        assertTrue(rejected is PushDecodeResult.Rejected)
        assertEquals("plaintext_rejected", (rejected as PushDecodeResult.Rejected).reason)

        val accepted = PushPayloadParser.parse(plainJson, key, allowPlaintext = true, nowEpochSeconds = now)
        assertTrue(accepted is PushDecodeResult.Success)
        val success = accepted as PushDecodeResult.Success
        assertNull(success.payload.url)
        assertNull(success.payload.cover)
        assertTrue(success.strippedUnsafeUrl)
        assertTrue(success.strippedUnsafeImage)
    }

    @Test
    fun parsesImportedRelayConfig() {
        val key = PushCrypto.generateKeyBase64()
        val json = """{"v":1,"mode":"fcm_relay","cipher":"aes-256-gcm","secretKey":"$key","relayUrl":"https://push.nasemitsuki.dpdns.org"}"""
        val result = PushConfigTransfer.parseImportedPayload(json)
        assertTrue(result is PushConfigImportResult.Success)
        val ok = result as PushConfigImportResult.Success
        assertEquals(key, ok.config.secretKeyBase64)
        assertEquals("https://push.nasemitsuki.dpdns.org", ok.config.fcmRelayUrl)
        assertEquals(PushChannelMode.FCM_RELAY, ok.config.suggestedMode)
    }

    @Test
    fun normalizesLegacyBilipaiBrandInTitleAndBodyToBilibili() {
        val key = PushCrypto.generateKeyBase64()
        val now = 1_750_000_000L
        val plainJson = """{"v":1,"id":"p2","type":"message","title":"BiliPai 推送通知","body":"点击打开 bilipai 查看回复、点赞或私信详情","url":"bdfun://inbox","ts":$now}"""
            .toByteArray(Charsets.UTF_8)

        val decoded = PushPayloadParser.parse(plainJson, key, allowPlaintext = true, nowEpochSeconds = now)
        assertTrue(decoded is PushDecodeResult.Success)
        val success = decoded as PushDecodeResult.Success
        assertEquals("bilibili 推送通知", success.payload.title)
        assertEquals("点击打开 bilibili 查看回复、点赞或私信详情", success.payload.body)
        assertEquals("bdfun://inbox", success.payload.url)
    }
}
