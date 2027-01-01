package com.aritxonly.bdfun.di

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.aritxonly.bdfun.core.domain.LauncherIconModes
import com.aritxonly.bdfun.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.system.exitProcess

private val launcherAliases = listOf(
    LauncherIconModes.PINK to "com.aritxonly.bdfun.TermsActivity",
    LauncherIconModes.BLUE to "com.aritxonly.bdfun.LauncherBlue",
    LauncherIconModes.ORANGE to "com.aritxonly.bdfun.LauncherOrange",
    LauncherIconModes.GREEN to "com.aritxonly.bdfun.LauncherGreen",
    LauncherIconModes.DYNAMIC to "com.aritxonly.bdfun.LauncherSystem",
    LauncherIconModes.LEGACY to "com.aritxonly.bdfun.LauncherLegacy",
)

/** 默认粉色使用继承应用图标的真实入口，其他模式使用别名。 */
internal fun launcherAliasName(mode: String): String? =
    launcherAliases.firstOrNull { it.first == LauncherIconModes.normalize(mode) }?.second

/** 与 Preferences 的显式启用状态一致；DEFAULT 回退到清单声明。 */
internal fun launcherComponentEnabled(
    pm: PackageManager, component: ComponentName, manifestEnabled: Boolean,
): Boolean = when (pm.getComponentEnabledSetting(component)) {
    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> manifestEnabled
    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
    else -> false
}

// 换图标后退出进程，让桌面立即重新读取入口；启动时也同步一次以清理升级遗留状态。
internal fun CoroutineScope.observeLauncherIcon(context: Context, settings: SettingsStore) = launch(Dispatchers.Main.immediate) {
    val appContext = context.applicationContext
    var current = settings.repository.appearance.launcherIconMode
    launch(Dispatchers.IO) { syncLauncherIcon(appContext, current) }
    settings.state.collect {
        val next = settings.repository.appearance.launcherIconMode
        if (next == current) return@collect
        current = next
        withContext(Dispatchers.IO) { syncLauncherIcon(appContext, next) }
        // 给设置写入留出落盘时间，再结束进程让桌面重新加载图标。
        delay(250)
        exitProcess(0)
    }
}

private fun syncLauncherIcon(context: Context, mode: String) {
    val selected = LauncherIconModes.normalize(mode)
    val pm = context.packageManager
    // 清单相对类名按 namespace 展开，安装包名可能带 .debug 后缀或由 -Ppkg 改写。
    // 保留旧粉色别名以便升级时能启动，再与真实入口一次性切换，避免重复图标。
    val entries = launcherAliases + ("" to "com.aritxonly.bdfun.LauncherPink")
    try {
        val changes = entries.mapNotNull { (entryMode, className) ->
            val component = ComponentName(context, className)
            val desired = when {
                selected == LauncherIconModes.PINK -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                entryMode == selected -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                entryMode == LauncherIconModes.PINK -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                else -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            if (pm.getComponentEnabledSetting(component) == desired) null
            else PackageManager.ComponentEnabledSetting(component, desired, PackageManager.DONT_KILL_APP)
        }
        if (changes.isNotEmpty()) pm.setComponentEnabledSettings(changes)
    } catch (error: SecurityException) {
        Log.w("LauncherIcon", "系统拒绝切换桌面图标", error)
    } catch (error: IllegalArgumentException) {
        Log.w("LauncherIcon", "无法切换桌面入口", error)
    }
}
