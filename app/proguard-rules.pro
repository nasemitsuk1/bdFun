# 原生迁移保留 ProGuard 默认规则

-keep class top.yukonga.miuix.** { *; }
-keep class com.kyant.** { *; }
-keep class com.aritxonly.deadliner.** { *; }
-dontwarn org.json.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn coil.**
-dontwarn androidx.media3.**

# ColorOS supplies this compile-only SDK on supported devices.
-dontwarn com.oplus.animation.**

# FCM 自建推送组件与服务保留规则（防止 R8 fullMode 误裁剪）
-keep class com.aritxonly.bdfun.push.** { *; }
