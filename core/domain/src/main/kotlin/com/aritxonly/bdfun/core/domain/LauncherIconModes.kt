package com.aritxonly.bdfun.core.domain

/** 桌面图标模式；与色彩风格一一对应，默认 AC 粉。 */
object LauncherIconModes {
    const val PINK = "pink"
    const val BLUE = "blue"
    const val ORANGE = "orange"
    const val GREEN = "green"
    const val DYNAMIC = "dynamic"
    const val LEGACY = "legacy"
    val all = listOf(PINK, BLUE, ORANGE, GREEN, DYNAMIC, LEGACY)

    fun normalize(value: String?): String = value?.takeIf { it in all } ?: PINK
}
