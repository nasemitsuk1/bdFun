# 02 · 白名单、本地/云配置与默认值

本文把 `MiuiScreenRotationAnimationImpl` 的白名单机制、完整本机名单、解析规则和策略位展开。机读版本见 [`data/whitelist.json`](data/whitelist.json)。

---

## 1. 配置键与优先级

| 项 | 值 |
|---|---|
| 模块名（云） | `miuiScreenRotationAnimation` |
| 包名键 | `screen_rotation_animation_package_list` |
| Activity 键 | `screen_rotation_animation_activity_list` |
| 本地资源（`framework-ext-res.apk`） | `array/screen_rotation_animation_package_list`（`0x11030157` / 285409623）、`array/screen_rotation_animation_activity_list`（`0x11030156` / 285409622） |
| 数据观察 | `MiuiBgThread` 上注册 `MiuiSettings.SettingsCloudData.getCloudDataNotifyUri()` 的 ContentObserver；系统就绪（`onSystemReady`）时先读本地，再读云 |
| 本地名单在 `sw600dp` 下 | **两个数组都为空**（本地名单只覆盖手机配置） |

加载流程：

1. `updateListFromLocal()`：先读资源数组，把每一项解析后放进 `ConcurrentHashMap`。
2. `onSystemReady()`：注册云数据观察者；每当云数据变化 → `updateListFromCloud()`。
3. `updateListFromCloud()`：分别读取两个键。取到非空 JSON 数组时**清空并替换**对应的内存表；解析异常只记录，不破坏旧表。
4. 包名表只保存 `package → type`；Activity 表保存 `component → type`，另有独立的 `component → policyBits` 表。

---

## 2. 类型映射

| 字符串 | 数值 | 语义（动画裁剪锚点） |
|---|---:|---|
| `topVideo` | 1 | 竖屏时 16:9 视频在顶部（状态栏高度以下） |
| `centerTopVideo` | 2 | 竖屏时 16:9 区域位于高度的 35% 处 |
| `centerVideo` | 3 | 竖屏时 16:9 区域垂直居中 |
| `center` | 4 | 中央 1220×1220 方形区域（普通手机默认值） |
| `ui` | 5 | UI 全区域锚点（代码中使用 `stageW × stageW` 的锚点，见 03） |
| 空串 | 默认值 | 普通手机 4，特殊设备状态 0 |
| 其它字符串（如 `fullscreen`） | 默认值 | 同上 |
| （内部无效值） | -1 | `getRotationAnimationTypeByConponent` 未命中时返回，不作为最终结果 |

**默认值**由 `needDefaultRotationAnimation(ActivityRecord)` 决定：

```text
needDefaultRotationAnimation = IS_TABLET
    || (MiuiMultiDisplayTypeInfo.isFoldDevice() && !isDisplayFolded(r))
    || (MiuiMultiDisplayTypeInfo.isFlipDevice() && isDisplayFolded(r))

mAnimationType = needDefaultRotationAnimation ? 0 : 4
```

- 普通手机：`4 (center)`。
- 平板，或展开状态的 Fold，或折叠状态的 Flip：`0 (DEFAULT)`。
- “未命中白名单”不会关闭动画，只是使用这个默认值。

查找顺序（`getRotationAnimationType(ActivityRecord)`）：

1. 若 `activityRecord == null` → 返回默认值。
2. 用 `activityRecord.mActivityComponent.flattenToShortString()` 查 Activity 表；命中直接返回其类型。
3. 否则用 `activityRecord.packageName` 查包名表；命中返回其类型。
4. 否则返回默认值。

---

## 3. 条目格式与解析细节

### 3.1 包名条目

```text
packageName,typeString
```

`split(",")` 后只有恰好 2 段时才取 `split[1]` 作为类型；其它情况类型为空串（落入默认值）。

### 3.2 Activity 条目

```text
componentName,typeString[:policy1:policy2...]
```

- 先 `split(",")`，**只有恰好 2 段**才继续解析；否则整项当作类型空串（默认值），不会识别策略。
- 对第二段再 `split(":")`：第 1 段是类型，后续段交给 `screenRotationStringToPolicy`。
- 组件名必须与 `ComponentName.flattenToShortString()` 完全一致，例如 `com.example.app/.ui.VideoActivity`。

### 3.3 策略位

| 策略字符串 | bit | 数值 | 含义 |
|---|---:|---:|---|
| `captureScreenShot` | 0 | 1 | 旋转前立即对整个 Display 截图并临时盖一层 `RotationScreenshot`（200ms 后移除） |

`screenRotationStringToPolicy` 只认 `captureScreenShot`，其它字符串返回 0。策略表只对 Activity 生效，包名表没有策略位（`parseScreenRotationPolicy` 只在 Activity 解析时调用）。

### 3.4 本机名单里的两个特殊条目

以下两个字符串按真实解析器**不会得到字面直觉的类型**，接手实现时不要“帮它修正”成想当然的结果：

1. `com.android.browser/.BrowserSettingsActivity,ui,centerTopVideo`
   - `split(",")` 得到 3 段 → 类型为空 → 最终用默认值（普通手机 4），不是 `ui` 也不是 `centerTopVideo`。
2. `com.autonavi.minimap/com.autonavi.map.activity.NewMapActivity,fullscreen`
   - 2 段格式正确，但 `fullscreen` 不在五类映射 → 默认值（普通手机 4）。

其余都是规范的二段格式。

---

## 4. 本机包名白名单（28 项）

资源：`array/screen_rotation_animation_package_list`，默认配置。原始条目与解析结果在 `data/whitelist.json` 的 `packageWhitelist`。

| # | package | 本地 type 字符串 | 类型值（手机） |
|---:|---|---|---:|
| 1 | `com.qiyi.video` | `topVideo` | 1 |
| 2 | `com.hunantv.imgo.activity` | `topVideo` | 1 |
| 3 | `tv.danmaku.bili` | `topVideo` | 1 |
| 4 | `com.tencent.mobileqq` | `centerVideo` | 3 |
| 5 | `com.smile.gifmaker` | `centerTopVideo` | 2 |
| 6 | `com.kuaishou.nebula` | `centerTopVideo` | 2 |
| 7 | `com.baidu.searchbox` | `centerTopVideo` | 2 |
| 8 | `com.xingin.xhs` | `centerTopVideo` | 2 |
| 9 | `com.miui.video` | `topVideo` | 1 |
| 10 | `com.ss.android.article.news` | `centerTopVideo` | 2 |
| 11 | `com.ss.android.article.lite` | `centerTopVideo` | 2 |
| 12 | `com.sina.weibo` | `centerTopVideo` | 2 |
| 13 | `com.quark.browser` | `centerVideo` | 3 |
| 14 | `com.kugou.android` | `centerTopVideo` | 2 |
| 15 | `com.baidu.searchbox.lite` | `centerVideo` | 3 |
| 16 | `cn.xuexi.android` | `centerVideo` | 3 |
| 17 | `com.tencent.qqlive` | `topVideo` | 1 |
| 18 | `com.google.android.youtube` | `centerVideo` | 3 |
| 19 | `com.netflix.mediaclient` | `topVideo` | 1 |
| 20 | `com.instagram.android` | `centerTopVideo` | 2 |
| 21 | `com.facebook.katana` | `centerTopVideo` | 2 |
| 22 | `com.twitter.android` | `centerVideo` | 3 |
| 23 | `com.miui.videoplayer` | `topVideo` | 1 |
| 24 | `com.bilibili.app.in` | `centerTopVideo` | 2 |
| 25 | `com.iqiyi.i18n` | `topVideo` | 1 |
| 26 | `com.youku.international.phone` | `topVideo` | 1 |
| 27 | `com.tencent.qqlivei18n` | `topVideo` | 1 |
| 28 | `com.hunantv.imgo.activity.inter` | `topVideo` | 1 |


说明：表中“类型值（手机）”按普通手机（默认 4）解析：28 项全部是合法类型，没有空串/未识别项。

---

## 5. 本机 Activity 白名单（22 项）

资源：`array/screen_rotation_animation_activity_list`，默认配置。原始条目与解析结果在 `data/whitelist.json` 的 `activityWhitelist`。

| # | component（flattenToShortString） | 本地 type 字符串 | 类型值（手机） | 策略 |
|---:|---|---|---:|---|
| 1 | `tv.danmaku.bili/.ui.video.VideoDetailsActivity` | `topVideo` | 1 | — |
| 2 | `com.youku.phone/com.youku.ui.activity.DetailActivity` | `topVideo` | 1 | — |
| 3 | `tv.danmaku.bili/com.bilibili.ship.theseus.detail.UnitedBizDetailsActivity` | `topVideo` | 1 | — |
| 4 | `com.smile.gifmaker/com.yxcorp.gifshow.corona.detail.CoronaDetailActivity` | `topVideo` | 1 | — |
| 5 | `com.kuaishou.nebula/com.yxcorp.gifshow.corona.detail.CoronaDetailActivity` | `topVideo` | 1 | — |
| 6 | `com.autonavi.minimap/com.autonavi.map.activity.NewMapActivity` | `fullscreen` | 4（默认；`fullscreen` 未识别） | — |
| 7 | `com.tencent.mm/.plugin.finder.feed.ui.FinderLiveVisitorWithoutAffinityUI` | `centerTopVideo` | 2 | — |
| 8 | `com.tencent.mm/.ui.chatting.gallery.ImageGalleryUI` | `center` | 4 | — |
| 9 | `com.tencent.mm/.plugin.finder.ui.FinderHomeAffinityUI` | `centerVideo` | 3 | — |
| 10 | `com.qiyi.video/org.qiyi.android.video.MainActivity` | `centerTopVideo` | 2 | — |
| 11 | `com.qiyi.video/.WelcomeActivity` | `centerTopVideo` | 2 | — |
| 12 | `com.android.browser/.BrowserSettingsActivity` | `` | 4（默认） | —（条目格式错误：3 段逗号，整项按默认） |
| 13 | `com.zhihu.android/.video_entity.VideoEntitySerialHostActivity` | `centerTopVideo` | 2 | — |
| 14 | `com.zhihu.android/.feature.short_container_feature.ui.ShortContainerHostActivity` | `centerTopVideo` | 2 | — |
| 15 | `com.zhihu.android/.video_entity.VideoEntityHostActivity` | `topVideo` | 1 | — |
| 16 | `com.android.browser/.homepage.infoflow.InfoFlowVideoActivity` | `topVideo` | 1 | — |
| 17 | `com.tencent.qqlive/.ona.activity.HomeActivity` | `centerTopVideo` | 2 | — |
| 18 | `com.ss.android.article.video/.activity.SplashActivity` | `centerTopVideo` | 2 | — |
| 19 | `com.miui.newhome/.business.ui.details.VideoDetailActivity` | `topVideo` | 1 | — |
| 20 | `com.smile.gifmaker/com.yxcorp.gifshow.HomeActivity` | `centerTopVideo` | 2 | captureScreenShot |
| 21 | `com.google.android.youtube/com.google.android.apps.youtube.app.watchwhile.MainActivity` | `topVideo` | 1 | — |
| 22 | `com.bilibili.app.in/com.bilibili.ship.theseus.detail.UnitedBizDetailsActivity` | `topVideo` | 1 | — |


说明：

- 只有 `com.smile.gifmaker/com.yxcorp.gifshow.HomeActivity` 带 `captureScreenShot` 策略（policyBits=1）。
- 两个特殊条目的真实结果已经在解析结果中按默认值标注。
- 若同一 Activity 同时出现在包名表和 Activity 表中，**Activity 表优先**。

---

## 6. 云配置覆盖

`updateListFromCloud(Context, moduleName, key)` 的输入是包含若干字符串的 JSON 数组，例如：

```json
[
  "com.example.video/.PlayerActivity,topVideo",
  "com.example.video/.FeedActivity,centerTopVideo:captureScreenShot"
]
```

行为要点：

- 键名与本地资源同名，云数据字符串的解析方式和本地完全一致（仍然只认 Activity 的 2 段格式、类型 5 种、策略 1 种）。
- 拿到非空数据时：
  - 包名键 → `mRotationAnimationPackageMap.clear()` 后逐项放入；
  - Activity 键 → `mRotationAnimationActivityMap.clear()`、`mRotationAnimationActivityPolicyMap.clear()` 后逐项放入。
- Activity 策略会在这里重新解析（`parseScreenRotationPolicy` 往 policy map 写值）；包名不解析策略。
- 反编译代码在判空处可能有 JADX 输出缺失；从异常捕获位置和业务看，空/无效数据不应覆盖已有有效表。接手时如需依赖云覆盖行为，请以自己抓取的 `MiuiSettings.SettingsCloudData` 运行日志为准。
- 普通第三方 APP 无法写入这个云数据模块；这属于系统/云控能力。

---

## 7. 对“给 APP 申请白名单”的现实结论

- 不能通过 Manifest meta-data、公开 API、`ActivityOptions` 或 `Intent` 让普通 APP 获得某个类型。
- 自己实现动画时，这份名单最大的价值是：
  1. 告诉你系统默认给普通 APP 用 `center`(4)；
  2. 给“视频页/播放器页”最贴近的裁剪类型提供参考：B 站竖屏详情 `topVideo`、微信视频号 `centerTopVideo`、微信聊天图片/朋友圈封面等 `center`/`centerVideo`；
  3. 说明 Activity 级覆盖优先于包名级覆盖。
- 如果只是复刻视觉，可以直接在 APP 内按目标页面语义选择最接近的类型（例如竖屏视频在顶部 → type 1），不用伪造包名。

---

## 8. 样本检查

可用于校验解析器的最小集合（来自本机表）：

| 输入 | 期望（普通手机） |
|---|---|
| `tv.danmaku.bili/.ui.video.VideoDetailsActivity,topVideo` | type 1，policy 0 |
| `tv.danmaku.bili,topVideo` | 包名 fallback type 1 |
| `com.smile.gifmaker/com.yxcorp.gifshow.HomeActivity,centerTopVideo:captureScreenShot` | type 2，policyBits 1 |
| `com.android.browser/.BrowserSettingsActivity,ui,centerTopVideo` | 默认 4，policy 0（格式不匹配） |
| `com.autonavi.minimap/com.autonavi.map.activity.NewMapActivity,fullscreen` | 默认 4（未知类型） |
| 未列出的 `com.example.app/.MainActivity` | 默认 4 |
| 未列出的 App（例如 `com.aritxonly.bdfun`） | 默认 4 |

最后一行也解释了用户的最初现象：**bdFun 没在白名单里，所以它拿到的是 4（center），拿不到 `topVideo` 等视频型动画。**
