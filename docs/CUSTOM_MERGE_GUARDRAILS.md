# bdFun `custom` 分支上游 Merge 护栏指南

> 适用范围：从上游 `QxTeak/bdFun`（`main`）合并代码至个人定制分支 `nasemitsuk1/bdFun`（`custom`）。  
> 定位：只记录**不可破坏的硬规则**、**高频冲突文件归属**与**合后必做验证**；日常 Bug / UI 灵感与性能待办继续记在外部备忘录，避免本文档膨胀过时。  
> 文档同步基准：`custom` 分支（2027-01-01，基于上游 `v1.4.0` / `199b1168`，已回退应用内一镜到底转场）。

## 1. 不可破坏的红线原则

1. **禁止启用上游 PR #236 JSON 云控**：
   - `AppContainer.kt` 中保持 `refreshRemoteSettings() = Unit`，不拉取远程设置配置。
   - 设置项显隐统一在 `AppAssembly.kt` 的 `localExposure` 中本地管理，**不要手动修改 `settings-index.json`**（`custom` 新增的 `custom_font` / `custom_push` 除外）。
2. **禁用冷启动更新检查**：
   - `UpdateStartupCheck.kt` 的 `checkUpdateOnStartup` 开头保持直接 `return`，屏蔽冷启动版本更新弹窗。
3. **后台播放方案**：
   - 保持停用应用内悬浮唱片（Disc）与画中画（PiP），使用纯后台音频 + 系统媒体通知点击跳回 `VideoActivity` 当前进度。
4. **原生返回动画与一镜到底回退保护**：
   - `custom` 刻意将上游 `v1.3.0` 的应用内 `XiaomiTransition` / `Scale203` Activity 转场与 `FeedUpTransition` 的 `scale203Underlay` 回退为上一版（`1200cb9a`）的厂商一镜到底 + 原生系统回退方案（`VendorTransitionActivity` / `OplusOneTake` / `VivoSharedViewTransition` + `teakSearchUnderlay`），非厂商机型跳过 `PixelCopy` 直接走原生转场；`TeakOneTake.kt` 的 `openWith` 中继续保持 `nativeReturnIntent != null` 时保留父 `VideoActivity`（不调用 `onLaunched()` 提前关闭），避免点推荐视频后按返回键动画反向。
5. **字体与排版规范**：
   - 保留内置 HarmonyOS Sans 字体选项；全局字体入口统一挂载在 `AppThemeColors.kt` 的 `BdFunTheme` 内（`ApplyCustomFont(settings.customFontPath, content)`），并在嵌套深色主题（`VideoDetailTailAssembly.kt`、`FullscreenCommentStyle.kt`）透传 `MiuixTheme.textStyles` / `MaterialTheme.typography`。涉及文字垂直对齐时优先使用 `includeFontPadding = false` 与 `LineHeightStyle(Alignment.Center, Trim.Both)` 等字体无关写法，不硬编码 `BaselineShift`，图标同行居中场景避免使用 `alignByBaseline()`。
6. **AdaptiveTeakUI 补丁持久化**：
   - 所有对 `.local/AdaptiveTeakUI-<revision>` 的改动必须通过 `tools/patches/` 下的 patch 文件在 `tools/setup-adaptive-teakui.py` 中自动应用，合并上游脚本改动时必须保留双方的补丁挂载。

## 2. 高频冲突文件归属表

| 文件路径 | 合并策略 | 需重点保留的 `custom` 定制 |
| :--- | :--- | :--- |
| `app/src/main/assets/settings-index.json` | **采用上游为主** | 合并上游新增设置项，保留 `custom_font` 与 `custom_push`，其余显隐由 `AppAssembly.kt` 控制 |
| `app/src/main/kotlin/com/aritxonly/bdfun/di/AppContainer.kt` | **合并** | 保留 `refreshRemoteSettings() = Unit` 禁用云控；不调用 `observeLauncherIcon`，锁定自定义启动图标 |
| `app/src/main/kotlin/com/aritxonly/bdfun/di/AppAssembly.kt` | **合并** | 保留 `localExposure` 本地隐藏未用设置项（含 `legacy_launcher_icon`） |
| `app/src/main/kotlin/com/aritxonly/bdfun/UpdateStartupCheck.kt` | **保留 `custom`** | `checkUpdateOnStartup` 开头直接 `return`，禁用冷启动更新弹窗 |
| `app/src/main/kotlin/com/aritxonly/bdfun/TeakOneTake.kt` / `VendorTransitionActivity.kt` / `OplusOneTake.kt` / `navigation/VivoSharedViewTransition.kt` / `ui/OneTakeAnchor.kt` / `VideoBrowsingNativeReturn.kt` | **保留 `custom` 回退** | 维持 `1200cb9a` 厂商转场 + 非厂商机型跳过 `PixelCopy` 直接原生跳转（含 `openRoom` / `openSeason` 与动态取色背景）；不恢复 `XiaomiTransition.kt` / `OneTakeActivity.kt` / `OneTakeLayers.kt`（仅保留纯截图工具 `OneTakeCapture.kt` 供 `ActivitySlide.kt` 使用）；确认 `openWith` 在 `nativeReturnIntent != null` 时保留父 `VideoActivity` |
| `app/src/main/kotlin/com/aritxonly/bdfun/VideoActivity.kt` / `FeedDetailActivity.kt` / `LiveRoomActivity.kt` / `LiveRoomRoute.kt` / `presentation/feed/FeedDetailScreen.kt` / `feature/video/.../VideoDetailEffects.kt` | **合并** | 保持继承 `VendorTransitionActivity` 与使用标准 `BackHandler`，不切回上游 `OneTakeActivity` / `OneTakeBackHandler` |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/feed/FeedUpTransition.kt` | **合并** | 保持 `teakSearchUnderlay` 与 `TeakSearchTransitionDefaults.spec()`，不采用上游 `scale203Underlay` / `Scale203.spec` |
| `app/src/main/kotlin/com/aritxonly/bdfun/Scale203.kt` / `OneTakeCorners.kt` | **合并** | 仅保留供图片查看器使用的 `Scale203`、`smoothFraction` 与 `deviceCornerRadius`，移除 `scale203Underlay` 及未用的 `XiaomiTransition` 辅助类 |
| `settings.gradle.kts` / `gradle/libs.versions.toml` / `app/build.gradle.kts` / `app/proguard-rules.pro` | **合并** | 保留 `SharedViewKit` ivy 仓库、`gsai.sdk:sharedview-kit`、`compileOnly("com.oplus.animation:viewseamless:1.0.0")` 与 `-dontwarn com.oplus.animation.**` |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/shell/AppThemeColors.kt` | **合并** | `BdFunTheme` 内保留 `ApplyCustomFont(settings.customFontPath, content)` 统一挂载自定义字体 |
| `tools/setup-adaptive-teakui.py` | **双方合并** | 同时保留上游补丁（`gradle/adaptive-teakui/*.patch`）与 `tools/patches/` 本地补丁：`adaptive-teakui-main-navigation.patch`、`adaptive-teakui-sheet-title.patch`、`adaptive-teakui-theme-color-dock.patch`（`v1.4.0` 升级至 revision `f33e2e96` 后已基于 `material-quality.patch` 重新 rebase） |
| `app/src/main/kotlin/com/aritxonly/bdfun/MainActivity.kt` / `.../shell/MainShellStateFactory.kt` | **合并** | 保留移除启动闪屏动画、`PushNotificationRouter` 路由优先及 `pendingDynamics` Tab 切换（同时兼容上游 `bilibili://` 路由与底栏搜索关闭） |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/shell/MainFloatingNavigation.kt` / `MainHomeBarContent.kt` / `MainBottomWatchLaterButton.kt` / `MainScaffold.kt` | **合并** | 保留无文字填充底栏、左侧「稍后再看」（含长按快捷菜单）、右侧 Gemini 搜索图标、底栏居中对齐、`LocalBottomButtonEdgePaddingCallback` 与顶部 3 Tab 平衡 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/shell/homebar/HomeTopBar.kt` | **合并** | 保留搜索栏对称 `16dp` 左右边距与 `10dp` 返回键间距，适配圆形玻璃返回键 |
| `app/src/main/kotlin/com/aritxonly/bdfun/ui/search/SearchResultsHeader.kt` | **保留 `custom`** | 保留无边框居中标签栏 + 粉色短下划线与纯漏斗筛选图标（不采用上游玻璃胶囊底座） |
| `app/src/main/kotlin/com/aritxonly/bdfun/ui/search/SearchResultCards.kt` / `.../video/card/GridVideoContent.kt` | **合并** | 保留去 UP 徽章、播放量移至右侧信息行与 `⋮` 同排对齐、日期仅保留 `yyyy-MM-dd` |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/comment/row/CommentRowMetadata.kt` / `CommentRowFooter.kt` / `.../composer/CommentComposerBody.kt` / `CommentEditorSheet.kt` / `.../ui/ScrollTop.kt` | **合并** | 保留时间 / IP / 回复基线对齐与超长 IP 处理（时间采用上游 `formatRelativeTime`）、移除收起态评论表情按钮、保留 `ComposerTrigger` 的 `material.recipe` / `material.backdrop`、对齐返回顶部按钮 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/cache/CacheScreen.kt` | **合并** | 保留 `custom` 双 tab（离线缓存 / 本地下载），合入上游 `onOpen = { cacheRadiusPx -> ... }` 与失败重试 `onRetry = { queue.retry(entry.id) }` |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/settings/page/SettingsBrowser.kt` | **合并** | `detail` 路由白名单同时保留 `"CustomPush"` 与上游 `MaterialQualityKey` |
| `infra/storage/src/test/kotlin/com/aritxonly/bdfun/infra/storage/JsonSettingsIndexCodecTest.kt` | **合并** | 同步实际 `settings-index.json` 条目数（`v1.4.0` 为上游 108 项 + `custom_font` / `custom_push` - `sent_history_entry` = 109 项） |
| `feature/video/.../VideoPageTabs.kt` / `.../metadata/VideoMetadataAuthor.kt` / `VideoMetadataStatistics.kt` | **合并** | 移除残留 `BaselineShift`，保留「简介 / 评论」与「点我发弹幕」垂直居中、收窄后的「+ 关注 / 已关注 / 已互关」胶囊（需保留 `Capsule` / `AppGlyph` import，并接入上游 `mid` 与 `LocalFollowMenu` 长按选项）及自定义统计行图标偏移（合入标题长按复制） |
| `feature/video/.../fullscreen/FullscreenSeekBar.kt` / `.../localplayer/LocalPlayerOverlays.kt` | **合并** | 融合上游 `FullscreenScrubActions` / `themedAccent` 与 `custom` 相对跟手拖动逻辑 |
| `feature/video/.../inline/InlinePlayerChrome.kt` / `InlinePlayerMoreSheet.kt` | **合并** | 保留竖屏顶栏「稍后再看」（替代投屏）、无关闭 X 的 `MiuixBottomSheet` 更多弹窗及 5 快捷项对齐 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/settings/page/SettingsAboutIdentity.kt` / `SettingsBrowserLists.kt` | **保留 `custom`** | 保留自定义关于页与隐藏捐赠入口 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/mine/MineScreen.kt` | **合并** | 保留重绘的 4 个统一 24×24 视觉网格快捷功能图标 |
| `app/src/release/res/` | **保留 `custom`** | 保留 Release 专属带 Gemini 徽章的启动图标 |

> **已暂撤定制留档**：原「控制栏隐藏时半透明角标按钮」（`4a152c2`，涉及 `PlayerInlineBindings.kt` / `PlayerFullscreenOverlays.kt`）已通过 `1200cb9a` 撤回并打标签 `archive/video-idle-corner-buttons`，两文件恢复与上游一致；日后如需恢复直接 `git revert 1200cb9a` 或 `git cherry-pick 4a152c2`。

## 3. 合并后必跑命令（Windows 11）

请在 **Android Studio 非管理员 PowerShell 终端** 中执行（避免管理员权限导致 `.local/` 目录 ACL 锁定）：

```powershell
# 1. 如修改过 tools/patches/ 下补丁，先清理旧补丁工作区再重新应用，避免重复 git apply 报错
git -C .local\AdaptiveTeakUI-<rev> reset --hard

# 2. 重新同步并应用 AdaptiveTeakUI 与 Miuix 本地依赖及补丁
python tools/setup-adaptive-teakui.py
python tools/setup-miuix.py

# 3. 指定 JDK 并验证 Release 构建
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew assembleRelease
```

> **Windows 换行符提醒**：若 `git apply` 因 `tools/patches/` 或 `gradle/adaptive-teakui/` 下的 `.patch` 被转为 CRLF 而报 `corrupt patch`，请先转回 LF 再重新执行 `setup-adaptive-teakui.py`（或在 `.gitattributes` 中配置 `*.patch text eol=lf`）。

## 4. 真机快速回归清单

- [ ] **启动与更新**：无冷启动闪屏动画、无冷启动版本更新弹窗。
- [ ] **首页与底栏**：悬浮底栏居中、填充图标、左「稍后再看」（长按弹出快捷菜单）/ 右 Gemini 搜索、顶栏 3 Tab 与信息流顶部间距正常；ColorOS 主题底栏隐藏文字且纯图标居中放大（视觉 `26.dp`）。
- [ ] **搜索与卡片**：`16dp` 对称边距搜索栏（`10dp` 返回键间距）、无边框居中结果 Tab + 粉色短下划线 + 纯漏斗筛选图标、无多余 UP 徽章、播放量在右侧信息行。
- [ ] **视频与播放器**：点推荐视频后原生返回动画方向正常；视频 / 动态 / 直播 / UP 动态展开与返回流畅无 `XiaomiTransition` 掉帧；竖屏顶栏「稍后再看」替代投屏、「更多」弹窗无标题留白与关闭 X；全屏进度条相对跟手拖动正常；切后台走系统媒体通知而非悬浮唱片 / PiP。
- [ ] **详情与评论**：评论栏与视频 Tab 玻璃材质和边距一致、「简介 / 评论」与「点我发弹幕」垂直居中、时间 / IP / 回复基线对齐、无收起态评论表情按钮、点赞 / 点踩 / 分享图标与中线对齐正常。
- [ ] **我的与设置**：4 个自定义快捷图标正常、捐赠入口已隐藏、关于页为自定义版本、无云控开关异常弹出。
