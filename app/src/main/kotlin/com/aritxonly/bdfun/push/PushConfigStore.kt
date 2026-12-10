package com.aritxonly.bdfun.push

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class PushDeliveryLogEntry(
    val timestampMs: Long,
    val source: String,
    val accepted: Boolean,
    val summary: String,
)

data class CustomPushConfig(
    val mode: PushChannelMode = PushChannelMode.DISABLED,
    val allowPlaintext: Boolean = false,
    val fcmToken: String = "",
    val fcmRelayUrl: String = "",
    val secretKeyBase64: String = "",
    val deliveryLogs: List<PushDeliveryLogEntry> = emptyList(),
)

object PushConfigStore {
    private const val PREFS_NAME = "custom_push_settings"
    private const val KEY_MODE = "mode"
    private const val KEY_ALLOW_PLAINTEXT = "allow_plaintext"
    private const val KEY_FCM_TOKEN = "fcm_token"
    private const val KEY_FCM_RELAY_URL = "fcm_relay_url"
    private const val KEY_WRAPPED_SECRET = "wrapped_secret"
    private const val KEY_RECENT_IDS = "recent_event_ids"
    private const val KEY_DELIVERY_LOGS = "delivery_logs"

    private const val MAX_RECENT_IDS = 50
    private const val MAX_DELIVERY_LOGS = 20

    private val lock = Any()
    private val stateFlow = MutableStateFlow(CustomPushConfig())
    @Volatile
    private var loadedFromPrefs = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun observeConfig(context: Context): Flow<CustomPushConfig> {
        ensureLoaded(context)
        return stateFlow.asStateFlow()
    }

    fun getConfig(context: Context): CustomPushConfig = ensureLoaded(context)

    fun ensureInitialized(context: Context): CustomPushConfig = synchronized(lock) {
        val sp = prefs(context)
        val currentSecret = sp.getString(KEY_WRAPPED_SECRET, null)?.let(PushKeyProtector::unwrap)
        if (currentSecret == null || !PushCrypto.isValidKeyBase64(currentSecret)) {
            sp.edit().putString(KEY_WRAPPED_SECRET, PushKeyProtector.wrap(PushCrypto.generateKeyBase64())).apply()
        }
        reloadLocked(sp)
    }

    fun setMode(context: Context, mode: PushChannelMode) = updatePrefs(context) {
        putString(KEY_MODE, mode.wireValue)
    }

    fun setAllowPlaintext(context: Context, allow: Boolean) = updatePrefs(context) {
        putBoolean(KEY_ALLOW_PLAINTEXT, allow)
    }

    fun setFcmToken(context: Context, token: String) = updatePrefs(context) {
        putString(KEY_FCM_TOKEN, token.trim())
    }

    fun setFcmRelayUrl(context: Context, relayUrl: String) = updatePrefs(context) {
        putString(KEY_FCM_RELAY_URL, relayUrl.trim())
    }

    fun rotateSecretKey(context: Context): String = synchronized(lock) {
        val newKey = PushCrypto.generateKeyBase64()
        val sp = prefs(context)
        sp.edit()
            .putString(KEY_WRAPPED_SECRET, PushKeyProtector.wrap(newKey))
            .putString(KEY_RECENT_IDS, "[]")
            .apply()
        reloadLocked(sp)
        newKey
    }

    fun importConfig(context: Context, imported: ImportedPushConfig) = updatePrefs(context) {
        imported.secretKeyBase64?.let { key ->
            putString(KEY_WRAPPED_SECRET, PushKeyProtector.wrap(key))
            putString(KEY_RECENT_IDS, "[]")
        }
        imported.fcmRelayUrl?.let { relay ->
            putString(KEY_FCM_RELAY_URL, relay)
        }
    }

    fun isDuplicateAndRecord(context: Context, eventId: String): Boolean = synchronized(lock) {
        val sp = prefs(context)
        val ids = decodeStringList(sp.getString(KEY_RECENT_IDS, null)).toMutableList()
        if (eventId in ids) return true
        ids.add(eventId)
        while (ids.size > MAX_RECENT_IDS) ids.removeAt(0)
        sp.edit().putString(KEY_RECENT_IDS, JSONArray(ids).toString()).apply()
        false
    }

    fun appendLog(
        context: Context,
        source: PushIngressSource,
        accepted: Boolean,
        summary: String,
    ) = synchronized(lock) {
        val sp = prefs(context)
        val entry = PushDeliveryLogEntry(
            timestampMs = System.currentTimeMillis(),
            source = source.label,
            accepted = accepted,
            summary = summary.take(160),
        )
        val list = decodeLogs(sp.getString(KEY_DELIVERY_LOGS, null)).toMutableList()
        list.add(0, entry)
        while (list.size > MAX_DELIVERY_LOGS) list.removeAt(list.lastIndex)
        sp.edit().putString(KEY_DELIVERY_LOGS, encodeLogs(list)).apply()
        reloadLocked(sp)
    }

    fun clearLogs(context: Context) = updatePrefs(context) {
        putString(KEY_DELIVERY_LOGS, "[]")
    }

    fun exportServerConfigJson(config: CustomPushConfig): String = JSONObject().apply {
        put("v", PushCrypto.PUSH_PROTOCOL_VERSION)
        put("mode", config.mode.wireValue)
        put("cipher", PushCrypto.PUSH_CIPHER_ALGORITHM_ID)
        put("aad", String(PushCrypto.DEFAULT_AAD, Charsets.UTF_8))
        put("secretKey", config.secretKeyBase64)
        if (config.mode == PushChannelMode.FCM_RELAY) {
            put("fcmToken", config.fcmToken)
            if (config.fcmRelayUrl.isNotBlank()) {
                put("relayUrl", config.fcmRelayUrl)
            }
        }
    }.toString(2)

    private fun ensureLoaded(context: Context): CustomPushConfig {
        if (loadedFromPrefs) return stateFlow.value
        return synchronized(lock) {
            if (loadedFromPrefs) stateFlow.value else reloadLocked(prefs(context))
        }
    }

    private inline fun updatePrefs(context: Context, block: SharedPreferences.Editor.() -> Unit) {
        synchronized(lock) {
            val sp = prefs(context)
            sp.edit().apply(block).apply()
            reloadLocked(sp)
        }
    }

    private fun reloadLocked(sp: SharedPreferences): CustomPushConfig {
        val config = CustomPushConfig(
            mode = PushChannelMode.fromWireValue(sp.getString(KEY_MODE, null)),
            allowPlaintext = sp.getBoolean(KEY_ALLOW_PLAINTEXT, false),
            fcmToken = sp.getString(KEY_FCM_TOKEN, "").orEmpty(),
            fcmRelayUrl = sp.getString(KEY_FCM_RELAY_URL, "").orEmpty(),
            secretKeyBase64 = sp.getString(KEY_WRAPPED_SECRET, null)?.let(PushKeyProtector::unwrap).orEmpty(),
            deliveryLogs = decodeLogs(sp.getString(KEY_DELIVERY_LOGS, null)),
        )
        loadedFromPrefs = true
        stateFlow.value = config
        return config
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    array.optString(i).takeIf { it.isNotEmpty() }?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeLogs(raw: String?): List<PushDeliveryLogEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(PushDeliveryLogEntry(obj.optLong("t", 0L), obj.optString("s", ""), obj.optBoolean("ok", false), obj.optString("m", "")))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeLogs(logs: List<PushDeliveryLogEntry>): String = JSONArray().apply {
        for (entry in logs) {
            put(JSONObject().apply {
                put("t", entry.timestampMs)
                put("s", entry.source)
                put("ok", entry.accepted)
                put("m", entry.summary)
            })
        }
    }.toString()
}
