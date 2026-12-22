package com.aritxonly.bdfun.ui


internal class VideoActionHaptics(
    private val context: android.content.Context,
    private val enabled: Boolean = true,
) {
    private fun defaultVibrator(): android.os.Vibrator? {
        if (!enabled) return null
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE)
                as? android.os.VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        }
        return vibrator?.takeIf { it.hasVibrator() }
    }
    fun pulseVibrate(amplitude: Int) = vibrate(16L, amplitude)

    fun strongVibrate() = vibrate(100L, 255)

    private fun vibrate(duration: Long, amplitude: Int) {
        val vibrator = defaultVibrator() ?: return
        runCatching {
            vibrator.vibrate(android.os.VibrationEffect.createOneShot(duration, amplitude))
        }
    }
}
