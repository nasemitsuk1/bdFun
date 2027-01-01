package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import com.aritxonly.bdfun.core.navigation.Route
import com.aritxonly.bdfun.navigation.createRouteIntent

/** 使用游客数据进入真实页面，覆盖 JVM 状态测试看不到的 CompositionLocal 装配顺序。 */
class PrivateChatLaunchRegression : Instrumentation() {
    private var suite: String? = null
    private var playbackBvid: String? = null
    private var material = "device"
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        playbackBvid = arguments?.getString("playbackBvid")?.takeIf { it.isNotBlank() }
        suite = arguments?.getString("suite")
        material = arguments?.getString("material") ?: "device"
        start()
    }

    override fun callActivityOnCreate(activity: Activity, icicle: Bundle?) {
        super.callActivityOnCreate(activity, icicle)
        if (suite in setOf("return-tail", "return-handoff") && activity is VideoActivity) {
            if (playbackBvid == null) activity.showReturnTestContent()
            activity.sampleOpeningFrames()
        }
    }

    override fun onStart() {
        if (suite == "live-launch") { verifyLiveLaunch(); return }
        if (suite == "feed-detail-panes") { verifyFeedDetailPanes(); return }
        if (suite == "auto-card-radius") { verifyAutoCardRadius(); return }
        if (suite in setOf("return-tail", "return-handoff")) {
            val cardMode = when (material) {
                "home-radius-timing" -> ReturnCard.HomeTwoColumn
                "home-adaptive-radius-timing" -> ReturnCard.HomeAdaptive
                "auto-radius-timing" -> ReturnCard.Automatic
                "explicit-radius-timing" -> ReturnCard.Explicit
                else -> ReturnCard.Square
            }
            verifyReturnTail(!material.startsWith("ordinary"), playbackBvid, material.endsWith("-timing"), cardMode, handoff = suite == "return-handoff")
            return
        }
        if (suite == "material-quality") { AdaptiveShellRegression(this, "device").verifyQualitySettings(); return }
        if (suite == "material-frames") { MaterialFrameProbe(this).run(material); return }
        if (suite == "home-segment") { AdaptiveShellRegression(this, "device").verifyPhoneHomeSegment(); return }
        if (suite == "search-clear") { verifySearchClear(); return }
        if (suite == "library-slide") { verifyLibrarySlide(); return }
        if (suite == "origin-switch") { AdaptiveShellRegression(this, "device").verifyOriginSwitch(); return }
        if (suite == "origin-chrome-press") { AdaptiveShellRegression(this, "device").verifyOriginChromePress(); return }
        if (suite == "music-search") { verifyMusicSearch(); return }
        if (suite == "mirror") { verifyMirrorOutput(); return }
        if (suite == "scroll-material") { AdaptiveShellRegression(this, "device").verifyScrollMaterial(); return }
        if (suite == "origin-pages") { AdaptiveShellRegression(this, "device").verifyOriginPages(); return }
        if (suite == "collections") { AdaptiveShellRegression(this, "device").verifyCollections(); return }
        if (suite == "action-menus") { AdaptiveShellRegression(this, "device").verifyActionMenus(); return }
        if (suite == "photo-viewer") { AdaptiveShellRegression(this, "device").verifyPhotoViewer(); return }
        if (suite == "motion-check") { verifyMotion(); return }
        if (suite == "comment-motion") { verifyCommentMotion(); return }
        if (suite == "dock-motion") { AdaptiveShellRegression(this, "device").verifyLiquidChrome(dockOnly = true); return }
        if (suite == "origin-liquid") { AdaptiveShellRegression(this, "device").verifyLiquidChrome(); return }
        if (suite == "adaptive-icons") { AdaptiveShellRegression(this, "device").captureIcons(); return }
        if (suite == "pane-distance") { MessageNavigationRegression(this).settingsDistance(); return }
        if (suite == "message-navigation") { MessageNavigationRegression(this).run(); return }
        if (suite in setOf("adaptive-shell", "adaptive-interactions", "settings-material")) {
            AdaptiveShellRegression(this, material).run(
                interactions = suite == "adaptive-interactions", settingsMaterial = suite == "settings-material",
            )
            return
        }
        val status = Bundle().apply {
            putString("id", "InstrumentationTestRunner")
            putInt("numtests", 1)
            putInt("current", 1)
            putString("class", this@PrivateChatLaunchRegression.javaClass.name)
            putString("test", "launchPrivateChatWithInjectedDependencies")
        }
        sendStatus(1, status)
        var activity: Activity? = null
        var error: Throwable? = null
        try {
            runOnMainSync { AppGraph.ensure(targetContext.applicationContext) }
            check(!AppGraph.api.isLoggedIn) { "请在游客测试实例运行，避免真实账号的已读回执" }
            val intent = createRouteIntent(targetContext, Route.PrivateChat(1, name = "私信启动回归"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity = startActivitySync(intent)
            waitForIdleSync()
            SystemClock.sleep(1500)
            waitForIdleSync()
            val target = checkNotNull(activity)
            runOnMainSync {
                check(target is PrivateChatActivity && !target.isFinishing && !target.isDestroyed) {
                    "私信页面没有保持打开"
                }
            }
            sendStatus(0, status)
        } catch (failure: Throwable) {
            error = failure
            status.putString("stack", failure.stackTraceToString())
            sendStatus(-2, status)
        } finally {
            activity?.let { target -> runOnMainSync { target.finish() } }
        }
        finish(if (error == null) Activity.RESULT_OK else Activity.RESULT_CANCELED,
            Bundle().apply { putString("stream", if (error == null) "\nOK (1 test)\n" else "\n${error.message}\n") })
    }
}
