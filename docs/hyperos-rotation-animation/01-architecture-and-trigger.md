# 01 · 系统架构、触发条件与调用链

本文回答：**动画是谁决定、谁截屏、谁执行、动画类型如何跨进程传到 WM Shell。**

适用固件：Xiaomi 17 / HyperOS 4.0.8.0.XPCCNXM / Android 17（详见 README 与 `06` 的不确定项）。

---

## 1. 总览

系统横屏旋转动画分成两段：

```text
system_server（WindowManagerService / services.jar + miui-services.jar）
    │  1. 识别 Display 旋转
    │  2. MiuiScreenRotationAnimationImpl 根据 Activity/包名白名单决定 animationType
    │  3. TransitionImpl.calculateChange 把类型、RedBounds 等塞进 TransitionInfo.Change
    │  4. DisplayContentStubImpl 对 captureScreenShot 策略执行临时整屏截图
    ▼  Binder / TransitionInfo
WM Shell（Miui-WindowManager-Shell.jar）
    │  5. DefaultTransitionHandler.startRotationAnimation 准备截图 layer、新 APP layer
    │  6. 依据 mAnimHint / mMiuiScreenRotationMode / delta / withinApp 选择动画
    │  7. 创建 ScreenRotationAnimationImpl 的 Animation（旧截图层 + 新层 或 180°）
    │  8. DefaultSurfaceAnimator 把 Matrix / WindowCrop / Alpha 下发到 SurfaceControl
    ▼
SurfaceFlinger / HWC：硬件合成（或回退 GPU 合成）
```

核心认识：**白名单只决定“用哪一种运动路径”，不决定“有没有动画”**。手机正常模式下，未命中的 APP 也会拿到默认 `center`（type 4）。

---

## 2. 关键类与文件

| 侧 | 类 / 文件 | 作用 |
|---|---|---|
| system_server | `com.android.server.wm.MiuiScreenRotationAnimationImpl`（`miui-services.jar`） | 读取本地/云白名单；实现 `getRotationAnimationType`、策略位、立即截图、RedBounds 保存 |
| system_server | `com.android.server.wm.MiuiScreenRotationAnimationStub`（接口） | 服务端 stub 接口 |
| system_server | `com.android.server.wm.TransitionImpl`（`miui-services.jar`） | `calculateChange` 中填充 `TransitionInfo.Change` 的旋转动画元数据 |
| system_server | `com.android.server.wm.DisplayContentStubImpl`（`miui-services.jar`） | `requestChangeTransition` 中触发 `captureSnapShotImmeidately`（原文拼写如此） |
| system_server | `com.android.server.wm.WindowManagerService`（`services.jar`） | `setContiguousRegion(Rect)` → `updateRedBounds()` |
| system_server | `com.android.server.wm.ScreenRotationAnimationStub` / `ScreenRotationAnimationImpl` / `MiuiRotationAnimationUtils`（`miui-services.jar`） | 服务端的旧 90° 物理弹簧实现与 180° 辅助实现（当前分支不一定走它） |
| WM Shell | `com.android.wm.shell.transition.DefaultTransitionHandler`（`Miui-WindowManager-Shell.jar`） | 入口：`getRotationAnimationHint`、`startRotationAnimation`、选择动画、构造图层 |
| WM Shell | `com.android.wm.shell.transition.ScreenRotationAnimation` | 保存本次转场所需的 screenshot layer / animLeash / animations / luma 参数 |
| WM Shell | `com.android.wm.shell.transition.DefaultSurfaceAnimator` | 应用 Transformation：`setMatrix`、`setWindowCrop`、`setAlpha`、圆角等 |
| WM Shell | `com.android.wm.shell.common.transition.ScreenRotationAnimationStub` / `ScreenRotationAnimationImpl` | **当前主路线**：5 种 90° 剪裁旋转动画 + 180° 动画 |
| WM Shell | `...ScreenRotationAnimationImpl$ScreenRotationRotateAnimation` | 核心几何与矩阵状态机（`updateTransformation` / `updateEachLayerTransform`） |
| WM Shell | `...ScreenRotationAnimationImpl$CornerRadiusAnimation` | 非等半径四角时的圆角数组插值 |
| WM Shell | `com.android.wm.shell.common.transition.OriginalScreenRotationAnimation` | 旧 90° 物理弹簧实现（保存备用/非主路径）；180° 同 500ms 方案 |
| WM Shell | `com.android.wm.shell.common.transition.MiuiRotationAnimationUtils` | `EaseQuartOut`、`SineEaseIn/Out`、`PhysicBasedInterpolator`、低端机时长 |
| Framework | `android.view.animation.SpringInterpolator`（`miui-framework.jar`） | MIUI 的弹簧 `TimeInterpolator`，有 `getDuration()` 和精确的弹簧解算 |

反编译源码见 `evidence/decompiled/`；核心接口逐行对照成功，部分 JADX 输出有瑕疵，修正记录在 `06`。

---

## 3. 服务端：白名单与动画类型选择

### 3.1 `getRotationAnimationType(ActivityRecord)`

```java
this.mAnimationType = needDefaultRotationAnimation(r) ? 0 : 4;
if (r == null) return this.mAnimationType;
int animationType = getRotationAnimationTypeByConponent(r.mActivityComponent.flattenToShortString());
if (animationType != -1) return animationType;
return getRotationAnimationTypeByPackage(r.packageName);
```

- 查找顺序：**Activity 的 flattenToShortString() 组件名** → **包名** → 默认值。
- Activity 组件名格式：`com.example.app/.ui.MainActivity` 或 `com.example.app/com.example.app.ui.MainActivity`，必须与 `ComponentName.flattenToShortString()` 一致。
- 默认值：
  - 普通手机：**4（center）**。
  - `MiuiOrientationStub.IS_TABLET`、或（折叠屏且当前未折叠）、或（Flip 设备且当前折叠）：**0（DEFAULT）**。
  - `needDefaultRotationAnimation(r)` 的原始表达式：`IS_TABLET || (isFoldDevice() && !isDisplayFolded(r)) || (isFlipDevice() && isDisplayFolded(r))`。
- 所以“普通手机未命中白名单 → 4”，而不是“没有动画”。若白名单给了 `topVideo` 等，默认值才被覆盖。

> `mAnimationType` 是成员变量，`getRotationAnimationType` 每次先重置它；表查找未命中时返回这个默认值。`getRotationAnimationTypeByConponent` 的内部表未命中返回 `-1`。

### 3.2 白名单加载

- 本地资源数组（`framework-ext-res.apk`）：
  - `array/screen_rotation_animation_package_list`，资源 ID `0x11030157`（285409623）。
  - `array/screen_rotation_animation_activity_list`，资源 ID `0x11030156`（285409622）。
  - `sw600dp` 配置下两个数组均为空；因此本地名单只对手机配置生效。
- 云配置（运行时覆盖）：`MiuiSettings.SettingsCloudData.getCloudDataString(resolver, "miuiScreenRotationAnimation", key, null)`。
  - 键名与资源数组同名。
  - 系统就绪时注册 `getCloudDataNotifyUri()` 的 ContentObserver，收到变更后调用 `updateListFromCloud()`。
  - 非空 JSON 数组会**整表替换**对应 map；解析异常被 `catch (JSONException)` 忽略（保留旧表）。
- 包名条目：`package,type`。
- Activity 条目：`component,type[:policy1:policy2...]`。
- 解析策略：`parseScreenRotationPolicy` 按 `:` 拆第二段，第 1 段是类型，后面每段是策略 bit。
- 当前唯一策略：`captureScreenShot` → `policyBits=1`（由 fallback 反编译确认）。
- 完整名单和解析结果见 [`02-whitelist-and-config.md`](02-whitelist-and-config.md) 与 `data/whitelist.json`。

### 3.3 立即截图策略 `captureSnapShotImmeidately`

`DisplayContentStubImpl.requestChangeTransition(...)`（`launchingApp == null && displayContent.isRotationChanging() && !forceEnableSeamless && displayChange != null`）：

1. 若 `displayChange` 不是 seamless 旋转：
   - 取 `displayContent.getLastOrientationSource()` 的 `ActivityRecord`；
   - 不为空则调用 `MiuiScreenRotationAnimationStub.captureSnapShotImmeidately(ar, displayContent)`。
2. `captureSnapShotImmeidately` 内部：
   - 必须 `displayContent.isRotationChanging()` 且该 Activity 的 `policyBits & 1 != 0`，否则直接返回。
   - 用 `ScreenCaptureInternal.LayerCaptureArgs` 采集整个 Display 层：
     - `setSecureContentPolicy(1)`、`setProtectedContentPolicy(1)`、`setPreserveDisplayColors(true)`、`setNeedCaptureDimming(true)`。
   - 优先 `WindowManagerServiceStub.get().getResolutionSwitchShotBuffer(...)`，失败再 `captureLayers`。
   - 新建 overlay layer `"RotationScreenshot"`（`makeOverlay().setOpaque(true)...`），`configureScreenshotLayer`，显示在最上层（`AdjProcessList.ProcessEntry.LRU_ORDER_NONE`）。
   - `mWmService.mH.postDelayed(mRemoveScreenshotLayerTimeout, 200L)`，200ms 后自动移除。

这是“旋转前冻结整屏”的辅助蒙层，**不是** WM Shell 动画使用的 `RotationLayer` 截图；两者同时存在，不要混淆。

`needCaptureScreenshot(ActivityRecord)` 只对类型 1/2 返回 true，但在提取到的全部 DEX 字符串/调用点中**没有发现直接调用者**（可能为预留或未使用），不代表类型 1/2 会自动触发上述 200ms 蒙层；本机名单里真正带 `captureScreenShot` 策略的是 `com.smile.gifmaker/com.yxcorp.gifshow.HomeActivity`。

### 3.4 元数据如何进入 `TransitionInfo.Change`

`TransitionImpl.calculateChange(...)` 里（反编译片段）：

```java
if (change.getStartRotation() != endRotation
        && target.asDisplayContent() != null
        && target.getWindowingMode() == 1 /* WINDOWING_MODE_FULLSCREEN */) {
    WindowState win = target.asDisplayContent().mCurrentFocus;
    if ((win != null && win.mToken.windowType > 99) || isCoverForceBlackWindow(target.asDisplayContent())) {
        change.setNeedBackColorLayer(false);
    }
    ActivityRecord r = target.asDisplayContent().topRunningActivity();
    if (r != null && !r.inMultiWindowMode() && r.getActivityType() != 2 /* HOME */) {
        change.setScreenRotationAnimationType(
            MiuiScreenRotationAnimationStub.get().getRotationAnimationType(r));
        change.setStartRedBounds(MiuiScreenRotationAnimationStub.get().getStartRedBounds());
        MiuiScreenRotationAnimationStub.get().resetRedBounds();
        if (r.findMainWindow() != null) {
            change.setIsLetterboxedForDisplayCutout(
                r.findMainWindow().isLetterboxedForDisplayCutout());
        }
    } else if (r != null && r.inMultiWindowMode()) {
        change.setIsMultiWindowMode(true);
    }
}
```

- 只有“显示旋转 + 目标为全屏 DisplayContent + 非多窗口/HOME”的 Change 会带完整动画元数据。
- 焦点窗口 `windowType > 99` 或 `isCoverForceBlackWindow` 时会把 `needBackColorLayer=false`。
- `startRedBounds` 是可选覆盖；默认空（`Rect` 为空），此时使用硬编码的裁剪锚点（见 03）。
- `WindowManagerService.setContiguousRegion(Rect)` 会把有效矩形交给 `MiuiScreenRotationAnimationStub.updateRedBounds`：只保留第一个非空有效矩形，读取后 `resetRedBounds()` 清空。
- 其余元数据（start/endRotation、bounds、任务信息、snapshot、flags）由 AOSP Transition 机制填充。

> 反编译显示 `setStartRedBounds` 在无多窗口时赋值，但对 `r == null` 保持默认；不要假定普通应用一定有 RedBounds。

---

## 4. WM Shell：触发动画

### 4.1 `DefaultTransitionHandler.getRotationAnimationHint`

这是一个独立的 static 方法，输入 `(change, transitionInfo, displayController)`：

- 如果目标 Change 的 `getRotationAnimation()` 返回 3（seamless 类），立刻返回 3。
- 遍历 `transitionInfo.getChanges()`，找 `mode == 6 (CHANGE)` 且 `startRotation != endRotation` 的 Change：
  - 根据 flags（32、128、2）判断是否应该抑制动画/skip seamless；
  - 记录第一个带 `taskInfo` 的 Change 的 `rotationAnimation`（默认 -1/3）；
- 只有在满足“seamless 条件”时才可能返回 3，否则返回记录到的 hint（通常 0）。

**接入时不用重写这个方法**；它是系统在决定走自定义动画、framework 资源动画还是 seamless。

### 4.2 `DefaultTransitionHandler.startRotationAnimation(...)`

入口参数：`(startTransaction, change, transitionInfo, animHint, ..., finishCallback)`。

执行顺序（详细反编译见 `evidence/decompiled/shell-DefaultTransitionHandler-fallback.java`）：

1. `ScreenRotationAnimationStub.get().setWithinApp(transitionInfo)`。
2. `ScreenRotationAnimation.sSkipScreenshot = transitionInfo.getMiuiTransitionInfo().getRelateSwapAnimation()`（swap 动画相关）。
3. 创建 `ScreenRotationAnimation` 状态对象：
   - 记录 `mAnimHint`、`mChange`、`mStartRotation`、`mEndRotation`、`mSurfaceControl`（Change leash）、`mRootLeash` 等。
   - 创建 `mAnimLeash`：`SurfaceControl.Builder().setParent(rootLeash).setEffectLayer().setName("Animation leash of screenshot rotation")...`
4. 准备截图：
   - 若有 `change.getSnapshot()`：`mScreenshotLayer = snapshot`，reparent 到 `mAnimLeash`，`mStartLuma = change.getSnapshotLuma()`。
   - 否则尝试 `ScreenCaptureInternal.captureLayers(...)` 截取 start bounds；成功时创建 `RotationLayer`，`configureScreenshotLayer` 设置 buffer，显示。
   - 截图失败/超时：不创建 `mScreenshotLayer`，后续拿不到可动画 layer 会放弃自定义动画（`kill()` + empty）。
5. 如果配置了 back color/effect：创建 `BackEffect`、`BackColorSurface`、`ColorOverlay` 等 color layer，并计算 start/end border luma（Luma 渐变与动画，见下节）。
6. 调用 `ScreenRotationAnimationStub.get().init(context)`、`getWithinApp()`、`getScreenRotationAnimationMode()`；随后 `updateChangeInfo(change)`。
   - **注意**：`ScreenRotationAnimationImpl.init()` 在每次转场时重新执行，包括新建 `OriginalScreenRotationAnimation`、弹簧对象和 `detectAndCalculateMultiCornerRadius()`。
7. 将截图 child layer 按 `deltaRotation(endRotation, startRotation)` 设置初始矩阵（见 03 的 `snapshotChildMatrix`）。
8. 创建动画并初始化：
   - `mRotateExitAnimation`（旧截图层，`TYPE_APP`）
   - `mRotateEnterAnimation`（新 APP 层，`TYPE_BACKGROUND`）
   - 可选 `mRotateAlphaAnimation`、`mRotateBackgroundAnimation`、ColorOverlay 的 fade-out 动画。
   - 所有动画 `initialize(...)`、`restrictDuration(1500)`、`scaleCurrentDuration(scale)`。
9. 组装 `WindowAnimation` / `SurfaceAnimation`，结束或交给 finishCallback。

### 4.3 选择哪条动画分支

在下文用：

```text
delta = RotationUtils.deltaRotation(startRotation, endRotation) = (endRotation - startRotation) & 3
```

> AOSP `RotationUtils.deltaRotation(from,to)` 定义为 `(to - from + 4) % 4`。动画内部归一化方向再按 origin/current 处理；不要把引用处的 `deltaRotation(a,b)` 顺序混淆。

Shell 分支（按反编译的控制流）：

1. **mAnimHint == 1 或 2** → 使用 framework 资源：
   - 不是 hover 模式时：
     - exit：`mAnimHint==2` → `rotation_animation_jump_exit`；否则 `rotation_animation_xfade_exit`。
     - enter：`rotation_animation_enter`。
     - alpha 动画：`screen_rotate_alpha`（`mRotateAlphaAnimation`，应用到 animLeash）。
   - 另有 swap animation / hover 等特殊路径。
2. **hover 模式动画**：`mStartWindowMode` / `mEndWindowMode` 之一为 101 时，用 `getHoverAnimationResource()` 返回的动画资源。
3. **其它（mAnimHint 为 0 等普通情况）**：
   - 如果 `mMiuiScreenRotationMode != 0` 且 `delta ∈ {1,3}` 且 `mWithinApp == true` → **自定义 5 类 90° 动画**：
     - `mRotateExitAnimation = loadExitAnimation(TYPE_APP=1, w, h, startRot, endRot)`；
     - `mRotateEnterAnimation = loadEnterAnimation(TYPE_BACKGROUND=2, w, h, startRot, endRot)`；
     - 若存在 `mBackColorSurface`：`mRotateBackgroundAnimation = loadEnterAnimation(TYPE_SCREEN_SHOT=3, w, h, startRot, endRot)`；
     - `w = min(startW, endW) = 1220`，`h = max(startH, endH) = 2656`。
   - 否则如果 `mMiuiScreenRotationMode != 0` 且 `delta == 2` → **180° 专用动画**：
     - `loadRotation180Exit()` / `loadRotation180Enter()`，不读白名单类型。
   - 否则（`mode == 0` 或 delta==0 等）→ framework 资源兜底，按 delta：
     - delta 0：exit `rotation_animation_jump_exit`，enter `rotation_animation_enter`；
     - delta 1：exit `screen_rotate_plus_90_exit`，enter `screen_rotate_plus_90_enter`；
     - delta 2：exit `screen_rotate_180_exit`，enter `screen_rotate_180_enter`；
     - delta 3：exit `screen_rotate_minus_90_exit`，enter `screen_rotate_minus_90_enter`。
4. **交换/特殊过渡**：`mRelateSwapAnimation`、`hasShowCoverLeash`、`hasMiuiFlags(2)`、某些窗口类型（如应用启动/关闭、输入法、keyguard）会走别的路径或直接跳过；这些不属于“应用内显示旋转”的主场景。

补充：

- `setWithinApp(transitionInfo)` 中是 `mWithinApp = (transitionInfo.getType() == 1 || transitionInfo.getType() == 2) ? false : true`。
  - AOSP `TransitionInfo.TYPE_OPEN = 1`、`TYPE_CLOSE = 2`、`TYPE_CHANGE = 3`。
  - 90° 显示旋转时主 Change 通常是 `CHANGE`，所以 `withinApp == true`。
- `mMiuiScreenRotationMode = resources.getInteger(R.integer.config_autoBrightnessShortTermModelTimeout)`（两个实现都这么读；实际运行时值未在真机上确认）。只要它**非 0** 就满足自定义 90° 路径的“mode != 0”条件；`==2` 只影响旧 `OriginalScreenRotationAnimation` 内部的物理弹簧参数。
- 动画时长受 `restrictDuration(1500)` 上限与系统 animator duration scale 影响（`scaleCurrentDuration(...)`）。换机后若用户关闭动画，可能缩成 0 或近 0；详细行为见 `06`。
- `mAnimHint == 3`：由于它不是 1 或 2，按上面控制流会落入普通分支；但 seamless 切换是否还会调用 `startRotationAnimation`、以及 `getRotationAnimationHint()` 的返回是否在调用方被拦截，未在真机验证。不要把它作为产品行为依赖。

### 4.4 `mAnimHint` 1/2 的资源式动画

- enter：`res/anim/rotation_animation_enter.xml`（`0x010a008e`）。
- exit：`jump_exit`（`0x010a008f`）或 `xfade_exit`（`0x010a0090`）。
- alpha：`screen_rotate_alpha`（`0x010a0098`，ID 由反编译 `loadAnim(17432728)` 对应）。
- 这些是 AOSP/框架的旋转提示动画，与白名单 5 种类型不是一套；一个视频 APP 正常显示旋转通常不会走这里。

### 4.5 图层应用

- `mSurfaceControl`（新 APP surface）：
  - `mRotateEnterAnimation` 通过 `DefaultSurfaceAnimator.buildWindowAnimation(animation, change, target = mBackEffectSurface ?: mSurfaceControl, ...)` 应用。
  - 圆角半径来自 `ScreenDecorationsUtils.getMiuiWindowCornerRadius(context)`（仅 `SUPPORT_CORNER` 为 true 且未过 `ro.config.disable_rotation_corner` 时非 0）。
- `mAnimLeash`（旧截图父层）：
  - `mRotateExitAnimation` 通过 `buildSurfaceAnimation(animation, transactionPool, DefaultAnimationAdapter(...))` 应用。
  - `DefaultAnimationAdapter.applyTransformation` 对 `Transformation` 调用 `setMatrix`、`setAlpha`，并把 `getClipRect()` 设为 `setWindowCrop`。
- `mScreenshotLayer` 是 `mAnimLeash` 的子层；其自身只设置来自 `deltaRotation(end,start)` 的初始矩阵（见 03）。
- 其它层：
  - `mBackColorSurface`（若有）→ `mRotateBackgroundAnimation`（type 3）或 Luma 渐变；
  - `mColorOverlay`（若有）→ 移除 enter 动画中的 Alpha 子动画后复制成自己的 fade-out；
  - `mBackEffectSurface`（若有）→ 作为新 APP 动画的父 effect 层。

---

## 5. `withinApp`、图层类型与动画类型是三个独立概念

容易混淆，单独列出：

| 概念 | 取值 | 来源 | 作用 |
|---|---|---|---|
| 动画类型 `mAnimationType` | 0..5，-1 | 白名单 + 设备默认 | 选裁剪锚点/运动路径（`topVideo` 等） |
| 图层类型 `mType`（ScreenRotationRotateAnimation 构造参数） | 1 TYPE_APP / 2 TYPE_BACKGROUND / 3 TYPE_SCREEN_SHOT | Shell 调用 `loadExitAnimation(1,...)` / `loadEnterAnimation(2,...)` / `loadEnterAnimation(3,...)` | 选矩阵/裁剪公式与缩放基准 |
| `withinApp` | boolean | TransitionInfo.type 是否 OPEN/CLOSE | 是否允许走自定义 90° 动画 |
| 180° 标志 | delta==2 | start/end rotation | 走独立 180° 动画，不读白名单 |

---

## 6. 可选的底层/背景层（不在主复刻范围，但系统逻辑存在）

在 `startRotationAnimation` 中，如果绘制内容与新 APP 背景亮度差异较大，系统会创建 color layer：

- `mBackColorSurface`：`SurfaceControl.Builder().setColorLayer().setOpaque(true).setName("BackColorSurface")`，颜色值为 `[startLuma, startLuma, startLuma]`，层级在 root leash 下靠后。
- `mEndLuma`：`TransitionAnimation.getBorderLuma(...)`。
- `mBackEffectSurface`：`setEffectLayer().setOpaque(true).setName("BackEffect")`，包裹旧 Surface；用于特定 blur/背景效果。
- `mColorOverlay`：`"ColorOverlay"` color layer，把 enter 动画里的 `AlphaAnimation` 复制一份作为自己的 fade-out。
- `ScreenRotationAnimation.buildLumaAnimation(f, f2, surfaceControl, f3, z)` 创建 `ValueAnimator`：`LumaAnimationAdapter` 用 `setColor` 做 luma 颜色渐变；`startOffset` 可为 enter 动画时长减 luma 时长。
- `buildLumaAnimation` 的时长读取 `R.integer.device_idle_sensing_to_ms * f3`，反编译里 `device_idle_sensing_to_ms` 资源默认显示 15000（大概率不是秒，反编译字段可能映射到其他资源），**因此不要直接按这个数字实现 luma 时长**；需要真机/运行时资源确认。它不属于白名单 5 种动画的核心视觉，预览 APP 未复刻，文档只保留控制流。

如果你的目标只是还原“屏幕上看到的横屏旋转 + 渐隐 + 180° 翻转”，可以忽略 BackColor/Luma/BackEffect；只有要逐像素复刻系统相邻颜色过渡时才需要。

---

## 7. 圆角

`ScreenRotationAnimationImpl.init()` 会用 `Display.getRoundedCorner(0..3)`：

- 四个圆角半径全部相等 → `mHasMultiCornerRadius=false`，没有圆角数组动画。
- 不全相等 → `calculateCornerRadiiForAllRotations(rotation, r0,r1,r2,r3)` 预计算 0/90/180/270 下的 8 个半径数组；`CornerRadiusAnimation(originRotation,currentRotation, layerType)` 用同一个 `mRotationInterpolator` 插值；`CornerRadiiProvider.getCornerRadii()` 把当前数组交给 adapter，`setMiCornerRadii` 下发。
- `createRotationEnter/Exit` 里 `if (!mIsMultiWindowMode || mNeedBackColorLayer) animationSet.setHasRoundedCorners(true)`。
- 硬件圆角半径 `mCornerRadius` 由 `SUPPORT_CORNER`（CPU/GPU 等级 ≥4 且 `ro.config.disable_rotation_corner` 非 true）与 `ScreenDecorationsUtils.getMiuiWindowCornerRadius(context)` 决定。

预览 APP 未做圆角数组（MuMu 上也没启用四角不等设备），如果做生产版：

- 常规单屏手机等半径，通常不需要逐角插值；用 View 的 clipToOutline/圆角或 Compose `RoundedCornerShape` 剪裁屏幕容器即可。
- 若目标机有不等圆角（特殊折叠/异形屏），再实现数组插值；半径值从 `Display.getRoundedCorner()` 取。

---

## 8. 与 APP 自绘的关系

任何普通第三方 APP 都不能：

- 把自己包名/Activity 写进系统 `framework-ext-res` 或云白名单（除非改系统/有相应权限）；
- 调用 `MiuiScreenRotationAnimationStub`、`TransitionInfo.Change.setScreenRotationAnimationType` 这类非公开接口；
- 关闭 Display 旋转时 WM Shell 的旋转动画。

因此，若目标是“我的 APP 里也要这套视觉”，工程上唯一可控的落点是 **`04-in-app-implementation.md` 的 APP 内自绘方案**；本文档其余部分是为了让接手 AI 明白哪些数据可以按原样复刻、哪些是系统专属无法搬进 APP 的部分。
