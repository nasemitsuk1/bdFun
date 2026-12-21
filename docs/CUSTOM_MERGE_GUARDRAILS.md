# bdFun `custom` 分支上游 Merge 护栏指南

> 适用范围：从上游 `QxTeak/bdFun`（`main`）合并代码至个人定制分支 `nasemitsuk1/bdFun`（`custom`）。  
> 定位：只记录**不可破坏的硬规则**、**高频冲突文件归属**与**合后必做验证**；日常 Bug / UI 灵感与性能待办继续记在外部备忘录，避免本文档膨胀过时。  
> 文档同步基准：`custom` 分支 `b7104f3`（2026-12-17，已合入上游 `v1.2.6` 与 PR #282）。

## 1. 不可破坏的红线原则

1. **禁止启用上游 PR #236 JSON 云控**：
   - `AppContainer.kt` 中保持 `refreshRemoteSettings() = Unit`，不拉取远程设置配置。
   - 设置项显隐统一在 `AppAssembly.kt` 的 `localExposure` 中本地管理，**不要手动修改 `settings-index.json`**。
2. **禁用冷启动更新检查**：
   - `UpdateStartupCheck.kt` 的 `checkUpdateOnStartup` 开头保持直接 `return`，屏蔽冷启动版本更新弹窗。
3. **后台播放方案**：
   - 保持停用应用内悬浮唱片（Disc）与画中画（PiP），使用纯后台音频 + 系统媒体通知点击跳回 `VideoActivity` 当前进度。
4. **原生返回动画保护**：
   - 非厂商一镜到底机型（如三星 One UI / 原生 Android）上，`TeakOneTake.kt` 的 `openPublic` 分支须保持使用 `prepared` 与 `afterNativeLaunch` 保留父 `VideoActivity`，避免点推荐视频后按返回键动画反向。
5. **字体与排版规范**：
   - 保留内置 HarmonyOS Sans 字体选项；涉及文字垂直对齐时优先使用 `includeFontPadding = false` 与 `LineHeightStyle(Alignment.Center, Trim.Both)` 等字体无关写法，不硬编码 `BaselineShift`，图标同行居中场景避免使用 `alignByBaseline()`。
6. **AdaptiveTeakUI 补丁持久化**：
   - 所有对 `.local/AdaptiveTeakUI-<revision>` 的改动必须通过 `tools/patches/` 下的 patch 文件在 `tools/setup-adaptive-teakui.py` 中自动应用，合并上游脚本改动时必须保留双方的补丁挂载。

## 2. 高频冲突文件归属表

| 文件路径 | 合并策略 | 需重点保留的 `custom` 定制 |
| :--- | :--- | :--- |
| `app/src/main/assets/settings-index.json` | **采用上游** | 不手改此文件，显隐全由 `AppAssembly.kt` 控制 |
| `app/src/main/kotlin/com/aritxonly/bdfun/di/AppContainer.kt` | **合并** | 保留 `refreshRemoteSettings() = Unit` 禁用云控 |
| `app/src/main/kotlin/com/aritxonly/bdfun/di/AppAssembly.kt` | **合并** | 保留 `localExposure` 本地隐藏未用设置项 |
| `app/src/main/kotlin/com/aritxonly/bdfun/UpdateStartupCheck.kt` | **保留 `custom`** | `checkUpdateOnStartup` 开头直接 `return`，禁用冷启动更新弹窗 |
| `app/src/main/kotlin/com/aritxonly/bdfun/TeakOneTake.kt` | **合并** | `openPublic` 分支保留父 `VideoActivity`（`prepared` + `afterNativeLaunch`），防返回动画反向 |
| `tools/setup-adaptive-teakui.py` | **双方合并** | 同时保留上游补丁（如 `gradle/adaptive-teakui/*.patch`）与 `tools/patches/` 本地补丁：`adaptive-teakui-main-navigation.patch`、`adaptive-teakui-sheet-title.patch`、`adaptive-teakui-theme-color-dock.patch` |
| `app/src/main/kotlin/com/aritxonly/bdfun/MainActivity.kt` / `.../shell/MainShellStateFactory.kt` | **合并** | 保留移除启动闪屏动画 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/shell/MainFloatingNavigation.kt` / `MainHomeBarContent.kt` / `MainBottomWatchLaterButton.kt` | **合并** | 保留无文字填充底栏、左侧「稍后再看」（含长按快捷菜单）、右侧 Gemini 搜索图标、底栏居中对齐与顶部 3 Tab 平衡 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/shell/homebar/HomeTopBar.kt` | **合并** | 保留搜索栏对称 `16dp` 左右边距与 `10dp` 返回键间距，适配圆形玻璃返回键 |
| `app/src/main/kotlin/com/aritxonly/bdfun/ui/search/SearchResultsHeader.kt` | **保留 `custom`** | 保留无边框居中标签栏 + 粉色短下划线与纯漏斗筛选图标（不采用上游玻璃胶囊底座） |
| `app/src/main/kotlin/com/aritxonly/bdfun/ui/search/SearchResultCards.kt` / `.../video/card/GridVideoContent.kt` | **合并** | 保留去 UP 徽章、播放量移至右侧信息行与 `⋮` 同排对齐、日期仅保留 `yyyy-MM-dd` |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/comment/row/CommentRowMetadata.kt` / `CommentRowFooter.kt` / `.../composer/CommentComposerBody.kt` / `CommentEditorSheet.kt` / `.../ui/ScrollTop.kt` | **合并** | 保留时间 / IP / 回复基线对齐与超长 IP 处理、移除收起态评论表情按钮、对齐返回顶部按钮 |
| `feature/video/.../VideoPageTabs.kt` / `.../metadata/VideoMetadataAuthor.kt` | **合并** | 移除残留 `BaselineShift`，保留「简介 / 评论」与「点我发弹幕」垂直居中及收窄后的「+ 关注」胶囊 |
| `feature/video/.../player/PlayerInlineBindings.kt` / `PlayerFullscreenOverlays.kt` | **合并** | 保留控制栏隐藏时原位常驻半透明角标按钮（`alpha = 0.45f`；全屏点「更多」同步置 `controlsVisible = true`） |
| `feature/video/.../fullscreen/FullscreenSeekBar.kt` / `.../localplayer/LocalPlayerOverlays.kt` | **合并** | 融合上游 `FullscreenScrubActions` / `accentColor` 与 `custom` 相对跟手拖动逻辑 |
| `feature/video/.../inline/InlinePlayerChrome.kt` / `InlinePlayerMoreSheet.kt` | **合并** | 保留竖屏顶栏「稍后再看」（替代投屏）、无关闭 X 的 `MiuixBottomSheet` 更多弹窗及 5 快捷项对齐 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/settings/page/SettingsAboutIdentity.kt` / `SettingsBrowserLists.kt` | **保留 `custom`** | 保留自定义关于页与隐藏捐赠入口 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/mine/MineScreen.kt` | **合并** | 保留重绘的 4 个统一 24×24 视觉网格快捷功能图标 |
| `app/src/release/res/` | **保留 `custom`** | 保留 Release 专属带 Gemini 徽章的启动图标 |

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
- [ ] **视频与播放器**：点推荐视频后原生返回动画方向正常；半屏 / 全屏控制栏隐藏时半透明角标按钮原位常驻；竖屏顶栏「稍后再看」替代投屏、「更多」弹窗无标题留白与关闭 X；全屏进度条相对跟手拖动正常；切后台走系统媒体通知而非悬浮唱片 / PiP。
- [ ] **详情与评论**：评论栏与视频 Tab 玻璃材质和边距一致、「简介 / 评论」与「点我发弹幕」垂直居中、时间 / IP / 回复基线对齐、无收起态评论表情按钮、点赞 / 点踩 / 分享图标与中线对齐正常。
- [ ] **我的与设置**：4 个自定义快捷图标正常、捐赠入口已隐藏、关于页为自定义版本、无云控开关异常弹出。
