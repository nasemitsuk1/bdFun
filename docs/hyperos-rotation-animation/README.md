# HyperOS 横屏旋转动画 · 逆向与复刻交接包

> 来源设备：Xiaomi 17（`25113PN0EC` / `pudding`），HyperOS 4.0.8.0.XPCCNXM（OS 4.0），Android 17（SDK 37），build `CP2A.260605.016`，1220×2656 @ 520dpi。  
> 逆向日期：2026-12-21。  
> 这份文件夹可以直接整体发给接手开发的 AI。先读完本文件，再按下面的顺序读专题文档。

---

## 1. 一句话结论

1. 这套动画是 **WindowManager / WM Shell 的系统级 Display 旋转转场**，不是 APP 能调用的公开 API，也不是视频播放器自己实现的动画。
2. 白名单决定系统旋转时用哪一种“保留区域/运动路径”：`topVideo`(1)、`centerTopVideo`(2)、`centerVideo`(3)、`center`(4)、`ui`(5)；普通手机未命中白名单时默认得到 `center`(4)。180° 翻转不读白名单，走专用 `500ms / 0.94 缩放` 动画。
3. **普通第三方 APP 无法通过公开 API 屏蔽系统旋转动画。** 只要真的改变 Display 方向（例如 `setRequestedOrientation(LANDSCAPE)` 或允许系统自动旋转），WM Shell 就会播放系统自己的旋转动画；`configChanges`、`overridePendingTransition(0,0)` 都拦不住。
4. 要在自己的 APP 里用这套动画，且不和系统动画叠加，现实路线是：**Activity 保持竖屏、不改变 Display 方向，APP 自己在窗口内模拟横屏全屏播放，并复刻两图层、弹簧、裁剪、旋转、渐隐。** 预览 APP 已经按这条路线证明视觉可复刻。
5. 模拟横屏的播放功耗并不天然高于系统原生横屏：两者解码与点亮的像素量相同。差异主要来自合成路径：`SurfaceView` 走硬件叠加层时接近原生；`TextureView` / 强制 GPU Client Composition / 保留全屏透明覆层时会明显更耗电。
6. 预览 APP 是**用模拟界面图层复刻运动**，不是抓取真实系统旋转录屏，也不是可直接搬进生产 APP 的最终代码。生产接入方案、取舍、性能与未验证项分别在 `04`、`05`、`06`。

---

## 2. 给接手 AI 的阅读顺序

| 顺序 | 文件 | 解决什么问题 |
|---|---|---|
| 1 | 本文件 | 范围、术语、结论、需要和用户确认的决策 |
| 2 | [`01-architecture-and-trigger.md`](01-architecture-and-trigger.md) | 系统调用链：谁决定动画类型、谁截屏、谁执行、谁跨进程传递 |
| 3 | [`02-whitelist-and-config.md`](02-whitelist-and-config.md) | 白名单格式、本地/云配置、默认值、策略位、本机完整清单 |
| 4 | [`03-animation-spec.md`](03-animation-spec.md) | 弹簧、时长、5 种 90° 类型、180° 翻转、矩阵、裁剪、图层顺序、圆角/底层等完整运动数据 |
| 5 | [`04-in-app-implementation.md`](04-in-app-implementation.md) | 如何把这个动画做进普通 APP：系统方向锁定、双快照/实时层、触摸、切换、取消、无障碍与动画倍率 |
| 6 | [`05-performance-and-power.md`](05-performance-and-power.md) | 动画的瞬时性能成本、**播放稳态功耗**、SurfaceView/HWC、测量方案、MuMu 不可用于功耗结论 |
| 7 | [`06-verification-and-open-questions.md`](06-verification-and-open-questions.md) | 已验证/推断/未验证事实、反编译修正、预览 APP 覆盖范围、真机验收清单 |
| 附 | [`data/whitelist.json`](data/whitelist.json) | 本机白名单原始字符串 + 解析后的机读 JSON |
| 附 | [`data/extracted-constants.json`](data/extracted-constants.json) | 所有关键常量、弹簧时长、采样值、类型的机读 JSON |
| 附 | [`reference/RotationMath.kt`](reference/RotationMath.kt)、[`reference/SpringInterpolator.kt`](reference/SpringInterpolator.kt)、[`reference/RotationMathTest.kt`](reference/RotationMathTest.kt) | 已通过 168 组黄金数据验证的纯 Kotlin 数学实现与测试，可直接移植 |
| 附 | [`reference/RotationPreviewView.kt`](reference/RotationPreviewView.kt)、[`reference/MainActivity.kt`](reference/MainActivity.kt)、[`reference/MockContent.kt`](reference/MockContent.kt) | 图层合成、180° 渲染、播放控制与模拟界面的参考实现 |
| 附 | [`reference/preview-app-notes.md`](reference/preview-app-notes.md) | 预览工程结构、构建命令、已知限制 |
| 附 | [`preview-app-source/`](preview-app-source/) | 预览 APP 的完整可编译源码（与 `tools/rotanim-preview` 同步的副本） |
| 附 | [`apk/RotAnimPreview-debug.apk`](apk/RotAnimPreview-debug.apk) | 已安装到 MuMu 验证过的预览 APK |
| 附 | [`evidence/`](evidence/) | 关键类的反编译源码、资源 dump、单元测试日志、MuMu 截图 |

参考实现优先级：**`03` 的规则 → `reference/RotationMath.kt`（90° 几何）→ `reference/RotationPreviewView.kt`（合成）→ `03` 的 180° 公式**。如文档和源码有出入，以源码 + 黄金测试为准，并回头修文档。

---

## 3. 包内目录

```text
hyperos-rotation-animation/
├── README.md
├── 01-architecture-and-trigger.md
├── 02-whitelist-and-config.md
├── 03-animation-spec.md
├── 04-in-app-implementation.md
├── 05-performance-and-power.md
├── 06-verification-and-open-questions.md
├── data/
│   ├── whitelist.json
│   └── extracted-constants.json
├── reference/
│   ├── RotationMath.kt
│   ├── SpringInterpolator.kt
│   ├── RotationPreviewView.kt
│   └── preview-app-notes.md
├── preview-app-source/          # 完整 Gradle 工程（不含 build/ 缓存）
├── apk/RotAnimPreview-debug.apk
├── evidence/
│   ├── decompiled/              # 关键类的 JADX 输出（保留原始瑕疵供核对）
│   ├── resources/               # 白名单数组原始 dump
│   ├── tests/                   # JUnit 结果、构建日志
│   └── screenshots/             # MuMu 运行截图、Python 模拟 contact sheet
└── tools/                       # 可选：用于复核的脚本说明（见 evidence）
```

---

## 4. 事实分级（重要，避免把推断当事实）

### 4.1 已从本机固件确认

- 包名与类名：
  - 服务端：`com.android.server.wm.MiuiScreenRotationAnimationImpl`、`com.android.server.wm.TransitionImpl`、`com.android.server.wm.DisplayContentStubImpl`、`com.android.server.wm.WindowManagerService`。
  - WM Shell：`com.android.wm.shell.transition.DefaultTransitionHandler`、`com.android.wm.shell.transition.ScreenRotationAnimation`、`com.android.wm.shell.common.transition.ScreenRotationAnimationImpl`、`...ScreenRotationRotateAnimation`、`com.android.wm.shell.common.transition.ScreenRotationAnimationStub`。
  - 弹簧：`android.view.animation.SpringInterpolator`（在 `/system_ext/framework/miui-framework.jar` 中，不是 AOSP 公共类）。
- 本地白名单：`framework-ext-res.apk` 中 `array/screen_rotation_animation_activity_list`（22 项）与 `array/screen_rotation_animation_package_list`（28 项）；`sw600dp` 配置下两者均为空数组。
- 类型映射、默认值、云配置键与格式、策略位 `captureScreenShot = 1`。
- 90° 旋转弹簧 `0.93 / 0.36` 的浮点算法时长 **485ms**；透明渐隐弹簧 `0.95 / 0.15` 时长 **237ms**。
- 180° 动画：500ms（低端/精简版 300ms）、中间缩放 0.94、前 1/3 与后 2/3 两段曲线、前 1/2 渐隐。
- 5 种白名单动画的裁剪矩形、图层顺序、矩阵/裁剪公式、旋转方向归一化。
- 系统蒙层（`RotationScreenshot`）的截图条件与 200ms 移除逻辑。

### 4.2 依据 AOSP 标准语义的合理推断

- `TransitionInfo.type == 1/2` 对应 `TYPE_OPEN/TYPE_CLOSE`，所以 `withinApp=false`；显示旋转一般是 `TYPE_CHANGE`，所以 `withinApp=true`。
- `mAnimHint == 0` 是常规旋转路径；`1/2` 走系统 `rotation_animation_*` 资源；`3` 与 seamless 相关，最终路径和调用方需要真机验证。
- `DefaultTransitionHandler` 中 `restartDuration(1500)`、动画倍率缩放、`backColor/Luma` 图层语义。

### 4.3 尚未在真机上验证 / 需要接手时确认

- 真机运行时 `mMiuiScreenRotationMode`（读取 `R.integer.config_autoBrightnessShortTermModelTimeout`）实际值及是否有 overlay；本机提取时已拔线，只确认代码条件要求 `mode != 0` 才会走自定义 90° 路径。
- Xiaomi 17 真机 `SystemBarUtils.getStatusBarHeight()` 精确值（文档公式里用 `statusBarHeight` 符号；预览 APP 从系统资源取，MuMu 与真机可能不同）。
- 真实系统 5 种白名单类型在屏幕上的逐帧观感与预览 APP 的并排对比（尚未做真机录屏对比）。
- `needCaptureScreenshot()` 在整个系统里的调用点（我们扫描的 DEX 中未见直接调用者；实际触发的是 activity 策略位的即时截图）。
- 圆角数组动画、`BackColor/Luma`、hover 模式、legacy 90° 动画在本机上的实际启用情况；这些不阻塞主路线复刻。
- 不同 HyperOS 版本/机型的常量、白名单、模式值是否变化。

详见 [`06-verification-and-open-questions.md`](06-verification-and-open-questions.md)。

---

## 5. 需要和用户确认的产品/技术决策

接手 AI 读完文档后，建议先和用户确认这些点，再动手集成到 bdFun 或目标 APP：

1. **是否接受“系统保持竖屏 + APP 内部模拟横屏全屏”这条唯一可落地的自定义动画路线？**
   - 如果必须使用系统 Display 旋转，就只能接受系统自带动画（未命中白名单为 `center`）；普通 APP 不能替换或关闭它。
2. **动画期间新界面是“固定快照”还是“实时视频层”？**
   - 方案 A：旧/新各一张全屏 Bitmap，动画结束切回实时界面。简单、稳、动画期间视频可能冻结 ≤500ms、内存约 26MB。
   - 方案 B：旧快照 + 实时横屏容器（SurfaceView + 变换）。体验更连续，但 SurfaceView 变换/HWC 兼容性需要真机验证。
   - 见 [`04-in-app-implementation.md`](04-in-app-implementation.md) 的推荐阶梯。
3. **稳态播放功耗优先级。**
   - 如果最在意功耗：保持 `SurfaceView` 稳态路径、动画结束立即释放截图、避免全屏透明/模糊覆层；具体见 [`05-performance-and-power.md`](05-performance-and-power.md)。
   - 系统原生横屏 + SurfaceView 仍是最保守的低功耗基线，代价是只能播放系统动画。
4. **目标设备范围。**
   - 本机是手机（单屏 1220×2656）。平板 `sw600dp` 本地白名单为空，默认类型是 0（不是 `center`）。折叠屏/Flip 有额外分支。如果还要支持平板/折叠屏，需要另取对应机型固件确认。
5. **复刻范围。**
   - 必须：5 种 90° + 180° + 两图层 + 弹簧/渐隐 + 4 组常用方向（预览已覆盖）。
   - 可选：`withinApp=false` 的 AOSP 资源兜底、hover 模式、圆角数组、`BackColor/Luma`、legacy 90° 物理弹簧、`redBounds` 应用自定义区域、seamless（seamless 去动画由系统条件决定）。
6. **无障碍与系统动画倍率。**
   - 系统侧会受 animator duration scale 影响；APP 内自绘应尊重“移除动画/减弱动画”设置（至少提供跳过或缩短到 0~1 帧）。建议作为需求确认。
7. **交互边界。**
   - 需要用户确认：旋转动画期间是否屏蔽所有触摸；用户在 485ms 内又转回去/按返回/切后台如何处理（文档建议取消并直接落到目标状态）；横屏时状态栏/导航栏隐藏策略；返回手势方向。

---

## 6. 预览 APP 能证明什么、不能证明什么

**能证明：**

- 5 种白名单类型的裁剪锚点与运动路径、180° 专用动画、两图层顺序与渐隐、4 组 90° 方向在视觉上自洽。
- 弹簧时长（485ms/237ms）、矩阵、裁剪数值与独立 Python 参考实现一致（168 组黄金用例）。
- 预览 APP 在 MuMu（Xiaomi 14 伪装，Android 15，1220×2656）上可安装、可运行、各类型可切换、不崩溃。

**不能证明：**

- 预览 APP 的界面是 `MockArtwork.kt` 画出来的“旧/新模拟页面”，不是系统真实截图，也没有真实视频解码。屏幕上看起来像一套完整的旋转转场，不等于已经做了真实 APP 的内容快照/实时视频层集成。
- MuMu 是模拟器，不能用于功耗、发热、HWC 合成路径结论。
- 没有在 Xiaomi 17 真机上与系统白名单 APP 的录屏逐帧对齐。

---

## 7. 预览 APP 当前信息（已交付可运行版本）

- 包名：`com.aritxonly.rotanim.preview`
- 工程源码：本交接包 `preview-app-source/`（规范源在 bdFun 仓库 `tools/rotanim-preview/`）
- APK：本包 `apk/RotAnimPreview-debug.apk`
- 已验证环境：MuMu 模拟器（型号 24031PN0DC / Android 15 / 1220×2656 / 375dpi）；安装成功、Activity 正常前台、类型与方向切换正常（实测项见 `06` §1.5）。
- 主要交互：
  - 类型：`1 topVideo`、`2 centerTopVideo`、`3 centerVideo`、`4 center`、`5 ui`、`180° 翻转`（两行直接可见）。
  - 方向：`0→1`、`0→3`、`1→0`、`3→0`、`0→2·180°`。
  - 播放/暂停、循环、速度 `1×/0.5×/0.25×`、可拖动时间轴。
  - “数据”开关显示当前 `spring` 值、`exit/enter` 旋转角、位移、缩放、裁剪矩形、alpha。

预览 APP 的具体实现说明与局限见 [`06-verification-and-open-questions.md`](06-verification-and-open-questions.md)，以及 `preview-app-source/README.md`。

---

## 8. 外部证据与可核查路径

原始提取物放在本交接包的 `evidence/`，原始工作目录在机器上的 `D:\work\.toolchain\downloads\rot-research\`（仅本机保留，发送文件夹时以 `evidence/` 为准）：

| 文件 | 说明 |
|---|---|
| `framework-ext-res.apk` `array/screen_rotation_animation_*` | 白名单来源，原始 dump 在 `evidence/resources/` |
| `Miui-WindowManager-Shell.jar` | WM Shell 的 `ScreenRotationAnimationImpl` 等 |
| `miui-services.jar` | 服务端的 `MiuiScreenRotationAnimationImpl`、legacy `ScreenRotationAnimationImpl` |
| `miui-framework.jar` | `SpringInterpolator` |
| `services.jar` | `WindowManagerService` / `TransitionImpl` / `DisplayContentStubImpl` 的调用与 hook |
| `framework-res.apk` | 兜底 `rotation_animation_*` / `screen_rotate_*` 资源、部分被 MIUI 复用的系统资源 |

---

## 9. 术语表

| 名称 | 含义 |
|---|---|
| 动画类型 / `mAnimationType` | 白名单值 1..5（或默认 0），决定裁剪区域与运动路径 |
| 图层类型 / `mType` | `ScreenRotationRotateAnimation` 的 TYPE_APP=1（旧截图）、TYPE_BACKGROUND=2（新界面）、TYPE_SCREEN_SHOT=3（截图/底色用），与白名单类型是两套独立概念 |
| stage | 几何计算坐标系，`stageW=短边=1220`、`stageH=长边=2656` |
| `verRed` / `horRed` | 竖向/横向状态下围绕视频或 UI 保留的裁剪锚点矩形 |
| withinApp | 转场不是 Activity OPEN/CLOSE，而是应用内变化（例如显示旋转的 CHANGE） |
| `mAnimHint` | `getRotationAnimationHint()` 的返回值，0 常规、1/2 系统 framework 资源、3 seamless |
| `mMiuiScreenRotationMode` | 系统资源读出的模式值；0 会跳过自定义 90° 动画 |
| `TYPE_APP` | 旧界面截图层（上层，带 AlphaAnimation 渐隐） |
| `TYPE_BACKGROUND` | 新 APP 层（下层，alpha 恒 1） |
