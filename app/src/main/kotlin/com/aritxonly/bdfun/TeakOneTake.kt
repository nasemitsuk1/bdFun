package com.aritxonly.bdfun

import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Rect
import android.util.Log
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.data.VideoItem
import com.aritxonly.bdfun.feature.video.application.VideoBrowsingState
import com.aritxonly.bdfun.navigation.createRouteIntent

/** 统一使用应用内 ScaleUpDown 203，缺少有效锚点时走原页面路由。 */
object TeakOneTake {

    private const val TAG = "TeakOneTake"

    /** release 仅保留转场路径诊断，避免把窗口策略问题误判为路由问题。 */
    private fun trace(message: String) {
        Log.i(TAG, message)
        com.aritxonly.bdfun.data.LogCollector.record(TAG, message)
    }

    /** 起点使用卡片在屏幕坐标系中的矩形及圆角；没有起点时交给普通跳转。 */
    @JvmStatic
    fun openVideo(
        context: Context,
        video: VideoItem,
        anchor: Rect?,
        radiusPx: Float,
        foregroundColor: Int = 0,
        fallback: () -> Unit,
    ) {
        openWith(context, anchor, radiusPx, foregroundColor, fallback) { activity ->
            val snapshot = video.withKnownVideoDimension()
            createRouteIntent(activity, Route.Video(snapshot.bvid, snapshot.aid, snapshot, fromVideoPage = activity is VideoActivity,
                seekMs = if (snapshot.extras.startPositionIsExplicit) snapshot.startPositionMs.coerceAtLeast(1L) else 0L,
                epId = snapshot.recommendationEpisodeId))
        }
    }

    internal fun openBrowsingVideo(
        activity: VideoActivity,
        anchor: Rect?,
        radiusPx: Float,
        snapshot: VideoBrowsingState,
        useNativeReturn: Boolean = false,
        foregroundColor: Int = activity.oneTakeWindowBackgroundColor(),
        fallback: () -> Unit,
    ) {
        openWith(activity, anchor, radiusPx, foregroundColor, fallback,
            onLaunched = activity::finishBrowsingReplacement,
            nativeReturnIntent = if (useNativeReturn && snapshot.current?.returnAnchor != null) {
                { intent -> Intent(intent).apply {
                    VideoBrowsingHandoff.attach(this, snapshot, activity)
                } }
            } else null,
        ) { source ->
            Intent(source, VideoActivity::class.java).apply {
                source.intent?.extras?.let { putExtras(it) }
                VideoBrowsingHandoff.attach(this, snapshot)
            }
        }
    }

    /** 动态详情也使用同一套卡片转场；起点是整张动态卡片。 */
    @JvmStatic
    fun openFeed(
        context: Context,
        dynamic: com.aritxonly.bdfun.data.FeedItem,
        anchor: Rect?,
        radiusPx: Float,
        foregroundColor: Int = 0,
        fallback: () -> Unit,
    ) {
        openWith(context, anchor, radiusPx, foregroundColor, fallback) { activity ->
            createRouteIntent(activity, Route.Feed(dynamic.id, dynamic))
        }
    }

    internal fun openWith(
        context: Context,
        anchor: Rect?,
        radiusPx: Float,
        foregroundColor: Int,
        fallback: () -> Unit,
        onLaunched: () -> Unit = {},
        nativeReturnIntent: ((Intent) -> Intent)? = null,
        intentFor: (Activity) -> Intent,
    ) {
        val activity = findActivity(context)
        if (activity == null) {
            fail("拿不到 Activity（${context.javaClass.simpleName}）", fallback)
            return
        }
        val decor = activity.window?.decorView
        if (decor == null || decor.width <= 0 || decor.height <= 0) {
            fail("拿不到窗口", fallback)
            return
        }
        if (anchor == null || anchor.width() <= 0 || anchor.height() <= 0) {
            fail("卡片位置还没算出来", fallback)
            return
        }
        if (!AppGraph.settings.animationsEnabled || !android.animation.ValueAnimator.areAnimatorsEnabled()) {
            fallback()
            return
        }
        val bounds = Rect(anchor)
        XiaomiTransition.capture(activity, bounds, radiusPx, foregroundColor) { frame ->
            if (activity.isDestroyed || activity.isFinishing) return@capture
            if (frame == null) {
                fallback()
                return@capture
            }
            val intent = intentFor(activity)
            val prepared = nativeReturnIntent?.invoke(intent) ?: intent
            XiaomiTransition.attach(prepared, frame)
            try {
                activity.startActivity(prepared, ActivityOptions.makeCustomAnimation(activity, 0, 0).toBundle())
                if (nativeReturnIntent == null) onLaunched()
            } catch (error: ActivityNotFoundException) {
                fail("无法启动转场页面", fallback)
            }
        }
    }

    /** 任何一个环节不满足就退回普通跳转（只在日志里留一行原因）。 */
    private fun fail(reason: String, fallback: () -> Unit) {
        trace( "path=plain reason=$reason")
        Log.w(TAG, "退回普通跳转：$reason")
        fallback()
    }

    /** Compose 里拿到的 Context 常常被包装过，要一层层剥到底。 */
    internal fun findActivity(context: Context): Activity? {
        var c: Context? = context
        while (c != null) {
            if (c is Activity) return c
            c = (c as? ContextWrapper)?.baseContext
        }
        return null
    }
}
