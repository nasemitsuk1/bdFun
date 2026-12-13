# bdFun `custom` 分支上游 Merge 护栏指南

> 适用范围：从上游 `QxTeak/bdFun`（`main`）合并代码至个人定制分支 `nasemitsuk1/bdfun`（`custom`）。  
> 定位：只记录**不可破坏的硬规则**、**高频冲突文件归属**与**合后必做验证**；日常 Bug / UI 灵感继续记在外部备忘录，避免本文档膨胀过时。

## 1. 不可破坏的红线原则

1. **禁止启用上游 PR #236 JSON 云控**：
   - `AppContainer.kt` 中保持 `refreshRemoteSettings() = Unit`，不拉取远程设置配置。
   - 设置项显隐统一在 `AppAssembly.kt` 的 `localExposure` 中本地管理，**不要手动修改 `settings-index.json`**。
2. **后台播放方案**：
   - 保持停用应用内悬浮唱片（Disc）与画中画（PiP），使用纯后台音频 + 系统媒体通知点击跳回 `VideoActivity` 当前进度。
3. **字体与排版规范**：
   - 保留内置 HarmonyOS Sans 字体选项；涉及文字垂直对齐时优先使用 `includeFontPadding = false` 与 `LineHeightStyle(Alignment.Center, Trim.Both)` 等字体无关写法，不硬编码 `BaselineShift`，图标同行居中场景避免使用 `alignByBaseline()`。
4. **AdaptiveTeakUI 补丁持久化**：
   - 所有对 `.local/AdaptiveTeakUI-<revision>` 的改动必须通过 `tools/patches/` 下的 patch 文件在 `tools/setup-adaptive-teakui.py` 中自动应用，合并上游脚本改动时必须保留双方的补丁挂载。

## 2. 高频冲突文件归属表

| 文件路径 | 合并策略 | 需重点保留的 `custom` 定制 |
| :--- | :--- | :--- |
| `app/src/main/assets/settings-index.json` | **采用上游** | 不手改此文件，显隐全由 `AppAssembly.kt` 控制 |
| `app/src/main/kotlin/com/aritxonly/bdfun/di/AppContainer.kt` | **合并** | 保留 `refreshRemoteSettings() = Unit` 禁用云控 |
| `app/src/main/kotlin/com/aritxonly/bdfun/di/AppAssembly.kt` | **合并** | 保留 `localExposure` 本地隐藏未用设置项 |
| `tools/setup-adaptive-teakui.py` | **双方合并** | 同时保留上游补丁（如 `gradle/adaptive-teakui/*.patch`）与 `tools/patches/` 本地补丁自动挂载（如 `adaptive-teakui-main-navigation.patch`、`adaptive-teakui-sheet-title.patch`） |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/shell/MainFloatingNavigation.kt` / `MainHomeBarContent.kt` | **合并** | 保留无文字填充底栏、左侧稍后再看、右侧 Gemini 搜索图标、底栏居中对齐与顶部 3 Tab 平衡 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/settings/page/SettingsAboutIdentity.kt` / `SettingsBrowserLists.kt` | **保留 `custom`** | 保留自定义关于页与隐藏捐赠入口 |
| `app/src/main/kotlin/com/aritxonly/bdfun/ui/search/SearchResultCards.kt` / `.../video/card/GridVideoContent.kt` | **合并** | 保留去 UP 徽章、搜索栏 16dp 网格、播放量移至右侧信息行与 `⋮` 同排对齐 |
| `feature/video/.../metadata/VideoMetadataAuthor.kt` | **合并** | 保留收窄后的「+ 关注」胶囊及去字体留白对齐样式 |
| `app/src/main/kotlin/com/aritxonly/bdfun/presentation/mine/MineScreen.kt` | **合并** | 保留重绘的 4 个统一 24×24 视觉网格快捷功能图标 |
| `feature/video/.../inline/InlinePlayerChrome.kt` / `InlinePlayerMoreSheet.kt` | **合并** | 保留竖屏顶栏「稍后再看」（替代投屏）、无关闭 X 的 `MiuixBottomSheet` 更多弹窗及 5 快捷项对齐 |
| `app/src/release/res/` | **保留 `custom`** | 保留 Release 专属带 Gemini 徽章的启动图标 |

## 3. 合并后必跑命令（Windows 11）

请在 **Android Studio 非管理员 PowerShell 终端** 中执行（避免管理员权限导致 `.local/` 目录 ACL 锁定）：

```powershell
# 1. 重新同步并应用 AdaptiveTeakUI 与 Miuix 本地依赖及补丁
python tools/setup-adaptive-teakui.py
python tools/setup-miuix.py

# 2. 指定 JDK 并验证 Release 构建
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew assembleRelease
```

## 4. 真机快速回归清单

- [ ] **首页**：悬浮底栏居中、填充图标、左「稍后再看」/ 右 Gemini 搜索、顶栏 3 Tab 与信息流顶部间距正常。
- [ ] **搜索与卡片**：16dp 搜索栏、无边框结果 Tab、无多余 UP 徽章、播放量在右侧信息行。
- [ ] **视频与竖屏播放器**：顶栏「稍后再看」替代投屏、「更多」弹窗无标题留白与关闭 X、切后台走系统媒体通知而非悬浮唱片 / PiP。
- [ ] **详情与评论**：评论栏与视频 Tab 玻璃材质和边距一致、点赞 / 点踩 / 分享图标与中线对齐正常。
- [ ] **我的与设置**：4 个自定义快捷图标正常、捐赠入口已隐藏、关于页为自定义版本、无云控开关异常弹出。

