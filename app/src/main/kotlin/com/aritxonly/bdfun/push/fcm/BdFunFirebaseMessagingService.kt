package com.aritxonly.bdfun.push.fcm

import android.util.Log
import com.aritxonly.bdfun.push.FirebaseRuntime
import com.aritxonly.bdfun.push.PushConfigStore
import com.aritxonly.bdfun.push.PushCrypto
import com.aritxonly.bdfun.push.PushIngressRouter
import com.aritxonly.bdfun.push.PushIngressSource
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

class BdFunFirebaseMessagingService : FirebaseMessagingService() {

    override fun onCreate() {
        FirebaseRuntime.ensureInitialized(this)
        super.onCreate()
    }

    override fun onNewToken(token: String) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) return
        PushConfigStore.setFcmToken(applicationContext, trimmed)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val rawBytes = extractRawPayloadBytes(message.data) ?: return
        val appContext = applicationContext
        val outcome = runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(SERVICE_TIMEOUT_MS) {
                PushIngressRouter.handleIncoming(
                    context = appContext,
                    source = PushIngressSource.FCM,
                    rawBytes = rawBytes,
                )
            }
        }
        if (outcome == null) Log.w(TAG, "Timed out processing an FCM message")
    }

    companion object {
        private const val TAG = "BdFunFcmService"
        private const val SERVICE_TIMEOUT_MS = 15_000L

        internal fun extractRawPayloadBytes(data: Map<String, String>): ByteArray? {
            if (data.isEmpty()) return null
            val directPayload = data["payload"]?.trim()
            if (!directPayload.isNullOrEmpty()) {
                return directPayload.toByteArray(Charsets.UTF_8)
            }
            val json = JSONObject().apply {
                for ((key, value) in data) {
                    when (key) {
                        "v" -> put(key, value.toIntOrNull() ?: PushCrypto.PUSH_PROTOCOL_VERSION)
                        "ts" -> put(key, value.toLongOrNull() ?: 0L)
                        else -> put(key, value)
                    }
                }
            }
            return json.toString().toByteArray(Charsets.UTF_8)
        }
    }
}
