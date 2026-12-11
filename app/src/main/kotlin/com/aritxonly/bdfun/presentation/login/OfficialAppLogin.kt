package com.aritxonly.bdfun.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

internal fun openOfficialAppLogin(context: Context, uri: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addCategory(Intent.CATEGORY_BROWSABLE))
    } catch (_: ActivityNotFoundException) {
        context.showToast("未找到哔哩哔哩 App，请先安装或使用二维码登录")
    } catch (_: SecurityException) {
        context.showToast("无法打开哔哩哔哩 App，请使用二维码登录")
    }
}
