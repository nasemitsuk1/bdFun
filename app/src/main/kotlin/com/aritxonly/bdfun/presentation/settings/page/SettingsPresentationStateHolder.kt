package com.aritxonly.bdfun.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

internal class SettingsFontScalePresentationStateHolder(value: Float) {
    var value by mutableFloatStateOf(value)
}
