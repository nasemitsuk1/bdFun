package com.aritxonly.bdfun

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock

/** 直播输入框与视频评论共用编辑器，启动时不能依赖视频页面的 CompositionLocal。 */
internal fun PrivateChatLaunchRegression.verifyLiveLaunch() {
    val status = Bundle().apply {
        putString("id", "InstrumentationTestRunner")
        putInt("numtests", 1)
        putInt("current", 1)
        putString("class", "LiveLaunchRegression")
        putString("test", "launchLiveRoomWithoutVideoPageState")
    }
    sendStatus(1, status)
    var activity: Activity? = null
    var error: Throwable? = null
    try {
        val intent = Intent(targetContext, LiveRoomActivity::class.java)
            .putExtra(LiveRoomActivity.EXTRA_ROOM_ID, 0L)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = startActivitySync(intent)
        waitForIdleSync()
        SystemClock.sleep(1500)
        waitForIdleSync()
        val target = checkNotNull(activity)
        runOnMainSync {
            check(target is LiveRoomActivity && !target.isFinishing && !target.isDestroyed) {
                "直播页面没有保持打开"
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
