package com.aritxonly.bdfun.push

enum class PushChannelMode(val wireValue: String) {
    DISABLED("disabled"),
    FCM_RELAY("fcm_relay");

    companion object {
        fun fromWireValue(raw: String?): PushChannelMode =
            entries.firstOrNull { it.wireValue == raw } ?: DISABLED
    }
}

enum class PushIngressSource(val label: String) {
    FCM("FCM"),
    LOCAL_TEST("本地测试"),
}
