# 05 · 性能与功耗：动画瞬时成本、播放稳态、系统原生横屏 vs APP 内模拟

> 这一篇专门回答用户提出的问题：**“如果不改系统方向、在 APP 内自己模拟横屏，播放阶段的功耗会不会比系统真正横屏更高？”**
>
> 结论先行：**系统原生横屏本身不会因为“系统旋转了”而更省电。两者解码同一路视频、点亮完全相同的物理像素。稳态功耗差异来自合成路径，而不是旋转这个动作。**  
> 模拟横屏若保持 `SurfaceView` 走硬件叠加层，可以接近原生；若被迫走 GPU Client Composition 或使用 `TextureView`，则可能更耗电、发热更高。必须真机实测，不能用 MuMu 的结论。

---

## 1. 先把成本分成三段

| 阶段 | 时长 | 成本性质 | 说明 |
|---|---|---|---|
| 1. 准备（截图、布局横屏容器） | 1~2 帧 | 一次性 CPU/GPU/内存 | 旧图快照、新图快照或新容器首帧；约 13~26MB Bitmap |
| 2. 旋转动画 | 485ms（180° 为 500ms） | 短时 GPU 合成/绘制 + 极少量数学 | 每帧 2 个全屏纹理/图层变换 + 旧图 alpha 渐隐；0.5s 的高出常规负载 |
| 3. 稳态播放 | 用户观看的分钟/小时级 | 解码 + 面板 + 合成 + 声音 | **用户真正关心的功耗主体**；与动画无关，取决于最终用哪种 Surface/合成路径 |

用户问的“系统全屏播放会不会功耗更低”主要落在第 3 阶段；但第 1、2 阶段也可能带来 2~13MB 的临时内存和短时 GPU 峰值，需要一并管理。

---

## 2. 第 3 阶段：系统原生横屏 vs APP 内模拟的真实差别

### 2.1 相同点

- **面板扫描与像素量相同**：手机物理面板始终是 1220×2656。系统横屏只是逻辑画面旋转 90° 输出；模拟横屏是竖屏窗口里把内容旋转 90°。看 16:9 全屏视频时，两者点亮的物理像素、黑边面积一致。
- **解码器负载相同**：ExoPlayer/MediaCodec 解码同一码流、同一分辨率、同一帧率、同一音量，功耗大头相同。
- **CPU 调度/刷新率**：都可以通过 `Surface.setFrameRate`/显示模式命中 60Hz/120Hz；系统不会仅因方向变化而省电。
- **音频、网络、UI 控件的绘制**：除旋转带来的合成差异外基本相同。

### 2.2 不同点：合成路径

Android 合成有两条主路径：

1. **Device Composition（HWC 硬件叠加层）**：视频/UI 作为独立 layer 直接送给显示控制器，GPU 不参与或只做少量合成。这是视频播放最省电的路径。
2. **Client Composition（GPU）**：SurfaceFlinger 用 GPU 把各 layer 合成到一张 framebuffer。额外 GPU 工作和内存带宽会带来功耗/发热。

具体差异：

| 方案 | 视频层可能的合成方式 | 与原生横屏的功耗关系 |
|---|---|---|
| **A. 系统原生横屏 + `SurfaceView`** | 视频缓冲作为 HWC plane，系统旋转由 display/HWC transform 完成；这是最成熟的省电路径 | **基线（最低）** |
| **B. 模拟横屏 + `SurfaceView`，View/Surface 只做 90° 变换** | 若目标机 HWC 支持带旋转的 overlay（还要满足缩放、格式、层级等 overlay 约束），功耗可接近 A；否则回落 GPU 合成 | 可能接近 A；**是否接近取决于真机 HWC** |
| **C. 模拟横屏 + `TextureView`** | 视频帧先作为纹理，由 GPU 画进 View，SurfaceFlinger 再合成；多一层 GPU 拷贝/采样 | **通常高于 A/B**，长时间看 4K/高帧率视频更明显 |
| **D. 模拟横屏 + 全屏透明/模糊/渐变覆层 + 旧截图不释放** | 视频层无法单独作为不透明 overlay，被迫 GPU 合成或增加额外混合 | **显著高于 A**，应避免 |
| **E. 模拟横屏 + 每帧截图/离屏合成** | 每帧 GPU/CPU 读写整屏 buffer | 远高于 A，禁用 |

> 注意：HWC overlay 是否接受“旋转后的视频层”，还受 SoC/显示控制器、SurfaceFlinger 版本、图层数量、是否带 alpha/圆角、是否同时有多个 overlay、分辨率/缩放比等影响。**不要假设 B 一定走 HWC，也不要假设它一定走 GPU**；必须在目标机型实测（见 §4）。

### 2.3 系统旋转 vs 应用内旋转在 SurfaceFlinger 里的真实差别

- 系统旋转：Display 的 `rotation` 变化，`DisplayDevice` 的 transform 让整个逻辑显示旋转；窗口/视频层的 buffer 方向与逻辑方向可以保持自然匹配。
- 模拟旋转：Display 的 `rotation` 不变；App 窗口内的容器/视频 Surface 通过 layer matrix 旋转。  
  对 SurfaceFlinger 来说两者都是“给 layer 加一个变换”。差别在于：
  - 窗口旋转动画/Display transform 是系统常用路径，厂商通常针对它优化 HWC overlay；
  - App 自定义 matrix 可能在 HWC 校验时被拒绝（回退 GPU），或者因为 `SurfaceView` 单独的 surface 变换/裁剪不匹配而无法叠加。
- 所以**不能从原理上保证两者功耗等同**；能保证的是“没有额外的像素量/解码差异”。最终是硬件合成能力的工程问题。

### 2.4 结论建议

- 如果**最低稳态功耗是硬指标**：优先采用系统原生横屏 + `SurfaceView`，接受系统的旋转动画（或通过系统级修改去动画，但普通 APP 不可行）。
- 如果**必须是自定义动画**：选择 APP 内模拟；稳态用 `SurfaceView`，并真机验证能否保持 HWC 硬件叠加。若验证发现只能 GPU 合成，可考虑：
  1. 优化 overlay 条件：全屏不透明视频层不叠加 alpha/模糊/圆角/多层遮罩；UI 控件作为独立小层；避免额外全屏 PNG/渐变；
  2. 接受实测的功耗折中；
  3. 产品层面提供“原生横屏模式”/“自定义动画模式”开关，让用户选择；
  4. 仅在支持 HWC 旋转的设备开启模拟横屏，其它设备回退到原生横屏 + 系统动画。

---

## 3. 第 1、2 阶段（转场）的性能成本

### 3.1 一次性准备

| 操作 | 典型成本 | 建议 |
|---|---|---|
| 旧画面 `PixelCopy` | 1~3 帧 GPU 读回（设备相关，通常几 ms~十几 ms） | 异步；失败回退 `View.draw` 或跳过动画 |
| 新画面 `PixelCopy`/离屏绘制 | 同上；离屏布局额外一帧 | 若采用 §04 的实时容器方案，避免额外新图 |
| Bitmap 分配 | 1220×2656 ARGB_8888 ≈ **13.0MB**/张；两张约 26MB | 仅保留旧图 + 必要时新图；及时释放；低内存设备降采样 |

> 13.0MB 计算：1220×2656×4 bytes = 12,958,? bytes ≈ 12.96MB（约 13MB）。两张 26MB 只是像素缓冲本身，没算 View 层级/解码缓冲。

### 3.2 485ms 动画的每帧工作

参考实现每帧做：

- 两次 `SpringInterpolator` 采样（几次 exp/sin/cos）——运算量可忽略（微秒级）；
- 两个 `RotationLayerMath.compute()`（几十个浮点运算）；
- 两个带矩阵和矩形裁剪的 `drawBitmap`/图层 transform；
- 一个 alpha 渐变（旧图）。

GPU 的额外工作约为：

- 旧图层（全屏纹理，带裁切 + alpha，前 ~120ms 存在感强，之后仍绘制但 alpha=0；可以在 alpha<=0 后跳过旧图 draw）
- 新图层（全屏纹理旋转/缩放/裁切）

在 1220×2656 屏幕上，每帧约 2 个纹理 quad；60fps 下 485ms 约 29 帧，120fps 下约 58 帧。**没有 CPU 整屏位图拷贝/逐帧分配**时，这远小于视频解码功耗；主要代价是 0.5s 的 GPU 占用升高与一次内存峰值。  
可以做的优化：

- 旧图 `alpha <= 0.001` 后跳过旧图绘制（实际 150ms 后）；
- 直接按 `position` 帧循环绑定 `elapsed`，避免每帧创建 `Matrix`/对象；预热 `RotationLayerMath`；
- 若使用 Compose，把动画状态限制在 `graphicsLayer`/Canvas 的 draw 阶段，避免每帧重组（recomposition）整个播放器页；
- 动画期间暂停弹幕/复杂列表/模糊覆盖层的重绘，只让 2 个图层工作；
- 若采用双快照方案，动画结束立刻 `recycle` 新旧 Bitmap。

### 3.3 预览 APP 本身的性能说明

预览 APP 为了验证运动，使用的是 `MockArtwork.kt` 生成的 4 张 1220×2656 模拟图（按需 lazy 创建）+ 每帧 Canvas 绘制；它不是生产优化样板：

- preview 在 MuMu 上启动可能较慢、内存峰值较高；
- 它每帧用 Canvas 重绘 2 张全屏 bitmap，用于演示/拖拽时间轴足够；
- 生产实现应替换为真实的旧/新内容（或复用实时容器），不要在正式播放里持续保留 `MockArtwork` 这样的全屏锚点。

---

## 4. 真机测量方案（Xiaomi 17 必做）

Macrobenchmark/简单手动均可，但要控制变量：

### 4.1 环境

- 同一台 Xiaomi 17，同一亮度（例如固定 50% 亮度 + 关闭自动亮度），同一刷新率（开发者选项锁 120Hz 或 60Hz 分别测），同一音量，Wi-Fi 固定，关闭无关后台；
- 同一段视频、同一解码分辨率/帧率（例如 1080p60 与 4K60 各测一组），同一播放器（ExoPlayer/Media3）；
- 每组测试 10 分钟以上，先播放 30s 达到稳态；用 `adb shell dumpsys batterystats --reset` 在每轮开始前清空统计；
- **不要插着 USB 测功耗**：USB 充电会掩盖电流差。可用无线 adb 或测完再取 `batterystats`；若必须插线，记录时把充电状态排除并谨慎看待结果；更严格可用外接功耗仪/Perfetto。

### 4.2 对比组

| 组 | 行为 |
|---|---|
| A（基线） | 原生横屏 Activity/系统自动旋转 + `SurfaceView` |
| B（主候选） | 竖屏 Activity + APP 内旋转容器 + `SurfaceView`，无全屏透明覆层 |
| C（需要时） | 竖屏 Activity + `TextureView` 旋转容器，验证最坏情况 |
| D（可选） | B + 旧截图/渐变覆层留存，验证设计错误时的功耗代价 |

### 4.3 指标与命令

- 电池：`adb shell dumpsys batterystats` 中对应 uid 的 `Estimated power use (mAh)`、`mAh`、`pct`、`Total cpu time`、`GPU`、`Mobile radio`、`Wifi`、`Screen`；
- 频率/温度：`adb shell dumpsys battery`（温度）、`adb shell dumpsys thermalservice`、`adb shell top`/`dumpsys gfxinfo`；
- 合成路径：`adb shell dumpsys SurfaceFlinger` 查看 `Composition`、`Device`/`Client`、layer 的 `composition type`、`HWC layers`；不同 Android 版本字段名可能不同（`dumpsys SurfaceFlinger --list`、`--latency`、`dumpsys SurfaceFlinger | grep -i -E 'composition|hwc|gpu|client'`）；
- 帧率/掉帧：`dumpsys gfxinfo <pkg> framestats`、`adb shell dumpsys SurfaceFlinger --latency <layer>`、Perfetto trace（`gpu`/`surfaceflinger`/`hwcomposer`）；
- 如果 A/B 的 `batterystats` 中 GPU/屏幕/系统项差异在噪声内，可认为二者接近；若 B 的 GPU 项显著升高或 `SurfaceFlinger` 显示视频层从 `DEVICE` 变成 `CLIENT`，说明模拟旋转失去硬件叠加，是主要优化对象。

### 4.4 判读

- **B 接近 A**：模拟方案可接受，自定义动画 + 稳态功耗兼顾。
- **B 明显差于 A**：先检查 B 是否意外加了全屏透明层/模糊/圆角/TextureView；优化 overlay 条件再测。仍差则说明该机型 HWC 对自定义变换支持有限，需要在产品上取舍或提供原生模式。
- **C 差**：符合预期（TextureView 多一次 GPU 合成），不要把 C 当长期播放方案。
- **MuMu 的结论无效**：MuMu 是虚拟化/软件渲染/非真实 HWC 功耗模型，不能推断真机电池表现。

---

## 5. 降低稳态功耗的具体做法

1. **稳态播放用 `SurfaceView`（ExoPlayer 默认）**；不用 `TextureView`。
2. **最终横屏容器不要保留全屏透明/模糊/渐变/圆角遮罩**；在 0.5s 动画结束后全部移除，不参与稳态合成。
3. **动画 Bitmap 用完即释放**；不要把动画覆盖层留在 View 树里（即使 alpha=0 也会占合成/内存）。
4. **隐藏系统栏**，但只在进入横屏全屏时；系统栏不是主要功耗源，但会影响可用区域/overlay 约束。
5. **控制图层数量**：弹幕/字幕/控制条用尽量少的独立层；避免多层全屏半透明混合。
6. **刷新率**：根据视频帧率调用 `Surface.setFrameRate`/`Window.setFrameRate` 或依赖播放器帧率策略；避免 120Hz 空转显示 30fps 视频。
7. **HDR/画质**：解码与面板功耗与 HDR/亮度强相关，两种方案同样受影响，测试时固定。
8. **避免每帧 `requestLayout`/Compose 重组**：动画阶段仅更新 graphicsLayer/Canvas；稳态横屏容器不要因为它被旋转 90° 而每帧重新测量布局（布局只做一次）。

---

## 6. “系统全屏播放会不会功耗更低”的最终回答

- **不会因为系统旋转 Display 这个动作本身而更低**；两者解码/面板像素相同。
- **原生横屏 + SurfaceView 是最稳的最低功耗基线**，因为它走过最成熟的 HWC overlay 路径。
- **APP 内模拟横屏 + SurfaceView 的稳态功耗可以接近原生**，前提是 HWC 能接受被变换的视频 layer；否则可能回落到 GPU 合成而更耗电。
- **APP 内模拟 + TextureView/全屏透明覆层/每帧截图 一定更差**，不推荐作为长期播放方案。
- 决策顺序建议：
  1. 先做双快照动画 + 稳态 `SurfaceView` 的模拟横屏（见 `04`），真机测 A/B。
  2. 若实测 B 接近 A：保留自定义动画方案，把它产品化。
  3. 若 B 明显差于 A 且无法优化 overlay：要么接受功耗折中，要么在“必须最低功耗”的场景回退到系统原生横屏（播放系统动画），要么提供“原生/自定义动画”开关让用户选择。
  4. 不要把 root/LSPosed hook 作为普通用户产品的方案，它只能算个人设备实验。

---

## 7. 系统旋转动画与功耗相关的常见误解

| 误解 | 事实 |
|---|---|
| “系统旋转后显示控制器会以横屏模式扫描面板，所以更省电” | 面板物理分辨率固定；显示控制器只是对 framebuffer 做旋转/扫描，像素数不变。 |
| “APP 内旋转能省掉系统动画，所以一定更省电” | 省掉的是动画的 0.5s 瞬时成本和系统动画路径；稳态仍要显示同样的视频像素。若合成路径变差反而更耗电。 |
| “用 TextureView 也差不多” | TextureView 多一次 GPU 合成，4K/高帧率/低端 GPU 上差别可能明显。 |
| “SurfaceView 在任何机型都能硬件旋转” | HWC overlay 能力取决于硬件与图层条件，必须检查实际合成类型。 |
| “MuMu 上测一下功耗就行” | 模拟器没有真实面板/电池/HWC 功耗模型，只能验证功能性。 |

---

## 8. 未完成项（如实交接）

- 本次没有在 Xiaomi 17 真机上做 A/B 功耗实测（手机在提取阶段后已拔出，后续在 MuMu 上完成预览验证）；没有真机 `batterystats`/Perfetto 数据。
- 因此上文关于“B 接近 A”的判断是**基于 Android 合成原理的工程推断**，不是实测结论。接手 AI 必须按 §4 在目标机型上验证，并把结果写回本文件/产品决策。
- 也没有在真机上检查模拟横屏方案下视频 layer 的实际合成类型（`DEVICE` vs `CLIENT`）。这是决定功耗结论的关键数据。
