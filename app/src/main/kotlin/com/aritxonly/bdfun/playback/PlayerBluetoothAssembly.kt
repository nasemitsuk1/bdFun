package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable

@Composable
internal fun rememberPlayerBluetoothLatency(): Int {
    val settings = LocalVideoPageState.current.settings
    if (!settings.bluetoothLatencyEnabled) return 0
    return if (rememberBluetoothAudioConnected()) settings.bluetoothLatencyMs else 0
}
