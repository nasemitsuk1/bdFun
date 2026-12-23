# 03 · 动画运动规格（可移植数学）

本文是接手 AI 的**唯一运动规格来源**。先把坐标、图层、时长、矩阵约定读清楚，再对照：

- 90° 几何的完整可移植实现：[`reference/RotationMath.kt`](reference/RotationMath.kt)（纯 Kotlin，已用 168 组黄金数据验证）
- 弹簧实现：[`reference/SpringInterpolator.kt`](reference/SpringInterpolator.kt)
- 图层合成与 180° 渲染：[`reference/RotationPreviewView.kt`](reference/RotationPreviewView.kt)
- 原始证据：[`evidence/decompiled/shell-ScreenRotationAnimationImpl.java`](evidence/decompiled/shell-ScreenRotationAnimationImpl.java) 的内嵌类 `ScreenRotationRotateAnimation`

本文所有数字对应 Xiaomi 17 / HyperOS 4.0.8 的 `1220×2656`。**换屏幕只需保持公式，把 stage 尺寸与 insets 换成目标设备。**

---

## 1. 坐标系与输入

### 1.1 Display 旋转值

使用 Android `Surface.ROTATION_*` 常量：

| 常量 | 值 |
|---|---:|
| `ROTATION_0` | 0 |
| `ROTATION_90` | 1 |
| `ROTATION_180` | 2 |
| `ROTATION_270` | 3 |

定义 `deltaRotation(from, to) = (to - from) & 3`。本文 `delta = deltaRotation(startRotation, endRotation)`：

- `delta==1`：正常 90° 顺时针方向（数值定义，物理方向以真机为准）；
- `delta==2`：180°；
- `delta==3`：反向 90°。

### 1.2 Stage

系统传给动画的宽高不是“当前屏幕宽高”，而是：

```text
stageW = min(startWidth, endWidth) = 短边 = 1220
stageH = max(startHeight, endHeight) = 长边 = 2656
```

所有裁剪锚点、旋转半径、位移都以 `(stageW, stageH)` 为坐标系，原点在左上角，x 向右、y 向下、单位 px。

图层最终显示在“**旋转后的逻辑屏幕**”：

- endRotation 为 1 或 3 → 输出画面是 `stageH × stageW`（2656×1220，横屏）；
- endRotation 为 0 或 2 → 输出画面是 `stageW × stageH`（1220×2656，竖屏）。

预览 APP 就是按这个帧渲染，所以 `0→1` 的第 0 帧看起来是“旧竖屏画面被横过来放在横屏帧里”。真实用户在转手机的过程中看到的是连续的世界坐标运动；在**新逻辑坐标系**里这就是正确的起始状态。

### 1.3 其它输入

| 输入 | 来源 | 用途 |
|---|---|---|
| `animationType` (0..5) | 白名单 | 选裁剪锚点/运动路径 |
| `layerType` (1/2/3) | 调用方 | 1=TYPE_APP 旧截图层；2=TYPE_BACKGROUND 新 APP 层；3=TYPE_SCREEN_SHOT 可选背景层 |
| `statusBarHeight` | `SystemBarUtils.getStatusBarHeight(context)` | type 1 `topVideo` 的竖向锚点 y；letterbox 修正 |
| `isLetterboxedForDisplayCutout` | Change | type 1/2/3 的 `horRed.x` 修正 |
| `startRedBounds` | Change，可空 | 应用/系统提供的真实内容区域覆盖默认锚点（见 §6） |
| `startRotation/endRotation` | Change | 运动方向、矩阵 |
| 起始 217ms 的状态（见 §2） | 动画时间 | 弹簧插值 `f=spring(t/485)` |

---

## 2. 时长、弹簧与采样

### 2.1 90° 旋转弹簧（485ms）

来自 `android.view.animation.SpringInterpolator`（`miui-framework.jar`），构造参数：

```text
damping ζ = 0.93
response r = 0.36  (秒)
mass m = 1
acceleration g = 0
initial x(0)=0, velocity v(0)=0, target xStar=1
```

公式：

```text
ω  = 2π / r
k  = ω² · m
c  = ζ · 2ω · m
p  = c / m
q  = k / m
xStar = 1            (一般式 -g/q + 1)
δ  = p² - 4q         (<0，欠阻尼)
α  = -p / 2
β  = sqrt(-δ) / 2
c1 = -1
c2 = (v0 - α·c1) / β = -α / β

x(t)  = e^(αt) · (c1·cos(βt) + c2·sin(βt)) + xStar
dx(t) = e^(αt) · ((c1·α + c2·β)·cos(βt) + (c2·α - c1·β)·sin(βt))
```

时长的原始算法（`solveDuration()` 的 `g == 0` 分支）是**浮点累加**：

```kotlin
var tr = 0f
while (true) {
    tr += 0.001f
    val x = x(tr); val dx = dx(tr)
    if (abs(x - 1.0) <= 5e-4 && dx <= 5e-4) break
}
durationMs = (tr * 1000.0).toLong().toInt()
inputScale = durationMs / 1000f
fun getInterpolation(input: Float): Float =
    if (input == 1f) 1f else x(inputScale * input).toFloat()
```

**必须用 `Float` 累加 `tr`**：double 会得到 486，原实现（以及真实时长）是 **485ms**。

`getInterpolation(p)` 的关键采样（输入 `p` = 动画已播放时间 / 485ms）：

| p | 输出 f |
|---:|---:|
| 0.00 | 0.000000 |
| 0.10 | 0.214229 |
| 0.25 | 0.652367 |
| 0.50 | 0.950313 |
| 0.75 | 0.996895 |
| 0.90 | 1.000080 |
| 1.00 | 1.000000 |

注意：

- 弹簧**会轻微过冲**（0.9 附近 f≈1.00008）。旋转角/位置在经过 `updateTransformation` 时会被 clamp 到 [-1,1]；但后续的缩放、裁剪计算使用**未 clamp 的插值 f**，所以最后几十毫秒仍有极轻微的缩放/裁切回弹。
- 这就是为什么不能简单用 cubic-bezier 近似整个 485ms；过冲和快速上升段会带来可见差异（尤其截图层的渐隐）。

### 2.2 渐隐弹簧（237ms）

参数 `damping=0.95, response=0.15`，算法同上，时长 **237ms**。采样：

| p（相对 237ms） | 输出 f |
|---:|---:|
| 0.00 | 0.000000 |
| 0.10 | 0.267736 |
| 0.25 | 0.730944 |
| 0.50 | 0.972574 |
| 0.75 | 0.998701 |
| 1.00 | 1.000000 |

**旧截图层不是在整个 485ms 内匀速淡出！**  
旧截图层叠了一个 `AlphaAnimation(1 → 0)`，它自己的时长是 237ms，其插值器同样是 `SpringInterpolator(0.95,0.15)`。因此以旋转时钟 `t` 计：

```text
alphaTime = clamp(t / 237ms, 0, 1)
alpha     = clamp(1 - alphaSpring.getInterpolation(alphaTime), 0, 1)
```

| 真实时间 t | 相对 alpha 时钟 | alpha（旧截图不透明度） |
|---:|---:|---:|
| 0ms | 0.000 | 1.000 |
| 24ms | 0.100 | 0.732 |
| 59ms | 0.250 | 0.269 |
| 119ms | 0.500 | 0.027 |
| 178ms | 0.750 | 0.001 |
| 237ms | 1.000 | 0.000 |

也就是说旧截图在约 **120ms** 时几乎看不见，之后 360ms 只剩新 APP 层在旋转/裁剪/回弹。这是本动画观感的关键之一，务必不要把它做成 485ms 线性渐隐。

### 2.3 180° 翻转（500ms / 低端 300ms）

180° 不读白名单；`delta == 2` 且 `mMiuiScreenRotationMode != 0` 时使用。默认时长：

```text
500ms；若 Build.IS_MIUI_LITE_VERSION 或 Build.getDeviceLevelForAnimation()==1 → 300ms
```

记 `p = elapsed / D`（0..1）：

```text
quartOut(u)  = 1 - (1-u)^4
sineInOut(u) = 0.5 - 0.5*cos(π*u)
```

- 旧截图层（exit）：
  - 旋转角：`rotationExit = -180° * quartOut(p)`（0 → -180°，围绕屏幕中心）
  - 渐隐：`alphaExit = 1 - quartOut(clamp(2p, 0, 1))`，前 D/2 完成渐隐
  - 缩放：同下
- 新界面（enter）：
  - 旋转角：`rotationEnter = 180° * (1 - quartOut(p))`（180° → 0°，围绕屏幕中心）
  - 缩放：同下
  - alpha = 1
- 缩放曲线（两层共用一套；围绕屏幕中心）：

```text
if p <= 1/3:
    scale = 1 + (0.94 - 1) * quartOut(p * 3)
else:
    scale = 0.94 + (1 - 0.94) * sineInOut((p - 1/3) * 1.5)
```

- 在 p=1/3 时 scale 恰好为 0.94；第一段为 QuartOut（减速压到 0.94），后 2/3 为 SineInOut（平滑回弹到 1）。
- 旧/新层的画面内容由各自截图/布局决定；exit 层在 p=0.5 时 alpha=0，之后只剩新层旋转回正。
- 原实现由 `AnimationSet` 组合 `RotateAnimation` + 两次 `ScaleAnimation`（phase1 时长 D/3、phase2 延迟 D/3 时长 2D/3）+ `AlphaAnimation` 完成，数值等价于上面的闭式公式。

---

## 3. 图层、矩阵与裁剪约定

### 3.1 图层顺序

从底到顶：

1. 可选的底层颜色/Surface（不在本规格主范围）；
2. **新界面层（TYPE_BACKGROUND=2）**：alpha 恒 1；
3. **旧截图层（TYPE_APP=1）**：带截图底层，alpha 按 §2.2 渐隐；
4. 可选的 color overlay（系统专用，不在本规格）。

在预览 APP 里可以直观看到：最先出现的是“旧截图 + 新界面”的叠加；旧截图渐隐后，旋转的主要视觉由新界面层承载。

### 3.2 旧截图的初始摆放（子层矩阵）

系统在 `DefaultTransitionHandler.startRotationAnimation` 中把旧截图 buffer 通过一个矩阵放进**旋转后的逻辑帧**。设 `startW×startH` 为旧帧大小，`endW×endH` 为新帧大小（旋转后的目标方向）：

```kotlin
val deltaChild = (startRotation - endRotation) & 3   // 注意与 delta 方向相反
Matrix().apply {
    when (deltaChild) {
        1 -> { setRotate(90f);  postTranslate(startH, 0) }
        2 -> { setRotate(180f); postTranslate(startW, startH) }
        3 -> { setRotate(270f); postTranslate(0, startW) }
        else -> {
            // 若 start/end 尺寸比不同：等比放大到 cover（scale = max(endW/startW, endH/startH)）
        }
    }
}
```

这一步把旧方向的截图映射到“新逻辑帧”里。例如 0→1 时它把旧竖屏图旋转到横屏帧全屏，正好等于用户转手机前的世界画面。

预览 APP 在 `rebuildScene()` 中用 `snapshotChildMatrix` 完成这一步，得到 `oldFrameBitmap`。

### 3.3 旧截图动画的“正向初始矩阵”

`ScreenRotationRotateAnimation.createScreenShotInitMatrix(originRotation, currentRotation)` 只在 `layerType == TYPE_APP` 时额外左乘：

```text
deltaInit = (currentRotation - originRotation) & 3
a = (originRotation 为 1 或 3) ? stageH : stageW
b = (originRotation 为 1 或 3) ? stageW : stageH

deltaInit == 1:  R(90°) · T(0, -a)
deltaInit == 2:  R(180°) · T(-a, -b)
deltaInit == 3:  R(270°) · T(-b, 0)
deltaInit == 0:  I
```

（在 Android Matrix API 中对应 `setRotate(deg); preTranslate(dx,dy)`。）

它的作用是让旧截图层在 t=0 时与“刚摆放好的旧帧”完全重合；例如 0→1 时它与动画矩阵相乘后 t=0 为恒等矩阵。

### 3.4 动画矩阵构造

`applyTransformation` 的矩阵调用顺序（原始代码）：

```java
matrix.setRotate(finalred.rotation);
matrix.preScale(xScale, yScale);
matrix.postTranslate(finalred.x + xOffset, finalred.y + yOffset);
```

等价于对点操作：

```text
M_anim = T(finalred.x + xOffset, finalred.y + yOffset) · R(finalred.rotation) · S(xScale, yScale)
```

（已用 Android 运行时 `android.graphics.Matrix` 在模拟器上确认 `setRotate → preScale → postTranslate` 的顺序语义。）

完整矩阵：

```text
新界面层:  M_enter = M_anim(enterFrame)
旧截图层:  M_exit  = M_forwardInit(origin,current) · M_anim(exitFrame)
```

### 3.5 裁剪（window crop）

每帧输出两个矩形：

```text
clip = (mLeft, mTop, mRigit, mBottom)   // 变量名沿用反编译拼写
```

- 裁剪坐标在**图层自己的局部坐标系**里，先裁剪，再应用矩阵；
- 裁剪矩形可以超出图层边界或为负值；与图层范围求交后，超出部分无内容；
- 渲染时对应 Android `SurfaceControl.Transaction.setWindowCrop(leash, clip)`；在 APP 内用 Canvas 时，应先 `concat(matrix)` 再 `clipRect(clip)` 再 `drawBitmap`。
- `mXOffset/mYOffset` 已经包含在 `M_anim` 的平移中，不要再单独加。

---

## 4. 90° 裁剪锚点（五种白名单动画）

### 4.1 默认锚点

由 `calculateRed()` 计算两个矩形 `verRed`、`horRed`。记：

```text
W = stageW = 1220
H = stageH = 2656
R = 1.7777778f       (=16/9)
S = statusBarHeight  (运行时值)
VW = W
VH = W / R ≈ 686.25
HW = W * R ≈ 2168.89
HH = W
```

当 `isLetterboxedForDisplayCutout == true` 时，type 1/2/3 的横向矩形 x 改为：

```text
horRed.x = ((H - S - HW) / 2) + S
```

否则 `horRed.x = (H - HW) / 2`。

| type | 名称 | `verRed`（x, y, w, h） | `horRed`（x, y, w, h） |
|---:|---|---|---|
| 1 | `topVideo` | `(0, S, VW, VH)` | `(xLetterbox, 0, HW, HH)` |
| 2 | `centerTopVideo` | `(0, (H - VH)*0.35, VW, VH)` | `(xLetterbox, 0, HW, HH)` |
| 3 | `centerVideo` | `(0, (H - VH)/2, VW, VH)` | `(xLetterbox, 0, HW, HH)` |
| 4 | `center` | `(0, (H - W)/2, W, W)` | `((H - W)/2, 0, W, W)` |
| 5 | `ui` | `(0, 0, W, W)` | `(0, 0, W, W)` |

数值（S 以实际运行时为准，下表给 S=120 的示例）：

| type | verRed | horRed |
|---|---|---|
| 1 | x=0, y=**S**, w=1220, h=686.25 | x=243.56（默认）或含 letterbox 修正, y=0, w=2168.89, h=1220 |
| 2 | x=0, y=(2656-686.25)*0.35=**689.8125**, w=1220, h=686.25 | 同 type 1 横向 |
| 3 | x=0, y=(2656-686.25)/2=**984.875**, w=1220, h=686.25 | 同 type 1 横向 |
| 4 | x=0, y=(2656-1220)/2=**718**, w=1220, h=1220 | x=**718**, y=0, w=1220, h=1220 |
| 5 | x=0, y=0, w=**1220**, h=**1220** | x=0, y=0, w=**1220**, h=**1220** |

重点：

- type 1 的竖屏视频起于**状态栏下方**（y=S），不是 y=0。
- type 2 的 35% 锚点是 `(H - VH) * 0.35`，即矩形顶部在 35% 处（约 y=690），不是中心在 35%。
- type 5 代码使用 `mStageW × mStageW`（1220×1220）而不是全屏 `1220×2656`；在最终矩阵里由于锚点比例/位置归一化，视觉上表现为全 UI 的满屏旋转。**复刻时照抄 stageW×stageW，不要改成全屏尺寸**，否则可能在其他宽高比或红框覆盖时产生差异。
- type 4 是普通手机未命中白名单时的默认类型。

### 4.2 可选的红框覆盖（`setContiguousRegion`）

若服务端 `WindowManagerService.setContiguousRegion(Rect)` 提供了非空有效区域，`setRedBounds(rect)` 会覆盖上述默认锚点。输入 `rect=(x,y,w,h)`：

- 目标方向是横屏（currentRotation 为 1 或 3）时：
  - `verRed = (x,y,w,h)`
  - 若 `w/h <= stageH/stageW`：
    - `horRed.width = (stageW / h) * w`
    - `horRed.height = stageW`
    - `horRed.x = (stageH - horRed.width)/2`, `y=0`
  - 否则：
    - `horRed.width = stageH`
    - `horRed.height = (stageH * h) / w`
    - `horRed.x=0`, `y=(stageW - horRed.height)/2`
- 目标方向是竖屏（currentRotation 为 0 或 2）时：
  - `horRed = (x,y,w,h)`
  - 若 `w/h >= stageW/stageH`：
    - `verRed.width = stageW`
    - `verRed.height = (stageW / w) * h`
    - `verRed.y = (stageH - verRed.height)/2`
  - 否则：
    - `verRed.height = stageH`
    - `verRed.width = (stageH * w) / h`
    - `verRed.x = (stageW - verRed.width)/2`

默认（没有应用调用）不会走这里。复刻主路线可以先忽略，但若目标 APP 的“视频真实区域”不是 16:9 顶置/居中，或者你想让锚点精确贴合实际播放区，则可以在 APP 内直接构造对应的 `verRed/horRed`。

---

## 5. 旋转路径与逐层变换

### 5.1 旋转路径 `updateTransformation(f)`

输入 `f` 是 485ms 弹簧的插值输出（可能略大于 1）。

```kotlin
var value = f
val o = originRotation; val c = currentRotation
when {
    (o == 3 && c == 0) || (o == 1 && c == 2) -> value -= 1f
    (o == 0 && c == 3) || (o == 2 && c == 1) -> value = -value
    (o == 1 && c == 0) || (o == 3 && c == 2) -> value = 1f - value
}
val v = value.coerceIn(-1f, 1f)
val radiusMax = sqrt(2f) * (stageH / 2f - stageW / 2f)   // = 1015.2 px (1220x2656)
val (px, py) = if (v >= 0f) {
    calPoint(abs(v), 0f, radiusMax, 225f, 135f)
} else {
    calPoint(abs(v), 0f, radiusMax, -135f, -45f)
}
val f2 = (if (v >= 0f) 90f else -90f) * abs(v)
val (rx, ry) = rotate(-stageW/2f, -stageH/2f, f2)
red = MovieClip(x = px + rx, y = py + ry, rotation = f2)
```

其中：

```text
lerp(f, a, b) = a + (b - a) * f
calPoint(f, base, end, a0, a1):
    radius = lerp(f, base, end)
    angle  = lerp(f, a0, a1)
    x = cos(angle) * radius + stageW/2
    y = stageH/2 - radius * sin(angle)

rotate(x, y, deg):
    x' = cos(deg)*x - sin(deg)*y
    y' = cos(deg)*y + sin(deg)*x
```

然后把 `red` 映射到 `finalred`（下表列出所有 90° 方向；其它组合保持初值/不用于 90°）：

| origin → current | `finalred.rotation` | `finalred.x` | `finalred.y` |
|---|---|---|---|
| 3→0, 1→2, 1→0, 3→2 | `red.rotation` | `red.x` | `red.y` |
| 0→3, 2→1 | `red.rotation + 90°` | `stageH - red.y` | `red.x` |
| 0→1, 2→3 | `red.rotation - 90°` | `red.y` | `stageW - red.x` |

运动路径的直觉：`calPoint` 让旋转中心沿四分之一圆弧（半径 `sqrt(2)*(H-W)/2`）移动，`rotate` 负责围绕中心的自转；不同 origin/current 通过 90° 翻转和坐标置换归一化到同一套计算，因此 8 个方向都可复用。

### 5.2 逐层缩放/裁剪 `updateEachLayerTransform(f)`

输入**原始**弹簧输出 f（不要 clamp），先算：

```text
dW = (lerp(f, stageW, stageH)).toInt()   // 1220 → 2656
dH = (lerp(f, stageH, stageW)).toInt()   // 2656 → 1220
d  = finalRed.rotation
```

按以下条件分支（**完整逐行公式见 `reference/RotationMath.kt` 的 `updateEachLayerTransform`，所有括号、符号、整型截断均与反编译一致**）：

1. **目标方向是竖屏**（`currentRotation` 为 0 或 2）：
   - 锚点为空的兜底分支（例如 animationType=0，或锚点被清空），按 layerType=1/2/3 做简化缩放/居中裁剪；
   - 锚点非空时：
     - layerType=1（旧截图）：`xScale = verRed.w/ horRed.w * v5`，`yScale = verRed.h / horRed.h * v6`，左/上裁剪和 `xOffset,yOffset` 由 `p7..p10` 与 `sqrt((yScale*cos d)^2 + (sin d*xScale)^2)` 求得；
     - layerType=2（新界面）：`xScale = v5`、`yScale = v6`，裁剪与偏移由 `verRed/horRed` 的相对位置（`p8,p10`）求得；
     - layerType=3：裁剪直接取 `(0,0,dH,dW)`。
2. **目标方向是横屏**（`currentRotation` 为 1 或 3）：
   - 兜底分支同理；
   - 锚点非空时：
     - layerType=1：`xScale = v14`、`yScale = v15`，根据 `d >= 0` 决定 left 的减/不加项；top/right/bottom 由 v2/v3 公式算；
     - layerType=2：`yScale = verRed.h*v15 / horRed.h`、`xScale = verRed.w*v14 / horRed.w`，用 `sqrt((cos d*xScale)^2 + (sin d*yScale)^2)` 修正裁剪与偏移；
     - layerType=3：裁剪取 `(0,0,dW,dH)`。

其中：

```text
v5  = lerp(f, horRed.w / verRed.w, 1)
v6  = lerp(f, horRed.h / verRed.h, 1)
v14 = lerp(f, 1, horRed.w / verRed.w)
v15 = lerp(f, 1, horRed.h / verRed.h)
tmpX = horRed.x - (verRed.x * horRed.w / verRed.w)
tmpY = (verRed.y * horRed.h / verRed.h) - horRed.y
p7  = cos(d) * lerp(f, tmpX, 0)
p8  = sin(d) * lerp(f, tmpY, 0) + p7
p9  = sin(d) * lerp(f, tmpX, 0)
p10 = p9 - cos(d) * lerp(f, tmpY, 0)
```

不要求手抄全部公式；接手时**直接移植 `reference/RotationMath.kt`**，并保留它的 168 组黄金单元测试。

### 5.3 关键变量约定汇总

| 变量 | 含义 |
|---|---|
| `v2/dW` | 随 f 从 stageW 线性到 stageH 的“动画宽度” |
| `v3/dH` | 随 f 从 stageH 线性到 stageW 的“动画高度” |
| `v5/v6` | 锚点宽/高比例从 `hor/ver` 初始比过渡到 1 |
| `v14/v15` | 锚点宽/高比例从 1 过渡到 `hor/ver` |
| `v16/v17/v18/v19`（原 `p16..p19`） | 锚点相对位置的线性插值结果，用于平移偏移 |
| `left,top,right,bottom` | 输出裁剪矩形（变量名 `mRigit` 是源码拼写，不是笔误） |

### 5.4 整型与浮点注意

- `(int)` 截断：`dW/dH`、`left/top/right/bottom` 均是 `Float.toInt()`（向零截断）。预览实现已复刻，与原始对比需要保留。
- 角度计算用度 → 弧度：`deg * 0.017453292519943295`，`Math.cos/sin`。
- `radiusMax = sqrt(2f) * (stageH/2f - stageW/2f)`。在 1220×2656 下 ≈ 1015.19 px。
- Spring 输出可能 >1；`updateTransformation` 里 clamp 到 ±1，`updateEachLayerTransform` 里不 clamp。不要“顺手统一 clamp”。

---

## 6. 可运行例子（0→1，type 1 topVideo，S=120）

动画时钟 `p` 是 [0,1]，`elapsed = p * 485ms`，`f = spring(p)`。下面数值来自 `RotationMath.kt` 的同一实现（对应 `reference` 单测）：

| p | f | 层 | rotation | tx | ty | scaleX=scaleY | clip (l,t,r,b) |
|---:|---:|---|---:|---:|---:|---:|---|
| 0.25 | 0.65237 | exit(1) | -31.287° | 23.5 | 234.0 | 1.5074 | (92,-158,1232,1272) |
| 0.25 | 0.65237 | enter(2) | -31.287° | -59.0 | 495.8 | 0.8479 | (56,-49,2598,1978) |
| 0.50 | 0.95031 | exit(1) | -4.472° | 204.2 | -153.1 | 1.7391 | (116,-231,858,1254) |
| 0.50 | 0.95031 | enter(2) | -4.472° | -17.1 | 73.5 | 0.9783 | (6,-6,2647,1313) |
| 0.75 | 0.99689 | exit(1) | -0.279° | 241.0 | -209.6 | 1.7754 | (119,-242,808,1251) |
| 0.75 | 0.99689 | enter(2) | -0.279° | -1.2 | 4.6 | 0.9986 | (0,0,2654,1225) |

注意这些数值里 `rotation` 只到 -31°（p=0.25）是因为弹簧上升极快：p=0.25（121ms）时 f 已是 0.652；该时刻旧截图 alpha 已≈0（见 §2.2）。
`M_exit` 还要左乘 §3.3 的 `M_forwardInit`；上表的 exit 行是 `M_anim` 的 `finalRed` 和 `xOffset/yOffset`，不是最终矩阵。

同类型 1/2/3 在 p=0.5 的 exit/enter 矩阵数据可以从单测或预览 APP 的“数据”开关直接观察；全部黄金值在 `app/src/test/.../RotationMathTest.kt`。

---

## 7. 所有 90° 方向

`updateTransformation` 的归一化覆盖 8 个方向：

```text
0→1, 1→2, 2→3, 3→0        (delta=1)
0→3, 3→2, 2→1, 1→0        (delta=3)
```

预览 APP 的“方向”只暴露实际常用 4 组：`0→1`、`0→3`、`1→0`、`3→0`；其它四组与这四组在代码中走同一映射，参考实现支持任意 0..3 的 origin/current（见 `RotationMath.kt` 的归一化条件与 `finalRed` 表）。

`calculateRed` 只依赖 `animationType` 与 stage 尺寸；`setRedBounds` 依赖 `currentRotation` 是否横屏；其余都按表处理。

---

## 8. 180° 之外的额外系统路径（不在预览实现内）

### 8.1 `mAnimHint` 1/2 的 framework 资源动画

见 `01` §4.4；不是白名单五类。若目标 APP 在旋转时还开启了系统相机/某些框架动画提示，才可能触发。

### 8.2 AOSP 兜底 `screen_rotate_*`

`mode==0` 时按 delta 使用 `screen_rotate_plus_90_enter/exit`、`screen_rotate_minus_90_enter/exit`、`screen_rotate_180_enter/exit`、`rotation_animation_jump_exit` 等 XML 动画。资源 ID 见 `data/extracted-constants.json`。这些是 AOSP 的缩放+裁剪+渐隐资源，不是 MIUI 五类；若需要，直接从 `framework-res.apk` 提取 XML 即可。

### 8.3 Legacy 90° 物理弹簧动画

在 `com.android.wm.shell.common.transition.OriginalScreenRotationAnimation` 与服务端同名类中保留：

- 90° enter/exit 由 `RotateAnimation(±90°)` + `ClipRectAnimation`/`ShotClipAnimation` + `ScaleAnimation` + `ScreenScaleAnimation` + Alpha 组成；
- 关键常量：`SCALE_FACTOR=0.94`，`PhysicBasedInterpolator`，资源读取 `mLongDuration/mMiddleDuration/mShortDuration/mScaleDuration/mScaleDelayTime/mAlphaDuration/mShortAlphaDuration/mScaleFactor/mEnableRotationAnimation`；
- 在当前 HyperOS 4.0.8 的普通 90° 分支里，Shell 入口实际使用 `ScreenRotationAnimationImpl` 的五类动画，未走这套 legacy；它主要用于兼容/旧模式/`mAnimHint` 等分支。**未确认其资源值，不建议以此作为产品规格。**

### 8.4 Hover / 多窗口 / 圆角数组

- Hover：`getHoverAnimationResource()` 返回 4 个整数资源 ID 中的两个，`DefaultTransitionHandler` 在 `isHoverModeAnimation()` 时加载；不是主场景。
- 多窗口/letterbox：`mIsMultiWindowMode`、`mIsLetterboxedForDisplayCutout`、状态栏高度在锚点与裁剪公式中生效；预览默认全屏非 letterboxed。
- 圆角：见 `01` §7；预览未做。

---

## 9. 验证清单（接手实现阶段）

1. 用 `reference/SpringInterpolator.kt` 对 485ms/237ms 以及采样表做单测。
2. 用 `reference/RotationMath.kt` 跑 168 组黄金用例（`RotationMathTest.kt`）。
3. 在预览 APP 中对比 5 种类型、180°、四个方向；拖动时间轴确认 59ms 时旧截图 alpha≈0.269，119ms 时≈0.027。
4. 真机上与白名单视频 APP（如 Bilibili/QQ 视频）的系统旋转录屏并排比：
   - 旧截图何时消失（应约 120ms 内几乎不可见）；
   - 旋转角的最快上升段；
   - 结束时 0.94 回弹（180°）与 90° 的最终 settle；
   - `topVideo` 的旧视频区域是否从状态栏下方开始。
5. 若目标屏幕不是 1220×2656：替换 stage 尺寸、密度、状态栏高度，再重新生成黄金值；不要把 1220/2656 写死在公式外的逻辑里。

