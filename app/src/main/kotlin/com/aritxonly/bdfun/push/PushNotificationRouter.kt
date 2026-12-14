package com.aritxonly.bdfun.push

import android.app.Activity
import android.content.Intent
import android.net.Uri
import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.HistoryActivity
import com.aritxonly.bdfun.LibraryActivity
import com.aritxonly.bdfun.LiveRoomActivity
import com.aritxonly.bdfun.MessageActivity
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.navigation.createRouteIntent

/**
 * 统一解析推送点击 Intent 并路由至 bdFun 对应的多 Activity 页面或主壳 Tab。
 */
internal object PushNotificationRouter {
    fun handleIntent(
        activity: Activity,
        intent: Intent?,
        openVideoLink: (String) -> Boolean,
    ): Boolean {
        if (intent == null) return false
        val uri = intent.data
        val rawUrl = uri?.toString()?.trim().orEmpty()
        val pushTypeRaw = intent.getStringExtra(BdFunNotificationDispatcher.EXTRA_PUSH_TYPE)

        if (uri != null && handleUri(activity, uri, rawUrl, openVideoLink)) {
            return true
        }
        if (pushTypeRaw != null) {
            return handleFallbackType(activity, PushNotificationType.fromWireValue(pushTypeRaw))
        }
        return false
    }

    private fun handleUri(
        activity: Activity,
        uri: Uri,
        rawUrl: String,
        openVideoLink: (String) -> Boolean,
    ): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        val segments = uri.pathSegments.orEmpty()

        if (scheme == "bdfun" || scheme == "bilipai") {
            return handleShortcutUri(activity, host, segments)
        }
        if (scheme != "https" && scheme != "http" && scheme != "bilibili" && scheme != "bili") {
            return false
        }
        if (scheme == "bilibili" && host in setOf("dynamic", "message", "inbox", "history", "favorite") && segments.isEmpty()) {
            return handleShortcutUri(activity, host, segments)
        }

        if (host == "live.bilibili.com" || (scheme in setOf("bilibili", "bili") && host == "live")) {
            val roomId = segments.firstOrNull()?.toLongOrNull() ?: return false
            activity.startActivity(
                Intent(activity, LiveRoomActivity::class.java).putExtra(LiveRoomActivity.EXTRA_ROOM_ID, roomId),
            )
            return true
        }

        if (host == "space.bilibili.com" || (scheme in setOf("bilibili", "bili") && host == "space")) {
            val mid = segments.firstOrNull()?.toLongOrNull() ?: return false
            activity.startActivity(createRouteIntent(activity, Route.Space(mid = mid)))
            return true
        }

        val feedId = extractDynamicId(scheme, host, segments)
        if (feedId != null) {
            activity.startActivity(createRouteIntent(activity, Route.Feed(id = feedId)))
            return true
        }

        return openVideoLink(rawUrl)
    }

    private fun handleShortcutUri(activity: Activity, host: String, segments: List<String>): Boolean {
        when (host) {
            "dynamic" -> AppGraph.mainTabRequests.requestDynamics()
            "message", "inbox" -> activity.startActivity(Intent(activity, MessageActivity::class.java))
            "history" -> activity.startActivity(Intent(activity, HistoryActivity::class.java))
            "favorite" -> activity.startActivity(Intent(activity, LibraryActivity::class.java))
            "live" -> {
                val roomId = segments.firstOrNull()?.toLongOrNull()
                if (roomId != null) {
                    activity.startActivity(
                        Intent(activity, LiveRoomActivity::class.java).putExtra(LiveRoomActivity.EXTRA_ROOM_ID, roomId),
                    )
                } else {
                    AppGraph.mainTabRequests.requestHome()
                }
            }
            "video" -> {
                val id = segments.firstOrNull() ?: return false
                val route = if (id.startsWith("BV", ignoreCase = true)) {
                    Route.Video(bvid = id)
                } else {
                    val aid = id.removePrefix("av").toLongOrNull() ?: return false
                    Route.Video(bvid = "", aid = aid)
                }
                activity.startActivity(createRouteIntent(activity, route))
            }
            else -> return false
        }
        return true
    }

    private fun extractDynamicId(scheme: String, host: String, segments: List<String>): String? {
        if (host == "t.bilibili.com") {
            return segments.firstOrNull()?.takeIf { it.isNotBlank() }
        }
        if (host in setOf("www.bilibili.com", "bilibili.com", "m.bilibili.com") && segments.firstOrNull() == "opus") {
            return segments.getOrNull(1)?.takeIf { it.isNotBlank() }
        }
        if (scheme in setOf("bilibili", "bili") && host in setOf("opus", "following") && segments.firstOrNull() == "detail") {
            return segments.getOrNull(1)?.takeIf { it.isNotBlank() }
        }
        return null
    }

    private fun handleFallbackType(activity: Activity, type: PushNotificationType): Boolean {
        when (type) {
            PushNotificationType.DYNAMIC, PushNotificationType.TEST -> AppGraph.mainTabRequests.requestDynamics()
            PushNotificationType.MESSAGE -> activity.startActivity(Intent(activity, MessageActivity::class.java))
            PushNotificationType.VIDEO, PushNotificationType.LIVE -> AppGraph.mainTabRequests.requestHome()
        }
        return true
    }
}
