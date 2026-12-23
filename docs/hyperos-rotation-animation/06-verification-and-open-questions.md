# 06 · 验证记录、反编译修正与未决问题

本文是交接时的“事实边界”：哪些是实测/固件直接证据，哪些是推断，哪些还没做。接手 AI 不要跳过这一篇。

---

## 1. 已完成并验证的事项

### 1.1 提取设备信息

| 项 | 值 |
|---|---|
| 机型 / 市场名 | 25113PN0EC / Xiaomi 17 |
| 代号 | `pudding` |
| Android | 17（SDK 37） |
| 系统 | HyperOS 4.0.8.0.XPCCNXM（OS4.0），build `CP2A.260605.016` |
| 显示 | 1220×2656，520dpi |
| 权限 | 仅 adb shell（uid 2000），**无 root** |

提取方式：adb 可从 `/system`、`/system_ext`、`/product` 读取系统 APK/JAR，拉回 PC 后用 `dexdump`、JADX 1.5.1、`aapt2 dump resources` 分析。手机在提取完必要文件后被用户拔掉；后续没有真机操作。

### 1.2 已提取文件

- `/system_ext/framework/Miui-WindowManager-Shell.jar`（WM Shell 动画实现）
- `/system_ext/framework/miui-services.jar`（服务端白名单、legacy 实现）
- `/system_ext/framework/miui-framework.jar`（`android.view.animation.SpringInterpolator`）
- `/system/framework/services.jar`（`WindowManagerService` 等 AOSP 侧调用与 hook）
- `/system_ext/framework/framework-ext-res/framework-ext-res.apk`（白名单数组资源）
- `/system/framework/framework-res.apk`（兜底动画资源、系统资源）
- `/system_ext/priv-app/MiuiSystemUI/MiuiSystemUI.apk`（检查过相关资源，不是主实现所在）
- `/product/etc/fixed_orientation_list_projection.xml`（读取过，未发现与本动画直接相关）

具体反编译源码、资源 dump 见 `evidence/`。

### 1.3 可直接从代码/资源确认的结论

- 白名单资源 ID、28 个包名、22 个 Activity、解析规则、策略位。
- 类型映射：`topVideo=1, centerTopVideo=2, centerVideo=3, center=4, ui=5`；普通手机未命中默认 4；特殊设备默认 0。
- 云配置模块/键、加载与覆盖规则。
- 90° 自定义路径的触发条件：`mMiuiScreenRotationMode != 0`、`delta ∈ {1,3}`、`withinApp == true`、截图 layer 存在；否则 180°/框架兜底。
- 两图层类型（APP=1 旧截图 / BACKGROUND=2 新界面 / SCREEN_SHOT=3 背景）。
- 5 种裁剪锚点的坐标公式与 `1220×2656` 数值。
- 旋转弹簧 `0.93/0.36`、浮点累加时长 **485ms**；渐隐弹簧 `0.95/0.15`、时长 **237ms**；旧截图渐隐使用独立的 237ms 时钟。
- 180° 翻转公式：500ms / 300ms 低端、0.94 中值、前 1/3、后 2/3、前 1/2 渐隐。
- 旧截图初始矩阵、正向初始化矩阵、矩阵合成顺序、窗口裁剪行为。
- 立即截图策略 `captureScreenShot` 的代码路径（只在 `DisplayContentStubImpl.requestChangeTransition` 条件下触发）。

### 1.4 单元测试

预览工程的纯 Kotlin 数学实现通过单元测试：

- `RotationMathTest.springDurationsAndSamplesMatchFramework`：验证 485/237ms 及采样点；
- `RotationMathTest.layerGeometryMatchesExtractedFrameworkMath`：**168 组**黄金数据（8 方向 × 5 类型 × 2 图层 × 3 个 progress，以及部分特殊方向组合），覆盖 rotation、tx、ty、scaleX、scaleY、clip 四边。
- 测试结果与日志：`evidence/tests/junit-test-results.xml`、`evidence/tests/gradle-build.log`。
- 运行命令：`gradlew.bat :app:testDebugUnitTest`（JDK 21，离线/在线均可，首次需要缓存 AGP 9.5.3 与 Kotlin 依赖）。

黄金数据本身由独立的 Python 实现（与反编译公式对照）生成；Kotlin 实现与其一致只证明“实现与推导一致”，不代替真机与系统观感对比。

### 1.5 预览 APP 功能验证（MuMu）

| 项 | 结果 |
|---|---|
| 构建 | `:app:assembleDebug` 成功，产物约 0.9MB |
| 安装 | MuMu（设备：`127.0.0.1:7555`；型号 24031PN0DC / Android 15 / 1220×2656 / 375dpi 配置）安装成功 |
| 启动 | MainActivity 正常前台，无崩溃 |
| 类型切换 | 已点选并保持正常的：`1 topVideo`、`3 centerVideo`、`5 ui`、`180° 翻转`；`2 centerTopVideo`、`4 center` 与它们共用同一 `RotationLayerMath`/渲染路径，由单测覆盖，但未在 MuMu 上逐个点选截图 |
| 方向切换 | 0→1、0→3、1→0、3→0 均已点选，进程保持前台；已保存 0→1（10% 进度）、1→0（结束态）、0→3（结束态）、3→0 的截图 |
| 播放控制 | 暂停/继续、拖动时间轴（拖动会暂停并停在对应百分比）、速度 1×/0.5×、数据开关可用 |
| 截图 | `evidence/screenshots/preview-type1-0to1-10pct.png`、`preview-type1-0to3-end.png`、`preview-type3-1to0-end.png`、`preview-180-end.png`、`preview-type1-3to0-end.png` 等 |
| SDK 自带的 Android 模拟器 | 已关闭（`adb -s emulator-5554 emu kill` + 进程检查） |

> 预览验证是在 **MuMu（Android 15 模拟器）** 上做的，不是目标 Xiaomi 17/Android 17。MuMu 仅用于功能/界面冒烟，不用于功耗、HWC、真实系统动画对比。

### 1.6 预览 APP 覆盖范围

已覆盖：

- 5 种 90° 类型（完整裁剪/旋转/缩放/位移/渐隐公式）；
- 180° 专用翻转；
- 方向 0→1、0→3、1→0、3→0；180° 仅 0→2；
- stage 1220×2656；运行时状态栏高度；
- 两层合成顺序、旧截图近端渐隐；
- 时间轴逐帧拖动、播放/暂停、循环、速度 1×/0.5×/0.25×；
- 采样数据展示。

**未覆盖/未实现**（不要误以为预览证明了这些）：

- `withinApp == false`（Activity OPEN/CLOSE）或 `mAnimHint` 1/2 的 framework 资源动画；
- `mMiuiScreenRotationMode == 0` 的 AOSP 兜底动画；
- legacy 90° 物理弹簧动画（`OriginalScreenRotationAnimation` 的 90° 路径）；
- hover 模式、多窗口、letterbox 真机效果、seamless；
- 圆角数组动画（非等半径四角）、`mCornerRadius`；
- `BackColorSurface` / `BackEffectSurface` / `ColorOverlay` / Luma 动画；
- `startRedBounds` 覆盖（预览 API 支持在 `RotationLayerMath.setStartRedBounds` 中设置，但 UI 没接）；
- 真实系统截图/视频、真实 SurfaceView/TextureView/HWC 的播放性能与功耗；
- 这些未覆盖项在 `03`/`01` 里保留了算法或说明，集成时需要按优先级补齐。

---

## 2. 反编译修正与实现注意事项

原始 JADX 输出保存在 `evidence/decompiled/`，其中部分注释/寄存器缺失是正常现象。以下是我们修正或特别注意的点：

1. **`ScreenRotationRotateAnimation.calculateRed()` 中 type 1/2/3 的 letterbox 公式**
   - JADX 输出出现未定义的 `r6`：`((mStageH - r6) - f6) / 2 + mStatusBarHeight`。
   - 依上下文（减去的必须是状态栏高度）修正为 `((mStageH - mStatusBarHeight) - width) / 2 + mStatusBarHeight`。
2. **type 5 的默认锚点尺寸**
   - 原始代码使用 `mStageW` 同时作为宽和高（1220×1220），不是 `mStageH` 或全屏。`calculateRed()` 反编译中 `int i7 = this.mStageW; ...` 可直接核对。
3. **`SpringInterpolator` 时长**
   - 原实现 `solveDuration()` 的 `tr3 += 0.001f` 是 `float` 累加，`(long)(solveDuration()*1000.0)` 得到 **485ms**；用 double 模拟会得到 486ms（错误 1ms）。采样值也以 float 版本为准。
4. **渐隐时长容易误算**
   - 最初 Python 渲染图误按 485ms 给旧截图层做渐隐；实际 `AlphaAnimation` 自己的时长是 237ms，约 119ms 时旧截图 alpha 已 0.027。已修正 `reference`/预览 APP 的实现；`evidence/screenshots/sheets` 如需用于对比请以重新生成版本为准（或看预览 APP“数据”开关的 alpha）。
5. **`RotationPreviewView` 的渲染模型**
   - 初版曾把 `oldFrame` 与矩阵合成顺序弄反、alpha 用错时钟；已通过 Android `Matrix` 语义测试（`setRotate→preScale→postTranslate` 等价 `T·R·S`；`postConcat(init)` 等价 `init·anim`）和截图对比修正。
   - 预览最终采用：`oldFrameBitmap` 先按 `snapshotChildMatrix` 放入新逻辑帧；exit 动画矩阵再 `postConcat(forwardInitMatrix)`。
6. **`DefaultTransitionHandler.startRotationAnimation` 的 fallback 输出**
   - 该方法太大，JADX 普通模式放弃反编译；使用 `-m fallback` 得到 181KB 的寄存器级输出。`width/height` 寄存器别名不完全可靠，按 AOSP `ScreenRotationAnimation` 语义取 `w=min(startW,endW)`,`h=max(startH,endH)`；随后 1220×2656 结果与动画内 `mStageW/mStageH` 的数学/预览一致。
   - `mAnimHint` 选择链的 `mAnimHint==3`、`swap animation`、hover 等分支未在真机完全验证。
7. **`mType` 命名冲突**
   - 白名单动画类型叫 `mAnimationType`；ScreenRotationRotateAnimation 构造参数叫 `mType`，实为图层类型（1 APP/2 BACKGROUND/3 SCREEN_SHOT）。不要混用。预览 `RotationScene.type` 是白名单类型，`RotationLayerMath.layerType` 是图层类型。
8. **隐藏 API**
   - 反编译类直接引用 `android.util.RotationUtils`、`SystemBarUtils`、`Animation` 内部行为；预览没有使用这些隐藏 API，而是用纯 Kotlin 重写数学 + 公共 Canvas/Matrix。需要做“原类直接搬进 APP”的路线时要注意 hidden API 限制（`@SystemApi` 以外的隐藏接口在 targetSdk 37 上大概不可调用）。
9. **白名单解析的“反直觉”结果**
   - `com.android.browser/.BrowserSettingsActivity,ui,centerTopVideo` 是 3 段逗号，真实解析器会按默认值处理；
   - `com.autonavi.minimap/...NewMapActivity,fullscreen` 类型 `fullscreen` 未识别 → 默认值；
   - 不要“修复”这两个字符串来让它们符合直觉，除非产品明确要改行为。
10. **`needCaptureScreenshot` 未找到调用者**
    - 在已拉取的全部 DEX 中只找到定义，未发现直接调用点；实际抓屏走 `captureScreenShot` 策略路径。若后续需要完整白名单语义，可再反编译更多系统 APK（未拉取的全部 `/system_ext`、`/product` 等）确认。
11. **资源 ID 重用的疑点**
    - `mMiuiScreenRotationMode` 等字段在反编译里显示为 `R.integer.config_autoBrightnessShortTermModelTimeout` 等系统资源依赖；这些资源 ID 在不同 Android 版本/MIUI 修改下可能被复用/移位。我们按字节码常量和设备 `framework-res.apk` 的资源值核对过名称与 ID，但**运行时 overlay 后的真实值没有在设备上读取**（仅确认代码条件 `mode != 0`）。参考 `01` §4.3。
12. **设备被拔出前未拉 `framework.jar`（AOSP 侧）**
    - 目标机 Android 17 的 AOSP `framework.jar` 没有保存（只保存了 `miui-framework.jar`）；`SpringInterpolator` 在 `miui-framework.jar` 中直接取得。`Transformation`/`Matrix` 语义用 Android 16（API 36）模拟器运行时验证，这部分属于稳定公开行为；真机仍建议复测。
13. **MuMu 设备身份**
    - MuMu 伪装为 24031PN0DC（Xiaomi 14）/ Android 15；API 与真实 Xiaomi 17（Android 17/API 37）不同。所有真机行为仍需在目标设备复测。

---

## 3. 推断、未验证与开放问题

### 3.1 需要在真机/产品侧确认

| # | 问题 | 当前状态 | 影响 |
|---:|---|---|---|
| 1 | 真机运行 `mMiuiScreenRotationMode` 实际值（是否 overlay 为 2/1/300000 等） | 未读取；只从代码确认 `!=0` 才走自定义 90° 路径；用户观察到 bdFun 拿到默认动画 → 很可能非 0 | 如果用户设备实际为 0，则系统根本不用五类动画；复刻仍可作为 APP 内自定动画，但与系统观感参照不同 |
| 2 | 真机 `SystemBarUtils.getStatusBarHeight()` 精确值（px） | 预览用系统资源 `status_bar_height` 近似；不同版本/隐藏系统栏会变 | 影响 type 1 `topVideo` 的 verRed.y 和 letterbox x |
| 3 | 真机录屏与预览 APP 并排对比 | 未做（手机已拔；MuMu 上没有真实白名单系统行为） | 需要验证视觉/时序；特别是旧截图 120ms 渐隐和 0.94 回弹 |
| 4 | 真机功耗 A/B：原生横屏 SurfaceView vs 模拟横屏 SurfaceView | 未测 | 决定产品是否采用模拟横屏（见 05） |
| 5 | 真机模拟横屏下视频层是 HWC DEVICE 还是 GPU CLIENT 合成 | 未检查 | 直接影响功耗结论 |
| 6 | targetSdk 37 下 `SurfaceView` 90° 变换、PixelCopy、Compose graphicsLayer 旋转容器的实际表现 | 未在真机测；MuMu 仅预览 | 集成方案选型 |
| 7 | `mAnimHint == 3`（seamless）实际调用路径 | 反编译控制流可见它不满足 1/2，可能落入普通逻辑；调用方条件未完全反编译 | 决定是否需要专门处理 seamless（目前预期由系统完成，APP 自绘不涉及） |
| 8 | `withinApp` / `TransitionInfo` 类型数值 | 依据 AOSP 标准（OPEN=1,CLOSE=2,CHANGE=3）；未在 MIUI 17 逐值 dump | 影响系统对 Activity 打开/关闭时是否走自定义路径；APP 内自绘固定视为“应用内”即可 |
| 9 | `needCaptureScreenshot()` 调用者 | 未找到 | 若确实被某处调用，可能影响类型 1/2 的截图时机；当前名单只有 gifmaker HomeActivity 带 captureScreenShot policy |
| 10 | 多圆角/BackColor/Luma/hover/legacy 90° 的资源运行时值 | 未完整验证 | 只在逐像素复刻系统附加效果时需要；普通 APP 内自绘可忽略 |
| 11 | 平板/折叠屏（sw600dp、默认 0、重置/展开逻辑） | 只确认资源在 sw600dp 为空 | 若产品支持平板/折叠屏需单独做固件验证 |
| 12 | 真机“减弱动画/动画倍率=0”对 WM Shell 的实际效果 | 代码有 `scaleCurrentDuration`、`restrictDuration(1500)`；端到端未验证 | 应用内自绘应自行尊重该设置（04 §6） |

### 3.2 需要在产品上确认的决策（再列一次）

1. 是否接受“系统方向锁定 + APP 内模拟横屏”的唯一可行路线；
2. 双快照 vs 旧快照+实时容器；稳态是否用 SurfaceView；
3. 功耗/原生横屏 vs 自定义动画的优先级，是否提供开关；
4. 覆盖范围（5+180 必需；圆角/Luma/legacy/hover/平板选做）；
5. 无障碍动画处理、触摸屏蔽/取消/反向交互；
6. 目标设备范围（仅 Xiaomi 17？其它 HyperOS 版本/屏幕比例/折叠屏？）。

---

## 4. 真机验收清单（接手实现后）

### 4.1 视觉/时序

- [ ] 记录系统白名单 APP（如 Bilibili/QQ 视频，具体页面以当前固件白名单为准）的旋转录屏（120fps 或 60fps + 高速摄像）作为参考；
- [ ] 对比 `topVideo` 的旧视频起始位置/尺寸（状态栏下方 y≈S）；
- [ ] 对比旧截图渐隐速度：约 24ms 时约 73%、59ms 约 27%、119ms 约 3%、237ms 完全透明；
- [ ] 对比 90° 旋转弹簧的“快速上升 + 轻微过冲”；
- [ ] 180°：0.94 中值出现在 1/3 处，旧层在 1/2 处完全消失；
- [ ] 结束时画面与静态最终布局无 1px 级跳动；
- [ ] 4 个方向（0→1/0→3/1→0/3→0）在大角度横屏/回竖屏时的方向符号正确（不同旋转方向不要反）。

### 4.2 交互/异常

- [ ] 动画期间触摸被屏蔽；不触发误触；
- [ ] 动画中途反向旋转、按返回、Home、锁屏、来电、切后台再回来；
- [ ] 连续快速旋转不重叠、不卡死；
- [ ] 横屏容器触摸坐标映射正确（控件点击、进度条拖动、弹幕输入）；
- [ ] 系统栏隐藏/恢复无跳变；
- [ ] TalkBack/键盘/触控笔；
- [ ] 低端机/省电模式/动画倍率=0/移除动画。

### 4.3 性能/功耗

- [ ] 用 `dumpsys SurfaceFlinger` 确认视频层合成路径；
- [ ] 按 05 §4 做 A/B 功耗对比，记录 `batterystats`；
- [ ] 检查 485ms 动画只有短时 GPU 峰值、无每帧 GC/分配；
- [ ] 检查动画结束 Bitmap 释放，无内存泄漏（`dumpsys meminfo`）；
- [ ] 检查最终稳态无全屏透明/动画层残留。

### 4.4 功能回归（若集成进 bdFun）

- [ ] 进播放 → 切清晰度 → 切换分P → 全屏旋转 → 画中画 → 后台播放 → 退出 → 重进恢复进度（沿用 bdFun AGENTS.md §7 的视频回归项）；
- [ ] 不破坏现有旋转策略（`VideoOrientationPolicy`）、PiP、后台播放/媒体会话；
- [ ] 新逻辑有纯 JVM 单测（数学层）+ 必要 UI 手动验收清单。

---

## 5. 证据与产物索引

```text
docs/hyperos-rotation-animation/
├── 01-architecture-and-trigger.md
├── 02-whitelist-and-config.md
├── 03-animation-spec.md
├── 04-in-app-implementation.md
├── 05-performance-and-power.md
├── 06-verification-and-open-questions.md        ← 本文件
├── data/whitelist.json
├── data/extracted-constants.json
├── reference/RotationMath.kt                   ← 纯数学 90° 几何（168 组黄金测试）
├── reference/SpringInterpolator.kt             ← 弹簧完整实现
├── reference/RotationPreviewView.kt            ← 预览渲染（Canvas 合成/180°）
├── reference/preview-app-notes.md
├── preview-app-source/                         ← 完整 Gradle 工程副本
├── apk/RotAnimPreview-debug.apk
├── evidence/
│   ├── decompiled/                             ← 关键反编译源码
│   ├── resources/                              ← 白名单资源 dump
│   ├── tests/                                  ← 单测结果与构建日志
│   ├── screenshots/                            ← MuMu 截图、Python contact sheet
│   └── tools/                                  ← 推导用脚本（可选）
└── README.md
```

本文件中的“未验证”项必须在后续开发计划里明确排期；不要因为预览 APP 能运行就把它们当成已完成。
