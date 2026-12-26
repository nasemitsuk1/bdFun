# 预览 APP 说明（reference / preview-app）

> 预览工程与 APK 已从仓库移除；本文档保留作实现说明与限制记录。参考实现见本目录及同级 `reference/` 文件。

## 1. 它是什么

`RotAnimPreview` 是一个**纯粹的视觉验证器**，不是可直接并入生产 APP 的过渡组件。它用模拟的“旧/新界面”图层和 `RotationMath.kt` 的公式，按 HyperOS 4.0.8 提取出的运动数据逐帧渲染，让用户肉眼检查复刻的轨迹/时序是否正确。

- 包名：`com.aritxonly.rotanim.preview`
- 最低系统：Android 8.0（API 26）；compile/target 37（本机 SDK 37.2）
- 语言：Kotlin；仅使用 Android framework API（无 AndroidX/Compose 依赖）
- 构建：AGP 9.5.3、Gradle 9.7.1、JDK 21
- APK 与完整工程：已从仓库移除（历史产物）；参考实现保留在 `reference/`。

## 2. 已实现的观察功能

| 控件 | 作用 |
|---|---|
| 类型 chips | 1 `topVideo` / 2 `centerTopVideo` / 3 `centerVideo` / 4 `center` / 5 `ui` / 180° 翻转（两行全部可见） |
| 方向 chips | 0→1、0→3、1→0、3→0、0→2·180° |
| 播放按钮 | 暂停 / 继续 / 重播 |
| 速度 | 1× → 0.5× → 0.25× 循环 |
| 循环 | 自动播放并循环；每次结束后停 650ms 再重播 |
| 时间轴 | 0..1000 拖动；拖动自动暂停，显示当前 ms 与百分比 |
| 数据 | 显示当前 spring 值、t/总时长、exit/enter 的旋转角、位移、缩放、裁剪、alpha；180° 显示角度/缩放/alpha |
| 底部参数卡 | 提取到的关键参数摘要 |

选择类型/方向会自动从 0 开始播放；窗口固定竖屏（`android:screenOrientation="portrait"`），画布按**旋转后的逻辑坐标系**显示（0→1 时帧为横屏 2656×1220，1→0 时帧为竖屏 1220×2656）。

## 3. 结构

```text
app/src/main/java/com/aritxonly/rotanim/preview/
├── MainActivity.kt           UI、播放循环、拖动/速度/循环/数据面板
├── RotationPreviewView.kt   场景重建、旧帧摆放、双层 Canvas 合成、180° 渲染、视口 fit
├── RotationMath.kt           纯 Kotlin 90° 几何（逐句对照反编译）
├── SpringInterpolator.kt     纯 Kotlin MIUI SpringInterpolator
└── MockContent.kt            画旧竖屏/旧横屏/新竖屏/新横屏的模拟页面
app/src/test/java/.../RotationMathTest.kt   168 组黄金几何 + 弹簧采样的 JUnit 测试
```

- 旧图：`MockArtwork` 生成旧竖屏/旧横屏位图；`rebuildScene()` 用 `snapshotChildMatrix()` 把它放进新逻辑帧（父帧）得到 `oldFrameBitmap`。
- 新图：使用对应方向的新竖屏/新横屏位图。
- 90° 每帧：`RotationLayerMath(TYPE_APP)` 与 `(TYPE_BACKGROUND)` 各算一次 `LayerFrame`；enter 先用 `T·R·S` 画，exit 再 `postConcat(forwardInitMatrix)` + alpha 画在上层。
- 180° 每帧：按 `03 §2.3` 的闭式公式绕中心旋转/缩放/渐隐。
- `View` 只按可用空间把帧等比缩放 fit 到预览卡片；卡片高度 260dp（90°）或 378dp（180°）。

## 4. 黄金测试

> 预览工程已从仓库移除，以下命令仅在本地重建预览工程后适用。

```powershell
$env:JAVA_HOME='D:\work\.toolchain\jdk\jdk-21.0.13.0.2+1'
$env:ANDROID_HOME='D:\work\.toolchain\android-sdk'
cd <本地重建的 rotanim-preview 目录>
.\gradlew.bat :app:testDebugUnitTest --no-daemon
```

期望：`BUILD SUCCESSFUL`；2 个测试方法、所有断言通过。测试固定 168 个几何 case，覆盖 8 个 90° 方向、5 种类型、2 种图层类型、3 个进度。

构建 APK：

```powershell
.\gradlew.bat :app:assembleDebug --no-daemon
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

安装到 MuMu（示例端口 7555）：

```powershell
adb connect 127.0.0.1:7555
adb -s 127.0.0.1:7555 install -r app\build\outputs\apk\debug\app-debug.apk
adb -s 127.0.0.1:7555 shell am start -n com.aritxonly.rotanim.preview/.MainActivity
```

## 5. 已知限制（对比生产需求）

- `MockArtwork.kt` 是模拟界面，不抓真实截图、不播放真实视频；
- stage 固定 1220×2656（目标机型）；状态栏高度从系统资源读取；
- UI 没有打开 `setStartRedBounds`、letterboxed、圆角数组、Luma/back color、AOSP 兜底/legacy 90° 的入口；
- 180° 只提供 0→2（代码本身对任意 start/end 可用，但 UI 未接）；
- 预览的时长固定为 485ms/237ms/500ms，**没有乘系统 animator scale / 无障碍设置**（为稳定观察；生产实现必须处理，见 `04 §6`）；
- 在 MuMu（Android 15）上验证过；Xiaomi 17 真机（Android 17）需重新安装/观感验收；
- 预览工程的启动会在 `onCreate` 首次构建位图，MuMu 上首帧可能略慢；不是生产启动性能样板。

## 6. 接手后建议

- 把 **纯数学**（`RotationMath.kt`、`SpringInterpolator.kt`、`RotationMathTest.kt`）迁到 bdFun 的合适模块（按 bdFun AGENTS.md 的“纯逻辑必须有 JVM 测试”规则）；
- 把 `RotationPreviewView` 当成“如何摆放旧帧/如何合成两层”的参考，不要照搬它的 `MockArtwork`/固定 stage；
- 根据 `04` 与用户确认双快照还是实时层方案，再实现生产版 `RotationTransitionOverlay`；
- 真机验收前，不要向用户声称“功耗与原生横屏一致”。
