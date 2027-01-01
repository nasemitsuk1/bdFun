package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SettingsPreferences

/** 三档为渲染入口。旧版关闭模糊时可以保留折射偏好，重新开启后仍恢复原选择。 */
internal class MaterialSettingsStateHolder(
    private val prefs: SettingsPreferences,
    values: SettingsValuesStateHolder,
) {
    private val quality = values.cell("materialQualityState", prefs.getInt("material_quality", 1).coerceIn(0, 2))
    private val blur = values.cell("blurState", prefs.getBoolean("blur", true))
    private val refraction = values.cell("refractionState", prefs.getBoolean("refraction", true))

    var materialQuality: Int
        get() = quality.value
        set(value) {
            val level = value.coerceIn(0, 2)
            update(level != 0, level == 2)
        }

    var blurEnabled: Boolean
        get() = blur.value
        set(value) = update(value, refraction.value)

    var refractionEnabled: Boolean
        get() = refraction.value
        set(value) = update(blur.value, value)

    private fun update(enabled: Boolean, refract: Boolean) {
        val level = materialLevel(enabled, refract)
        if (blur.value != enabled) blur.value = enabled
        if (refraction.value != refract) refraction.value = refract
        if (quality.value != level) quality.value = level
        prefs.edit().putInt("material_quality", level)
            .putBoolean("blur", enabled)
            .putBoolean("refraction", refract)
            .putBoolean("blur_pending", false).apply()
    }
}

internal fun materialLevel(enabled: Boolean, refract: Boolean): Int = when {
    !enabled -> 0
    refract -> 2
    else -> 1
}
