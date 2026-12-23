# RotAnimPreview（预览 APP 源码副本）

本目录是 `D:\work\bdFun\tools\rotanim-preview` 的可编译副本（去掉了 `build/`、`.gradle/` 与本机 `local.properties`）。

## 构建

需要 JDK 21、Android SDK（platform 37.2、build-tools 37.0.0 可用）。首次构建需要网络解析 AGP 9.5.3 / Kotlin 依赖；本机已有缓存后可用 `--offline`。

```powershell
$env:JAVA_HOME='D:\work\.toolchain\jdk\jdk-21.0.13.0.2+1'
$env:ANDROID_HOME='D:\work\.toolchain\android-sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
# 如不在本机，创建 local.properties：sdk.dir=D\:\\path\\to\\android-sdk
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`。已经构建、安装到 MuMu 验证过的 APK 在上级目录 `../apk/RotAnimPreview-debug.apk`。

源码说明与限制见 `../reference/preview-app-notes.md`。
