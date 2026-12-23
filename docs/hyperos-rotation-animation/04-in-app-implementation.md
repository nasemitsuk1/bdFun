# 04 · 在普通 APP 内实现：可行路线、边界与伪代码

本文回答：**不靠系统白名单、不改变 Display 方向，怎么把这套动画做进自己的 APP。**
前提结论来自 `01`：只要 Display 真的旋转，系统自己的旋转动画就会触发，普通 APP 没有公开 API 关闭它。因此“自定义动画 + 不叠加系统动画”的路线只能是 **Activity 保持当前（竖屏）方向，APP 自己模拟横屏全屏**。

---

## 1. 路线选择：先决定“系统方向怎么处理”

| 方案 | 系统旋转动画 | 自定义动画 | 结论 |
|---|---|---|---|
| A. 正常调用 `setRequestedOrientation(LANDSCAPE)` / 允许自动旋转 | 必然触发 WM Shell 动画（未命中白名单是系统的 `center`） | 无控制权，会叠加或无意义 | 不能得到“只播我们的动画” |
| B. 试图改系统动画倍率 / `configChanges` / `overridePendingTransition` 屏蔽 | 无效：`configChanges` 只防重建；`overridePendingTransition` 只管 Activity 开关；系统动画倍率是系统设置 | — | 不可行（普通 APP） |
| C. 系统签名 / root / LSPosed hook WM Shell 或白名单 | 可改，但依赖特殊设备环境，无法作为普通 APP 分发 | 可调系统实现 | 仅实验/自用；不属于本文推荐路线 |
| D. **Activity 锁定竖屏，不改变 Display 方向；APP 内部模拟横屏并播放自绘动画** | **不触发** | 完全可控 | **推荐，也是预览 APP 的路线** |

方案 D 中“模拟横屏”包含两个独立部分：

1. **转场动画（约 0.5 秒）**：旧竖屏快照 + 新横屏画面两层，用 `03` 的数学。
2. **稳态全屏播放**：把横屏尺寸（如 2656×1220）的播放器界面放进一个旋转 90° 的容器里，持续显示；系统方向仍是竖屏。

下面把这两部分拆开说明。

---

## 2. 推荐实施阶梯

### 2.1 第一阶段（推荐先做）：双快照转场 → 切换实时界面

视觉最可控、对现有播放器影响最小、最适合先验证“动画对不对”：

1. 用户把手机物理旋转 90°（通过 `OrientationEventListener` 或传感器检测），但 **Activity 始终 `screenOrientation="portrait"`**。
2. 在竖屏窗口里准备目标横屏界面（可以是同一个播放器页的横屏布局，尺寸 `2656×1220`，按 90° 旋转装入 `1220×2656` 窗口；见 §3）。
3. 动画开始时捕获两张图：
   - **旧图**：当前竖屏窗口内容（`PixelCopy` 或离屏 `View.draw`）；
   - **新图**：目标横屏界面（可先离屏绘制/绑定后截一张，或直接用第 2 步已布局的容器快照）。
4. 用 `03` 的 5 类/180° 数学，在 `1220×2656` 的覆盖层上逐帧绘制两张位图（合成顺序：新图在下、旧图在上且渐隐）。
5. 动画结束后移除覆盖层与两张 Bitmap，切换到第 2 步准备好的实时横屏容器；视频的音频在转场期间可以继续播放，新图可以是固定的视频帧。

优点：

- 与系统动画的**视觉**最接近；不需要把 `SurfaceView` 强行塞进旋转矩阵里；
- 只要实现 `RotationMath.kt` + 两个 `drawBitmap`，即可复用参考代码；
- 稳态时动画 Bitmap 已释放，播放功耗只由最终播放器决定。

代价/注意：

- 转场期间新画面是静态快照（视频画面冻结 ≤ 0.5 秒）；如果用户能感知到，需要方案 2。
- 需要一次性调用 `PixelCopy`/`View.draw`，约 13MB×2 的临时位图，注意及时释放。
- 若旧/新快照包含系统状态栏/导航栏，而最终容器是沉浸式全屏，边界要对齐；建议统一把“APP 内容区域”作为 stage（不含系统栏），或把系统栏也纳入快照并在动画期间隐藏/恢复，见 §5。

### 2.2 第二阶段（体验更好）：旧快照 + 实时横屏容器

如果产品要求转场中视频也保持运动/不冻结：

- 新层不再用一张 Bitmap，而是第 2 步的**实时横屏播放器容器**。每帧只更新该容器的 `graphicsLayer`/View 变换（`rotationZ, scaleX, scaleY, translationX, translationY`）和裁剪（通过父容器的 `clipRect`/自定义绘制实现），不是逐帧重新布局或拷贝。
- 旧层仍是渐隐快照。
- 涉及到 `SurfaceView` / `TextureView` 时，逐帧旋转的兼容性必须真机验证（见 `05`）。

降级策略：如果实时新层的变换在某些设备上不同步/闪烁，自动退回 2.1 的双快照方案，至少保证旧快照的旋转/渐隐视觉一致。

---

## 3. 虚拟横屏容器（稳态全屏）怎么搭

目标：在 Activity 保持竖屏（比如 1220×2656）时，让用户横向看手机时看到正向的 2656×1220 播放界面。

### 3.1 坐标关系

```text
系统窗口（竖屏）: 宽 W=1220, 高 H=2656
横屏内容容器:      宽 H=2656, 高 W=1220

把横屏容器旋转 90°（方向视传感器决定 +90 或 -90）后，映射回竖屏窗口：
  - 旋转中心在容器中心
  - 必要时做平移使中心对齐窗口中心
```

示例（伪代码，方向符号需按实际传感器定义与机型验证）：

```kotlin
// 横屏根容器：布局尺寸固定为 2656 x 1220（px；Compose 用 dp 转换）
landscapeRoot.layoutParams = FrameLayout.LayoutParams(H, W)
landscapeRoot.pivotX = H / 2f
landscapeRoot.pivotY = W / 2f
landscapeRoot.rotation = 90f          // 或 -90f，取决于物理旋转方向与传感器读数
landscapeRoot.translationX = (W - H) / 2f
landscapeRoot.translationY = (H - W) / 2f
// 父容器 1220x2656，clipChildren = true
```

Compose 等价思路：

```kotlin
Box(Modifier.fillMaxSize().clipToBounds()) {
    Box(
        Modifier
            .requiredSize(landscapeWidthDp, landscapeHeightDp)
            .align(Alignment.Center)
            .graphicsLayer { rotationZ = 90f }
    ) {
        // 正常按横屏 2656x1220 布局的播放器 UI
    }
}
```

- 方向：`OrientationEventListener` 的 azimuth（或 `SensorManager` 旋转矢量）给出物理旋转；竖屏为 PORTRAIT，物理顺时针/逆时针 90° 对应把容器设 +90/-90。不要用 Display rotation（它不会变，因为 Activity 锁竖屏）。
- 容器内所有 UI（播放控制、弹幕、进度条）按横屏尺寸正常布局，整体由 GPU 层旋转。
- Android 的触摸命中会按 View 的旋转矩阵逆变换到容器内；Compose `graphicsLayer` 也参与命中测试。如遇到输入/手势问题，可自定义 pointerInput 将坐标逆旋转后分发。
- 沉浸式：用 `WindowInsetsController.hide(WindowInsets.Type.systemBars())` + `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE` 隐藏竖屏状态栏/导航栏。系统栏是竖屏坐标系的一部分；隐藏后用户横向看就是完整全屏。

### 3.2 为什么不直接把 Activity 声明为 `sensorLandscape`？

那会改变 Display 方向，触发系统旋转动画，等于回到方案 A。虚拟横屏容器是“窗口不转、内容转”。

### 3.3 触摸/返回键/无障碍

- 上述旋转容器会自动把触摸点映射到横屏 UI；
- 动画期间建议在根布局上放一个透明拦截层，消费全部触摸（系统旋转期间也是不可交互的）；
- 返回手势：系统手势导航仍按竖屏物理屏幕边缘触发；横屏视觉下用户可能期待从“视觉底部”返回。产品上可接受系统行为，或用 `OnBackInvokedCallback` 统一处理返回；
- TalkBack/键盘焦点：整个容器旋转后，无障碍焦点顺序仍按逻辑布局（横屏内容）走；对使用 TalkBack 的用户建议直接跳到终态或缩短动画，避免视觉-焦点不一致。

---

## 4. 动画层具体实现

### 4.1 状态机（推荐）

```text
IDLE
  │ 物理旋转超过阈值（如 45°）且当前允许横屏
  ▼
PREPARING  — 建立横屏容器、等一帧布局完成、取新旧快照/初始化新层
  ▼
ANIMATING  — 485ms（或 180° 500ms），每帧根据 elapsed 算 spring / frame
  ├─ 完成 ─▶ SWITCHING（显示实时横屏容器、移除覆盖层）─▶ LANDSCAPE
  ├─ 用户转回/按返回/切后台/来电 ─▶ CANCEL（按当前进度落到对应端或直接显示旧界面）
  ▼
LANDSCAPE（稳态播放）
  │ 物理转回竖屏 / 用户退出全屏
  ▼
ANIMATING（反向；type 通常用 4 center 或与进入相同的类型，按产品定义）
  ▼
IDLE
```

建议约束：

- 动画最长 500ms（若遵循系统，还可受系统动画倍率/无障碍影响，见 §6）；
- 动画期间禁止新动画启动；重复物理旋转只更新目标方向，不重入；
- `PREPARING` 若超过 ~16~32ms 没准备好，可丢弃动画直接切终态（避免卡顿感）；
- 失败/异常一律回退到无动画切换。

### 4.2 每帧计算

直接复用 `reference/RotationMath.kt` 和 `SpringInterpolator.kt`：

```kotlin
val spring = SpringInterpolator(0.93f, 0.36f)       // durationMs = 485
val alphaSpring = SpringInterpolator(0.95f, 0.15f)  // durationMs = 237

// 提前创建并 configure 一次，不要在帧循环里 new
val exitMath  = RotationLayerMath(stageW, stageH, startRot, endRot, TYPE_APP)
    .apply { configure(type, statusBarHeight, letterboxed) }
val enterMath = RotationLayerMath(stageW, stageH, startRot, endRot, TYPE_BACKGROUND)
    .apply { configure(type, statusBarHeight, letterboxed) }

fun onFrame(elapsedMs: Float) {
    val p = (elapsedMs / spring.durationMs).coerceIn(0f, 1f)
    val f = spring.getInterpolation(p)

    val exitFrame  = exitMath.compute(f)
    val enterFrame = enterMath.compute(f)

    val alphaPos = (elapsedMs / alphaSpring.durationMs).coerceIn(0f, 1f)
    val alpha = (1f - alphaSpring.getInterpolation(alphaPos)).coerceIn(0f, 1f)

    // 绘制：先 enter，再 exit（exit 带 alpha）
    // enter: matrix = animMatrix(enterFrame)，clip = enterFrame.clip*
    // exit : matrix = animMatrix(exitFrame) 再 postConcat(forwardInit(startRot,endRot))，clip = exitFrame.clip*
}
```

关键实现点：

- `RotationLayerMath` 实例只创建一次并复用（`configure` 也一次）；我们的 Kotlin 参考实现是纯计算对象，每帧 `compute(f)` 只更新几十个 float。
- 真实帧循环用 `Choreographer` 或 `ValueAnimator` 驱动；`elapsed` 用 `System.nanoTime()` 或动画器当前播放时间，不要依赖帧率假设。
- `skip = elapsed >= duration` 时直接切终态；如果系统动画倍率/无障碍为 0，直接跳终态。
- `exitFrame.clip*` 是整型裁剪，绘制时传给 `Canvas.clipRect` 或 `SurfaceControl.Transaction.setWindowCrop`。

### 4.3 Android Canvas 绘制两张位图的顺序

```kotlin
fun draw(canvas: Canvas) {
    // 1) 新界面/新快照（底层）
    canvas.save()
    canvas.concat(enterMatrix)              // T * R * S
    canvas.clipRect(enter.clip)             // 局部坐标裁剪
    canvas.drawBitmap(newBitmap, 0f, 0f, paint)
    canvas.restore()

    // 2) 旧竖屏快照（上层，已按 snapshotChildMatrix 放入新逻辑帧）
    canvas.save()
    canvas.concat(exitMatrixWithForwardInit) // forwardInit * T * R * S
    canvas.clipRect(exit.clip)
    paint.alpha = (alpha * 255).roundToInt()
    canvas.drawBitmap(oldFrameBitmap, 0f, 0f, paint)
    canvas.restore()
}
```

- `oldFrameBitmap` 是旧竖屏截图经 `snapshotChildMatrix(startW,startH,startRot,endRot)` 放入“新逻辑帧尺寸”（如 2656×1220）后的图，尺寸等于目标帧。
- 参考实现把整个逻辑帧缩放 fit 到预览卡片内；生产实现应把 `stageW/stageH` 直接取实际像素（或统一 dp→px 比例），不要混用 preview 的缩放。
- Compose 可用 `Canvas` + `withTransform` 绘制两张 `ImageBitmap`，或者 `graphicsLayer` 配合；要保证裁剪在**变换后的局部坐标**里做（和 `03` §3.5 一致）。
- Canvas 硬件加速对带 alpha 的整屏大位图 draw 是 GPU 纹理采样；不要用软件层（`LAYER_TYPE_SOFTWARE`）旋转整屏大图，否则会走 CPU。

### 4.4 快照获取

系统用的是 Display 截图；APP 内推荐：

| 方式 | 说明 |
|---|---|
| `PixelCopy.request(window, ...)`（API 26+） | 截取窗口当前 GPU 内容，不用像 `View.draw` 那样重绘整个层级；对 SurfaceView 内容是否能截到取决于 SurfaceView 的显示内容/窗口；通常可抓到窗口内视频画面或黑块，需要真机测试 |
| `View.draw(Canvas)` 到 `Bitmap` | 对 Compose/普通 View 都能得到可控结果，但在 UI 线程重绘整棵树；Compose 的 graphicsLayer 内容可能被录制/重放，需确认是绘制指令而非实时视频 |
| 独立离屏渲染 | 为“新横屏界面”离屏 layout/draw 一张；确保与最终实时界面布局一致，需要测量/布局一次 |

建议：

- 旧快照 = `PixelCopy`（失败回退 `view.draw`）；新快照 = 横屏容器离屏绘制/或 PixelCopy。
- 两张 Bitmap 放在 `ARGB_8888`；如果设备内存紧张，可用 `RGB_565`（颜色略损）或在宽高上降采样到 0.5×，然后矩阵/裁剪按相同比例缩放；但不要改 stage 坐标系单位混用（要么统一 px 要么统一缩放因子）。
- 截图可能包含状态栏/导航栏（若未配合沉浸式），需要在动画开始前隐藏系统栏或明确将其作为内容一部分处理；不要出现“旧图有状态栏、新图没有”的跳变。

---

## 5. 系统栏、Insets 与边界情况

- 竖屏状态栏高度：`03` 的 type 1/2/3 锚点使用系统 `statusBarHeight`。如果 APP 在动画开始前已隐藏状态栏，这个值仍应取系统为该旋转场景计算的值（在 Xiaomi 17 上运行时取 `SystemBarUtils.getStatusBarHeight(context)` 的公开近似：资源 `status_bar_height` 或 WindowInsets；见 `06` 的不确定项）。纯 APP 内复刻也可以按自己的“内容区域”重新定义 `statusBarHeight`，但要意识到这与系统不完全一致。
- `isLetterboxedForDisplayCutout`：普通全屏 APP 为 false；只有目标 APP 内容被 letterbox 时才有差异。
- 若横屏容器进入沉浸式，动画前/后系统栏显隐会引起一次布局变化，建议：
  1. 先进入沉浸式（隐藏系统栏）并等一帧稳定；
  2. 再截旧图/做动画；
  3. 退出时先恢复系统栏或保持沉浸直到用户退出全屏，避免“截图里有栏、实时界面没有”的闪动。
- 多窗口/PiP/分屏：本文主路线只覆盖全屏单窗口；多窗口下不改变 Display 方向，系统本身也不会触发旋转动画，但你的容器可能只占一部分窗口，需要按容器尺寸重新算 stage 与裁剪；建议首版直接禁用/跳过动画。
- 折叠屏/平板：本地白名单在 `sw600dp` 下为空，默认类型 0；如果后续支持，需要单独验证 `needDefaultRotationAnimation` 的展开/折叠状态与 WindowManager 的旋转策略。首版可按手机行为处理并标注限制。

---

## 6. 动画倍率、减弱动画与无障碍

- 系统侧动画会被 animator duration scale 缩放（Shell 对所有动画 `scaleCurrentDuration(...)`；并 `restrictDuration(1500)` 上限）。
- APP 内自绘建议：

```kotlin
val animatorScale = Settings.Global.getFloat(
    contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
)
if (animatorScale == 0f || reduceMotionEnabled) {
    // 跳过动画，直接切换
} else {
    // progress = elapsedMs / (485f * animatorScale)
}
```

- 注意 `ValueAnimator` 会自动受系统设置影响，但自定义 `Choreographer` 循环不会；应显式读取。也可用 `ValueAnimator.areAnimatorsEnabled()`（API 26+）/无障碍“移除动画”偏好。
- 动画时长被缩短时，**不要**把系统时长 485 硬编码成缩放后的字段；而是让 `progress = elapsed / (485 * scale)`，或直接按缩放后的 duration 运行同一曲线。

---

## 7. 取消、反向与异常

- 反向旋转：如果动画进行到一半用户又转回，建议：
  - 简单方案：取消当前动画，直接切到当前物理方向对应的终态（不强行反播半截）；
  - 精致方案：用当前视觉状态作为新的起点重新构造反向动画（需要能对当前矩阵/快照状态求逆，复杂度高，首版不建议）。
- 返回/Home/来电/锁屏：取消动画并立刻切终态，或保持旧界面；不要在半透明旧图上叠加其他系统 UI。
- 配置变化：Activity 锁竖屏后系统不会因物理旋转重建 Activity；键盘、多窗口等其它配置变化仍按正常方式处理。不要误以为必须用 `configChanges` 才能阻止重建（真正阻止系统旋转动画的不是它，而是锁定竖屏）。
- 内存：`Bitmap.recycle()` 后不要再被 `draw` 引用；在 `onDestroy` 一定取消回调并释放。

---

## 8. 与 bdFun 的集成建议（面向接手 AI）

bdFun 是 Jetpack Compose + Media3/ExoPlayer 的项目。建议先做一个独立 `RotationOverlay`（纯 Compose/Android View，不依赖业务）：

- 纯数学部分：直接放 `RotationMath.kt`、`SpringInterpolator.kt`（包名按 bdFun 规范调整，且遵循项目“纯逻辑必须有 JVM 单元测试”的规则）。
- 覆盖层：输入两个 `ImageBitmap`（或 `Bitmap`）以及 `RotationScene`，用 `Canvas`/`graphicsLayer` 绘制，0.5s 后回调完成。
- 播放器接入：先做 `04 §2.1` 的双快照方案：
  - `OrientationEventListener` 监听物理旋转（因为屏幕锁竖屏，sensor 仍会变）；
  - 在竖屏 Activity 内构造“横屏布局容器”（可复用现有 `VideoPlayer` 的全屏布局，只是外层旋转 90°）；
  - 进入全屏时：隐藏系统栏 → 等布局 → 截图旧/新 → 播放动画 → 切实时容器；
  - 退出时反向执行。
- 现有 bdFun 的“旋转、画中画、后台播放”是敏感点（见仓库 AGENTS.md §5.4）：不要在这一轮顺手改 PiP/后台播放逻辑；如果新增自绘旋转，先确保与现有全屏/退出/后台切换状态不冲突，并单独验证。
- 不要在 bdFun 的已有 `FullscreenChrome` 等组件里硬编码本动画；先封装为独立的 `RotationTransitionOverlay` 组件。

---

## 9. 最小验收标准

- 系统显示方向始终保持 `ROTATION_0`（或目标竖屏方向），旋转手机 90° 时 `Display.rotation` 不变；
- 视觉：0~120ms 旧截图按弹簧快速渐隐，同时新界面按 485ms 弹簧旋转、裁剪、缩放并 settle；
- 180°：0.94 缩放中值、1/3 时间点、旧图在前 1/2 渐隐；
- 动画期间触摸被屏蔽；结束后触摸映射正确；
- 取消/异常/后台切换不留下覆盖层/位图泄漏；
- 稳态全屏播放期间，没有仍挂在屏幕上的全屏动画层或渐变覆层；
- 在目标真机（Xiaomi 17）上验证 4 种常用方向、5 种 type、180° 与系统动画观感对照。
