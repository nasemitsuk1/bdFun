package com.aritxonly.bdfun

internal fun VideoActivity.requestPlaybackNotificationPermission() {
    if (android.os.Build.VERSION.SDK_INT >= 33 && !AppGraph.settings.notifAsked) {
        val granted = checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) {
            AppGraph.settings.notifAsked = true
            runCatching {
                requestPermissions(
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    1001,
                )
            }
        }
    }
}
