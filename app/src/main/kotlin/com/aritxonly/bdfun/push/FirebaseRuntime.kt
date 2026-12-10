package com.aritxonly.bdfun.push

import android.content.Context
import com.google.firebase.FirebaseApp

/**
 * 延迟按需初始化 FirebaseApp。
 *
 * `FirebaseInitProvider` 已从 Manifest 移除，避免冷启动首帧前抢跑加载 Firebase / GMS；
 * 仅在 FCM 推送路径或设置页需要时再初始化，无 `google-services.json` 时安全返回 false。
 */
internal object FirebaseRuntime {
    private val initLock = Any()

    fun isInitialized(context: Context): Boolean = runCatching {
        FirebaseApp.getApps(context.applicationContext).isNotEmpty()
    }.getOrDefault(false)

    fun ensureInitialized(context: Context): Boolean {
        val appContext = context.applicationContext
        if (isInitialized(appContext)) return true
        return synchronized(initLock) {
            if (isInitialized(appContext)) return true
            runCatching {
                FirebaseApp.initializeApp(appContext) != null
            }.getOrDefault(false)
        }
    }
}
