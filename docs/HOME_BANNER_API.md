# 首页动画 / 影视栏目顶部头图接口

> 用途：供后续 AI/开发者把 B 站首页“动画（追番）”与“影视”栏目最上方的头图接入 bdFun。
>
> 接口来源：本地官方 APK `D:\work\MiuBili\refs\official\bilibili_official.apk`（包名 `tv.danmaku.bili`，版本 8.7.18）反编译，并于 **2026-12-22** 做过匿名真实请求验证。
>
> 参考实现：`D:\work\BiliBanner`（独立 Android demo，已在本机模拟器运行验证）。

## 1. 接口

| 页面 | `page_name` | 请求 |
| --- | --- | --- |
| 动画（官方 APK 中该栏显示名是“追番”；bdFun 现有 `HomeChannel.Bangumi` 显示名是“番剧”） | `bangumi_tab` | `GET https://api.bilibili.com/pgc/page/channel?page_name=bangumi_tab` |
| 影视（bdFun 现有 `HomeChannel.Cinema`） | `cinema_tab` | `GET https://api.bilibili.com/pgc/page/channel?page_name=cinema_tab` |

请求要求：

- `GET`，返回 JSON。
- **不需要**登录、Cookie、WBI、签名或设备参数。
- **必须带正常的 `User-Agent`**。实测不带 UA 或只带 Referer 会返回 `HTTP 412`。
- 建议同时带 `Referer: https://www.bilibili.com/`；实测只带 UA 也可以成功。
- `page_name` 必须是下划线形式。传连字符形式 `bangumi-tab` / `cinema-tab` 会返回 `code=0` 但 `data.modules` 为空（静默无数据，不是报错，容易误判）。
- 官方 APK 的原始请求还会附带 `wide_screen`、`fnval`、`fnver`、`fourk`、`long_edge`、`short_edge`、`qn_policy`、`build`、`mobi_app`、`platform`、`version` 等参数；实测取头图时只传 `page_name` 即可，这些不是必需的。

自查命令：

```bash
curl -sS -A 'Mozilla/5.0' \
  'https://api.bilibili.com/pgc/page/channel?page_name=bangumi_tab'
```

预期：`code == 0`，`data.modules` 中存在一个 `type == "BANNER"` 的模块，其 `module_data.items` 非空。

> 命名说明：官方 APK 的首页顶部配置里这一栏标题为“追番”，路由是 `bilibili://pgc/home`；影视栏路由是 `bilibili://pgc/cinema-tab`（均来自 `/x/resource/show/tab/v2` 的 id 2895 / 2899）。本文接口对应的是这两个 PGC 首页栏目，不是 UGC 动画分区 `rid=1` 的视频列表接口。

## 2. 响应结构

顶层：

```text
{
  "code": 0,
  "message": "success",
  "data": {
    "has_next": 1,
    "next_cursor": "16",
    "modules": [ ... ]
  }
}
```

- `code != 0` 视为失败，错误信息取 `message`。
- `data.modules` 里每个模块含 `type`、`id`、`title`、`module_data`、`report`。
- 取头图的方法：**按 `type == "BANNER"` 查找模块，取它的 `module_data.items`**。当前两份响应里 BANNER 都是第一个模块且只有一个，但不要写死索引为 0，按类型查找更稳妥。
- 当前 BANNER 模块的 `title` 是模板名 `banner（12帧）`，不是头图标题；头图标题取 `items[].title` / `items[].sub_title`。
- `data.has_next` 表示还有后续模块，后续模块与顶部头图无关；不需要为头图翻页。
- 当前实测数量：动画页 `modules=15`、影视页 `modules=16`，两边 BANNER 的 `items` 都是 **12** 条。数量会随运营变化，不要写死 12，也不要写死模块数。

### 2.1 `items[]` 字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `bg_img` | string | **头图主图 URL**，当前 12/12 都有值。直接用于展示。 |
| `cover` | string，部分条目缺失 | 另一张可选图片；从内容看是前景 logo/标题图（透明 PNG），不是主图。影视页实测有 3 条没有此字段。是否叠加及叠加位置未从 APK 确认，**不要猜坐标**；只显示头图时直接用 `bg_img` 即可。 |
| `title` | string，可能为空 | 头图标题。影视页实测有 5/12 是空白（例如只有一个空格），必须先 `trim`，为空时回退到 `sub_title`。 |
| `sub_title` | string，可能为空 | 副标题 / 集数提示。`title` 为空时可以当标题使用。 |
| `url` | string | 点击跳转地址，可能是 `bangumi/play/ep...`、`bangumi/play/ss...` 或 `blackboard` 活动页。 |
| `item_type` | string | 实测为 `focus_img`，当前可以不参与业务逻辑。 |
| `oid` | long | 内容 ID。 |
| `season_id` | number 或 string | 实测可能是数字，也可能是空字符串 `""`；如要映射为类型化字段需兼容两种形态。 |
| `season_type` | number 或 string | 同上。 |
| `img_badge` | string，部分条目有 | 角标图片 URL（影视页部分条目有）。不需要时可以忽略。 |
| `report` | object | 上报数据，体积较大，接入头图展示时忽略。 |
| `banner_mod_resource` | object | 实测为 `{}`，忽略。 |

其他取值约定：

- `items` 数组顺序就是展示顺序，当前与 `report.index` 的 1..12 一致；直接保持返回顺序即可。
- 图片是 B 站图床的直链，实测下载图片不需要 Cookie 或 Referer（API 请求仍需 UA）。使用 bdFun 现有图片加载器即可。
- `bg_img` 的宽高比不固定（实测有接近 1.2:1 的宣传图，也有更宽的头图），不要写死 16:9；按现有头图组件做适配/裁切，或 `fitCenter` 展示完整画面。
- 当前 `bg_img` 都非空；解析时仍建议 `bg_img.trim()` 为空时回退 `cover`，`bg_img`、`cover` 都为空则跳过该条。

### 2.2 真实响应节选（动画页，省略后续模块，只保留前两条头图）

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "has_next": 1,
    "next_cursor": "16",
    "modules": [
      {
        "type": "BANNER",
        "id": 2015,
        "title": "banner（12帧）",
        "module_data": {
          "sub_title": "",
          "items": [
            {
              "bg_img": "https://i0.hdslb.com/bfs/bangumi/image/4bb9e83740c8b0f954163012615937c6c1d32050.png",
              "cover": "https://i0.hdslb.com/bfs/bangumi/image/16c9fb968288e7f6ea71f58521a97ad2e0272b53.png",
              "item_type": "focus_img",
              "oid": 10000000002014459,
              "season_id": 45969,
              "season_type": 4,
              "sub_title": "第114集 巫法拜魂",
              "title": "牧神记",
              "url": "https://www.bilibili.com/bangumi/play/ep6613860?from_spmid=pgc.bangumi-tab.banner.0"
            },
            {
              "bg_img": "https://i0.hdslb.com/bfs/bangumi/image/cb7f58719128a26d58ea2610bc1da622c770460c.jpg",
              "cover": "https://i0.hdslb.com/bfs/bangumi/image/8bfaf9d5bf7763bb2087c5b008f505ea466209bd.png",
              "item_type": "focus_img",
              "oid": 10000000002014461,
              "season_id": 28747,
              "season_type": 4,
              "sub_title": "第205集 慕兰之战29",
              "title": "凡人修仙传",
              "url": "https://www.bilibili.com/bangumi/play/ep3854829?from_spmid=pgc.bangumi-tab.banner.0"
            }
          ]
        }
      }
    ]
  }
}
```

影视页的真实边界样本（第 2 条）：

```json
{
  "title": " ",
  "sub_title": "最棒的冒险，有朋友一起完成！",
  "bg_img": "https://i0.hdslb.com/bfs/bangumi/image/824f19f0c8bc2485f6595eaa3e41887bb39587b7.png",
  "cover": "https://i0.hdslb.com/bfs/bangumi/image/ea0f10cef8f13aa76a0f6b241b288ca43bf8abf2.png",
  "url": "https://www.bilibili.com/bangumi/play/ep8325122?from_spmid=pgc.cinema-tab.banner.0"
}
```

这条可以专门拿来测 `title` trim + 回退 `sub_title`。

## 3. APK 证据

以下信息来自对 `bilibili_official.apk`（8.7.18）的 `dexdump` 分析：

- 首页栏目配置接口 `/x/resource/show/tab/v2` 返回：
  - `追番`：`bilibili://pgc/home`（id 2895）
  - `影视`：`bilibili://pgc/cinema-tab`（id 2899）
- `com.bilibili.ogv.operation2.BangumiHomeFlowFragmentV5` 中存在页面 ID 字符串 `bangumi-tab`、`cinema-tab`、`short-drama-tab`，并且有 `HomeFlowType`（BANGUMI / CINEMA / SHORT_DRAMA）。
- 网络实现类 `com.bilibili.ogv.kmm.operation.api.i` 使用：
  - `https://api.bilibili.com/pgc/page/channel`
  - `https://api.bilibili.com/pgc/page/channel/module`
- 请求参数构造类 `com.bilibili.ogv.kmm.operation.api.g` 把页面 ID 的 `-` 替换成 `_` 后作为 `page_name` 传入，即 `bangumi-tab` 最终变成 `bangumi_tab`。同一个 Ktor 请求里还会拼 `cursor`、`extra`、`wide_screen`、`action_id` 以及 `fnval` / `fnver` / `fourk` / `long_edge` / `short_edge` / `qn_policy` 等公共播放参数。
- 接口响应体对应 `PageData`，每个模块对应 `ModuleWrapper`；`BANNER` 模块下有 `items`。

不要使用旧版 web 首页的 `/x/web-show/res/locs`（动画 locid=52、影视 locid=2211）：2026-12-22 实测返回空数组，当前首页头图不来自它。

## 4. 接入 bdFun 的建议

按 bdFun 的 AGENTS 约定，JSON 解析和网络请求放在 `infra:bili`，`core/model` 放纯模型，纯映射/回退规则放 `core/domain`，UI 只消费领域模型。不要往 `BiliApi` 加新逻辑，不要引入新的第三方依赖。

### 4.1 频道到 `page_name` 的映射

bdFun 当前 `core/model/src/main/kotlin/com/aritxonly/bdfun/core/model/home/HomeChannel.kt` 中：

```kotlin
HomeChannel.Bangumi -> "bangumi_tab" // 显示名“番剧”，对应官方“动画/追番”页
HomeChannel.Cinema  -> "cinema_tab"  // 显示名“影视”
```

其它频道不要调用这个接口。

### 4.2 数据层

可在 `infra:bili` 新增一个独立分片（例如 `PgcHomeBannerApi` + DTO + mapper），挂到现有 HTTP 请求网关上；确保请求带正常 UA。建议的领域模型最少保留：

```kotlin
data class HomeBanner(
    val imageUrl: String,
    val coverUrl: String?,
    val title: String,
    val subtitle: String?,
    val link: String?,
)
```

解析要点：

1. `code != 0` 直接当失败处理。
2. 在 `data.modules[]` 中找第一个 `type == "BANNER"` 的模块，再取 `module_data.items[]`；不要依赖 BANNER 固定在索引 0。
3. `bg_img.trim()` 为空时回退 `cover`；两者都为空则跳过该条。
4. `title.trim()` 为空时回退 `sub_title.trim()`；仍为空时用占位标题或跳过，别让 UI 显示空白标题。
5. `cover`、`sub_title`、`url` 均可能缺失/为空；`season_id` / `season_type` 可能是数字或空字符串，若不需要头图展示，可以不映射，减少无谓的类型兼容。
6. `report`、`banner_mod_resource` 不参与展示。
7. 空列表要作为可区分的“空”状态处理，不要静默显示空白。

### 4.3 页面接入

当前 bdFun 的番剧页顶部头图由时间表/榜单数据在上层拼出（`app/.../presentation/pgc/BangumiPageScreen.kt`、`BangumiBanner.kt` 一带）；影视页也有自己的 PGC 物料。接入时请注意：

- 这是一套新的官方 BANNER 数据源，不能假设它和时间表/榜单的字段结构一致，应新建映射，不要改写旧 mapper。
- 如果替换旧头图，接口失败或 BANNER 为空时保留旧逻辑兜底，避免整页头图消失。
- 点击地址直接取 `url`；若是 `https://www.bilibili.com/bangumi/play/...` 或 `blackboard` 活动页，按 bdFun 现有链接处理策略决定打开 Web/B 站页面即可，不要自己拼 `bilibili://` 路由。
- 图片使用 bdFun 现有图片加载器；不需要额外鉴权头，API 请求本身则需要 UA。

### 4.4 验证清单

- 单测（不联网）用真实响应样本覆盖：
  - `code == 0` 能找到 BANNER 且解析出条目；
  - `title` 为空白时回退 `sub_title`；
  - `cover` 缺失；
  - `bg_img` 为空时回退 `cover`；
  - 非成功 `code`；
  - `modules` 中没有 BANNER / `items` 为空。
- 手工/模拟器验证：
  - 动画（追番/番剧）与影视页都能显示头图图片；
  - 刷新后仍能显示；
  - 断网或接口失败时有兜底或错误态，不崩溃；
  - 连续切换频道不串图、不闪烁旧数据。
- 不要把 `page_name` 写错成连字符；如果接入后“接口成功但没图”，先检查是否传了 `bangumi-tab` / `cinema-tab`，再检查 UA。

## 5. 一句话结论

```text
动画（追番）：GET https://api.bilibili.com/pgc/page/channel?page_name=bangumi_tab
影视：        GET https://api.bilibili.com/pgc/page/channel?page_name=cinema_tab
请求头：User-Agent 必带；Referer 建议带 https://www.bilibili.com/
取数：data.modules[type=BANNER].module_data.items[]
图片：bg_img（备用 cover）；标题：title.trim().ifEmpty { sub_title }；跳转：url
```
