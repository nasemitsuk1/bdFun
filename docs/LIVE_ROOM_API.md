# 哔哩哔哩直播间接口文档（HTTP + WebSocket）

> 用途：供后续 AI/开发者把“直播间”相关能力接入 bdFun。
>
> 来源：本地官方 APK `D:\work\MiuBili\refs\official\bilibili_official.apk`（`tv.danmaku.bili` 8.7.18）的 Retrofit 注解、dex 字符串表与类结构；并用 bdFun / PiliPlus / BiliPai 的现有实现交叉核对。2026-12-24 对公开接口做了匿名实测。
>
> 范围：**直播间页面**（房间信息、播放、弹幕、礼物、榜单、大航海、SuperChat、PK/连麦、抽奖、主播侧管理、WebSocket 实时消息）。**不包含**首页直播 feed、分区列表、直播搜索、关注列表等“首页直播页”接口。
>
> 图例：✅ 匿名实测通过；🔐 需要登录 Cookie/access_key；⚠️ 需要 App 端签名；🧪 未匿名验证（参数来自 APK 注解/现有客户端）；📦 仅从 APK 提取到路径，方法/参数未确认。

## 0. 先看这里：礼物榜单/大航海/礼物面板

| 能力 | 方法 | 路径 | 关键参数 | 状态 |
| --- | --- | --- | --- | --- |
| 贡献榜（在线/日/周/月） | GET | `/xlive/general-interface/v1/rank/queryContributionRank` | `room_id`、`ruid`、`type`、`switch`、`page`、`page_size`、`platform=web`、`web_location=444.8` | ✅ |
| 高能榜/在线榜 | GET | `/xlive/general-interface/v1/rank/getOnlineGoldRank` | `roomId`、`ruid`、`page`、`pageSize` | ✅ |
| 大航海榜（Top 榜） | GET | `/xlive/app-room/v2/guardTab/topListNew` | `ruid`、`roomid`、`page`、`page_size`、`typ`（可选） | ✅ |
| 大航海成员列表 | GET | `/xlive/app-ucenter/v1/guard/MainGuardCardAll` | `ruid`、`page`、`page_size` | ✅ |
| 房间礼物面板 | GET | `/xlive/app-room/v1/giftPanel/roomGiftList` | `room_id`、`ruid`、`area_parent_id`、`area_id`、`source`、`attr`、`receive_users`、`base_version`、`scene` | ⚠️✅ |
| 礼物详情 | GET | `/xlive/app-room/v1/giftPanel/getGiftDetail` | `gift_ids`、`room_id`、`area_parent_id`、`area_id`、`source` | ⚠️✅ |
| 礼物 Tab 列表 | GET | `/xlive/app-room/v1/giftPanel/tabRoomGiftList` | `room_id`、`area_parent_id`、`area_id`、`source`、`tab_id`、`receive_users` | ⚠️✅ |
| 背包礼物 | GET | `/xlive/app-room/v1/gift/bag_list` | `room_id`、`receive_users` | 🔐 |
| 送金瓜子礼物 | POST | `/xlive/revenue/v2/gift/sendGoldMultiUser` | 见 §3.5 | 🔐⚠️🧪 |
| 送银瓜子礼物 | POST | `/xlive/revenue/v2/gift/sendSilverMultiUser` | 见 §3.5 | 🔐⚠️🧪 |
| 送背包礼物 | POST | `/xlive/revenue/v2/gift/sendBagMultiUser` | 见 §3.5 | 🔐⚠️🧪 |
| 房间信息（App） | GET | `/xlive/app-room/v1/index/getInfoByRoom` | `room_id` | ⚠️✅ |
| 播放地址（App） | GET | `/xlive/app-room/v2/index/getRoomPlayInfo` | `room_id`、`protocol`、`format`、`codec`、`qn` 等 | ⚠️✅ |
| 弹幕服务器（App） | GET | `/xlive/app-room/v1/index/getDanmuInfo` | `room_id`、`free_type`、`is_anchor` | ⚠️✅ |

> 榜单类接口实测**不需要登录、不需要 WBI、不需要 App 签名**，带普通浏览器 UA 和业务参数即可。礼物面板/房间信息/播放/弹幕服务器等 App 端接口需要 App 签名（见 §1.5）。

## 1. 公共约定

### 1.1 Host

- 直播业务：`https://api.live.bilibili.com`
- 心跳/埋点：`https://live-trace.bilibili.com`
- 部分旧接口/账号接口：`https://api.bilibili.com`
- 直播间页面：`https://live.bilibili.com/{room_id}`

### 1.2 请求头

- `User-Agent`：**必须**。实测不带 UA 或只带 Referer 会返回 HTTP 412。
- `Referer`：建议 `https://live.bilibili.com/{room_id}`。
- `X-Live-Room-Password`：密码房需要；值来自房间密码校验流程。
- `X-Event-TraceID`：部分 PK/连麦/互动接口需要（APK 注解中标注）。
- `X-Live-Room-B-Staff-Token`：部分播放接口的 staff token（APK 注解中标注）。

### 1.3 响应信封

```json
{ "code": 0, "message": "OK", "data": { } }
```

- `code == 0` 成功；`message` / `msg` 为错误信息。
- 常见错误：`-101` 账号未登录；`-352` 风控/需要 WBI；`-400` 请求错误；HTTP 412 风控。
- 部分接口同时有 `ttl` 字段，可忽略。

### 1.4 房间号与用户号

- `room_id`：真实房间号；`short_id`：短号；`uid`：主播用户号。
- 先用 `GET /room/v1/Room/room_init?id={room_id或short_id}` 拿真实 `data.room_id`、`data.uid`、`data.live_status`。
- 各接口参数名不统一：`room_id`、`roomid`、`roomId` 都出现过；`ruid` 是主播 uid。**不要互相替换**。
- `area_parent_id` / `area_id` 从房间信息里取；礼物面板接口需要。

### 1.5 App 端公共参数与签名

APK 中直播 App 端接口由 `LiveCommonHostRequestInterceptor` / `DefaultRequestInterceptor` 统一追加公共参数并签名。实测可用的直播 App 端 appkey/appsec：

```text
appkey = 1d8b6e7d45233436
appsec = 560c52ccd288fed045859ed18bffd973
```

实测公共参数：

```text
appkey, build=8430300, version=8.43.0, mobi_app=android, platform=android,
device=android, device_name=android, device_type=0, network=wifi,
c_locale=zh_CN, s_locale=zh_CN, channel=master, ts, sign
```

签名算法：

```text
1. 把所有参数（含 appkey、ts）按 key 字典序排序；
2. 拼成 k=v&k=v...，key/value 做 URL encode；
3. sign = md5(拼接串 + appsec)；
4. 把 sign 加回参数。
```

登录操作再加 `access_key`。POST 接口为 `application/x-www-form-urlencoded`。

> bdFun 现有 `BILI_APP_KEY`（`dfca71928277209b`）是 app.bilibili.com 那套；直播 App 端请显式使用上面这套 appkey/appsec，不要混用。

### 1.6 Web 端 WBI

Web 端接口（`/xlive/web-room/...`、`/xlive/web-ucenter/...`）部分需要 WBI 签名（`w_rid`、`wts`），POST 需要 Cookie + `csrf`。bdFun 已有 `WbiSigner` 和 Cookie 管理，直接复用即可。

实测：

- `web-room/v1/index/getInfoByRoom` 匿名返回 `-352`，需要 WBI/风控头；App 端 `app-room/v1/index/getInfoByRoom` 带 App 签名可用。
- `web-room/v1/index/getDanmuInfo` 匿名返回 `-352`；需要 WBI，且 BiliPai 注释提到 2025-06 起需要 `buvid3`。
- `web-room/v2/index/getRoomPlayInfo`、`web-room/v1/index/getH5InfoByRoom`、`web-room/v1/dM/gethistory` 匿名可用。

## 2. 房间核心接口

### 2.1 房间初始化

```text
GET https://api.live.bilibili.com/room/v1/Room/room_init?id={room_id或short_id}
```

响应 `data` 关键字段：`room_id`、`short_id`、`uid`、`need_p2p`、`is_hidden`、`is_locked`、`is_portrait`、`live_status`、`hidden_till`、`lock_till`、`encrypted`、`pwd_verified`、`live_time`、`room_shield`、`is_sp`、`special_type`。

### 2.2 房间信息（旧版/Web）

```text
GET https://api.live.bilibili.com/room/v1/Room/get_info?room_id={room_id}
```

响应 `data` 关键字段：`uid`、`room_id`、`short_id`、`attention`、`online`、`is_portrait`、`description`、`live_status`、`area_id`、`parent_area_id`、`parent_area_name`、`old_area_id`、`background`、`title`、`user_cover`、`keyframe`、`is_strict_room`、`live_time`、`tags`、`is_anchor`、`room_silent_type`、`room_silent_level`、`room_silent_second`、`area_name`、`pendants`、`area_pendants`、`hot_words`、`hot_words_status`、`verify`、`new_pendants`。

### 2.3 房间信息（App，推荐）

```text
GET https://api.live.bilibili.com/xlive/app-room/v1/index/getInfoByRoom
```

参数：`room_id`（必填）、`hardware_info`、`gaia_vtoken`、`jump_from`、`network`、`QueryMap`（公共参数）；Header `X-Live-Room-Password`。App 签名。

响应 `data` 顶层字段（实测）：

```text
room_info, anchor_info, tab_info, pk_info, guard_info, guard_buy_info,
rankdb_info, round_video_info, anchor_reward, activity_banner_info,
activity_score_info, skin_info, activity_lol_match_info, battle_info,
switch_info, studio_info, voice_join, super_chat, room_config_info,
gift_memory_info, new_switch_info, custom_status_info, topic_room_info,
video_connection_info, online_gold_rank_info, online_gold_rank_info_v2,
new_battle_info, hot_rank_info, dm_speed_info, xtemplate_config,
microphone_info, panel_info, topic_info, new_panel_info, shopping_info,
multi_view_info, new_tab_info, watched_show, show_reserve_status,
play_together_info
```

重点子结构：

- `room_info`：`uid`、`room_id`、`short_id`、`title`、`cover`、`tags`、`background`、`description`、`online`、`live_status`、`live_start_time`、`live_screen_type`、`lock_status`、`lock_time`、`hidden_status`、`hidden_time`、`area_id`、`area_name`、`parent_area_id`、`parent_area_name`、`keyframe`、`special_type`、`up_session`、`pk_status`、`pendants`、`on_voice_join`、`tv_screen_on`、`room_type`、`sub_session_key`、`live_model`。
- `anchor_info`：`base_info`、`live_info`、`relation_info`、`medal_info`、`gift_info`。
- `guard_info`：`count`、`achievement_level`、`anchor_guard_achieve_level`。
- `guard_buy_info`：`count`、`duration`、`list`。
- `super_chat`：`status`、`jump_url`、`icon`、`ranked_mark`、`message_list`、`sc_manager`。
- `tab_info[]`：`id`、`type`、`desc`、`url`、`status`、`order`、`documents`、`default`、`default_sub_tab`、`sub_tab`、`roomid`、`comment_type_id`、`comment_business_id`。
- `new_switch_info`：大量房间开关（`room-socket`、`room-prop-send`、`room-sailing`、`room-info-popularity`、`room-danmaku-editor`、`room-effect`、`room-fans_medal`、`room-report`、`room-feedback`、`room-player-watermark`、`room-recommend-live_off`、`room-activity`、`room-super-chat`、`room-interactive-panel`、`room-player-recommend`、`sync-title-to-name`、`room-hot-rank`、`guard-buy-notice`、`gift-batter-bar`、`super-chat-effect`、`flowing-free-gift-bar`、`gift-gif-zoom`、`fans-medal-progress`、`gift-bay-screen`、`room-enter`、`fans-club`、`anchor-card`、`room-gift-panel-assets`、`room-popular-rank`、`mic_user_gift` 等）。
- `watched_show`：`switch`、`num`、`text_small`、`text_large`、`icon`、`icon_location`、`icon_web`。
- `room_config_info`：`dm_text`、`post_panel`、`is_default`。
- `online_gold_rank_info` / `online_gold_rank_info_v2` / `hot_rank_info` / `rankdb_info`：实测可能为 `null`；榜单请优先用 §5 的专用接口。

### 2.4 房间信息（Web H5）

```text
GET https://api.live.bilibili.com/xlive/web-room/v1/index/getH5InfoByRoom?room_id={room_id}
```

匿名可用。响应 `data` 顶层：`room_info`、`anchor_info`、`new_switch_info`、`banner_info`、`is_room_feed`、`tab_info`、`news_info`、`watched_show`、`like_info_v3`、`block_info`、`area_mask_info`、`player_watermark`、`watch_off` 等。

`room_info` 关键字段：`uid`、`room_id`、`title`、`cover`、`description`、`live_status`、`live_start_time`、`area_id`、`area_name`、`parent_area_id`、`parent_area_name`、`online`、`keyframe`、`background`、`app_background`、`pendants`、`sub_session_key`、`live_id`。

### 2.5 播放地址（App）

```text
GET https://api.live.bilibili.com/xlive/app-room/v2/index/getRoomPlayInfo
```

业务参数（APK 注解）：`room_id`、`no_playurl`、`qn`、`free_type`、`http`、`dolby`、`network`、`mask`、`media_type`、`only_video`、`play_type`、`protocol`、`format`、`codec`、`device_name`、`special_scenario`、`supported_drms`、`eotf`、`req_reason`、`cam_id`；Header `X-Live-Room-Password`、`X-Live-Room-B-Staff-Token`。

实测最小可用组合（App 签名）：`room_id=545068&protocol=0,1&format=0,1,2&codec=0,1&qn=10000&platform=web&ptype=8`。

响应结构：

```text
data.room_id / short_id / uid / is_portrait / live_status / live_time
data.playurl_info.playurl.g_qn_desc[]   // 画质字典：qn, desc, hdr_desc, attr_desc, hdr_type, eotf
data.playurl_info.playurl.stream[].protocol_name
  └─ format[].format_name
       └─ codec[].codec_name, current_qn, accept_qn[], base_url,
                  url_info[].host, url_info[].extra, url_info[].stream_ttl,
                  hdr_qn, dolby_type, attr_name, hdr_type, drm, ...
```

播放 URL = `url_info[].host + codec.base_url + "?" + url_info[].extra`（`base_url` 可能已带 `?`，按实际拼接）。`accept_qn` 才是当前房间真正可播的画质，不要只用 `g_qn_desc`。

### 2.6 播放地址（Web）

```text
GET https://api.live.bilibili.com/xlive/web-room/v2/index/getRoomPlayInfo
```

参数（bdFun/PiliPlus 现有实现）：`room_id`、`protocol=0,1`、`format=0,1,2`、`codec=0,1`、`qn`、`platform=web`、`ptype=8`、`dolby=5`、`panorama=1`、`web_location=444.8`。匿名可用；失败时可加 WBI 重试。

### 2.7 弹幕服务器（App）

```text
GET https://api.live.bilibili.com/xlive/app-room/v1/index/getDanmuInfo
```

参数：`room_id`、`free_type`、`is_anchor`。App 签名。

响应 `data`：`refresh_row_factor`、`refresh_rate`、`max_delay`、`token`、`host_list[]`（`host`、`port`、`wss_port`、`ws_port`）、`ip_list[]`（`host`、`port`）。

### 2.8 弹幕服务器（Web）

```text
GET https://api.live.bilibili.com/xlive/web-room/v1/index/getDanmuInfo
```

参数：`id`（真实房间号）、`type=0`、`web_location=444.8`。需要 WBI；BiliPai 注释提到还需要 `buvid3`。响应结构同 App 端。

### 2.9 弹幕历史

```text
GET https://api.live.bilibili.com/xlive/app-room/v1/dM/gethistory
```

参数：`room_id`、`scene`、`room_type`；Header `X-Live-Room-Password`。匿名可用，响应 `data.admin[]`、`data.room[]`（当前房间为空时返回空数组）。

Web 版：`GET /xlive/web-room/v1/dM/gethistory?roomid={room_id}`，匿名可用，响应结构相同。

### 2.10 房间其他核心接口

以下接口的完整参数见附录 A1；这里列常用项：

| 用途 | 方法/路径 | 关键参数 |
| --- | --- | --- |
| 弹幕配置 | GET `/xlive/app-room/v1/dM/GetDMConfigByGroup` | `room_id`、`room_type` |
| 用户进房信息 | GET `/xlive/app-room/v1/index/getInfoByUser` | `room_id`、`from`、`task_id`、`jump_from`、`support_type`、`not_mock_enter_effect`、`share_reflow`；Header `X-Live-Room-Password` |
| 进房上报 | POST `/xlive/app-room/v1/index/roomEntryAction` | `room_id`、`platform`、`jumpFrom`、`noHistory` |
| 密码房校验 | GET `/xlive/app-room/v1/index/verifyRoomPwd` | `room_id`、`pwd` |
| 房间进度条/标签 | GET `/xlive/app-room/v1/index/getProgressBarInfo` | `roomid` |
| 下播推荐 | GET `/xlive/app-room/v1/index/getOffLiveList` | `room_id`、`area_id`、`qn`、`device_name`、`https_url_req`、`network` |
| 房间 PK 信息 | GET `/xlive/app-room/v1/index/getMatchInfo` | `room_id` |
| 虚拟热度风暴 | GET `/xlive/app-room/v1/index/getVirtualThermalStormInfo` | `room_id` |
| 房间入口信息 | GET `/xlive/app-room/v1/index/getRoomPostEntryInfo` | `room_id` |
| 分享配置 | GET `/xlive/app-room/v1/index/shareConf` | `room_id`、`target_platform` |
| 用户额外信息 | GET `/xlive/app-room/v1/index/GetUserExtraInfo` | `room_id`、`area_id`、`parent_area_id` |
| 触发互动 | POST `/xlive/app-room/v1/index/TrigerInteract` | `roomid`、`interact_type` |
| 房间举报 | POST `/xlive/app-room/v1/index/roomReportAction` | `room_id`、`type`、`scene` |
| 主播信息 | GET `/xlive/app-room/v1/masterInfo/get_master_info` | `uid` |
| 作者卡片 | GET `/xlive/app-room/v1/card/card_up` | `uid`、`entry_from` |
| 荣耀卡片 | GET `/xlive/app-room/v1/card/card_glory_info` | `uid` |
| 贴纸 | GET `/xlive/app-room/v1/stickers/getStickers` | `id` |
| 演播室列表 | GET `/xlive/app-room/v1/studio/getStudioList` | `room_id` |
| 视频连线房间信息 | GET `/xlive/app-room/v1/videoConnection/getConnectionRoomInfo` | `room_id`、`uid` |
| 录制举报 | POST `/xlive/app-room/v1/record/report` | `rid`、`pic_url`、`reason` |

## 3. 礼物面板与礼物发送

### 3.1 房间礼物面板

```text
GET https://api.live.bilibili.com/xlive/app-room/v1/giftPanel/roomGiftList
```

参数（APK 注解）：

| 参数 | 说明 |
| --- | --- |
| `room_id` | 真实房间号 |
| `ruid` | 主播 uid |
| `area_parent_id` | 一级分区 id |
| `area_id` | 二级分区 id |
| `source` | 来源字符串；官方客户端传值，实测 `"0"` 可用 |
| `attr` | 可选 |
| `receive_users` | 可选；多用户送礼时的接收者字符串 |
| `base_version` | 版本号；官方客户端传，实测可省略 |
| `scene` | 场景；官方客户端传，实测可省略 |

App 签名。实测 `room_id=545068&ruid=8739477&area_parent_id=3&area_id=662&source=0` 返回 `code=0`。

响应 `data` 顶层：`gift_data`、`gift_config`、`global_config`。

- `gift_data`：`room_gift_list`、`discount_gift_list`、`tab_list`、`max_send_gift`、`combo_interval_time`、`special_fans_gift_id`、`fans_medal_info`、`red_dot`、`privilege`、`naming_gift`、`special_show_gift`、`bag_tab_disable`、`special_tag`、`wealth`、`guest_tabs`、`preview_medal_intimacy_gift`、`outside_long_press_remind`。
- `gift_data.room_gift_list`：`gold_list[]`、`silver_list[]`、`need_odds_offline`、`ab_result`、`panel_extra`、`outside_long_press_remind`。
- `gold_list[]` 元素是**布局项**：`position`、`gift_id`、`id`、`plan_id`、`special`、`upgrade_gift`、`gift_tag`、`extra_info`、`gift_scene`、`can_top`、`is_top`、`origin_position`。**它不含礼物名称/价格**。
- 礼物名称/价格/图标在 `gift_config.base_config.list[]` 和 `gift_config.room_config[]` 中，按 `id` 与 `gift_id` 关联。`base_config.list[]` 关键字段：`id`、`name`、`price`、`type`、`coin_type`、`bag_gift`、`effect`、`corner_mark`、`corner_background`、`broadcast`、`draw`、`stay_time`、`animation_frame_num`、`desc`、`rule`、`rights`、`privilege_required`、`count_map`、`img_basic`、`img_dynamic`、`frame_animation`、`gif`、`webp`、`full_sc_web`、`full_sc_horizontal`、`full_sc_vertical`、`full_sc_horizontal_svga`、`full_sc_vertical_svga`、`bullet_head`、`bullet_tail`、`limit_interval`、`bind_ruid`、`bind_roomid`、`gift_type`、`combo_resources_id`、`max_send_limit`、`weight`、`goods_id`、`has_imaged_gift`、`left_corner_text`、`left_corner_background`、`gift_banner`、`diy_count_map`、`effect_id`、`first_tips`、`gift_attrs`、`corner_mark_color`、`corner_color_bg`、`web_light`、`web_dark`。
- `gift_data.tab_list[]`：`tab_id`、`tab_name`、`position`、`list[]`（`list` 元素结构同 `gold_list` 布局项）。
- `global_config`：`combo_resources`、`guard_resources`、`naming_gift`、`send_disable_msg`、`gift_protocols`。

真实响应节选（`gold_list` 第一项、`tab_list` 第一项、`base_config.list` 第一项）：

```json
{
  "gift_data": {
    "room_gift_list": {
      "gold_list": [
        {
          "position": 1, "gift_id": 33988, "id": 33988, "plan_id": 10730,
          "special": {"special_type": 0, "is_use": 1, "tips": "", "url": ""},
          "upgrade_gift": null, "gift_tag": [1101],
          "extra_info": {"is_fixed": 0, "icon_bottom_tips": "", "alg": "", "gift_sort_strategy": 0},
          "gift_scene": {"scene": "default_gift", "pay_type": "send_gift", "hide_price": false},
          "can_top": 1, "is_top": 2, "origin_position": 1
        }
      ],
      "silver_list": []
    },
    "tab_list": [
      {
        "tab_id": 9, "tab_name": "粉丝团", "position": 4,
        "list": [{"position": 1, "gift_id": 34001, "id": 34001, "plan_id": 10730}]
      }
    ]
  },
  "gift_config": {
    "base_config": {
      "list": [
        {
          "id": 33988, "name": "人气票", "price": 100, "type": 0, "coin_type": "gold",
          "img_basic": "https://s1.hdslb.com/bfs/live/7d78646ee4ecc900cebbe46cb963f421079548f0.png",
          "img_dynamic": "https://i0.hdslb.com/bfs/live/7d78646ee4ecc900cebbe46cb963f421079548f0.png",
          "gif": "https://i0.hdslb.com/bfs/live/70d92af0a837ae66e25f23493a56e1690f76ebba.gif",
          "webp": "https://i0.hdslb.com/bfs/live/4d5215da47d25b3db787d2ba5449016ee142dc80.webp",
          "max_send_limit": 5000, "weight": 1, "goods_id": 15
        }
      ]
    }
  }
}
```

### 3.2 礼物详情

```text
GET https://api.live.bilibili.com/xlive/app-room/v1/giftPanel/getGiftDetail
```

参数：`gift_ids`（必填，逗号分隔）、`room_id`、`area_parent_id`、`area_id`、`source`（必填）。App 签名。

响应 `data.list[]`：`config`、`discount`、`full_sc_effect`、`float_sc_effect`。`config` 字段与上面的礼物配置一致（`id`、`name`、`price`、`coin_type`、`img_basic`、`img_dynamic`、`gif`、`webp`、`count_map`、`max_send_limit` 等）。

### 3.3 礼物 Tab 列表

```text
GET https://api.live.bilibili.com/xlive/app-room/v1/giftPanel/tabRoomGiftList
```

参数：`room_id`、`area_parent_id`、`area_id`、`source`（必填）、`tab_id`、`receive_users`（可选）。App 签名。

响应 `data.list[]`（布局项）和 `data.gift_config`（结构同 `roomGiftList` 的 `gift_config`）。

### 3.4 背包礼物

```text
GET https://api.live.bilibili.com/xlive/app-room/v1/gift/bag_list
```

参数：`room_id`、`receive_users`（可选）。需要登录；匿名实测返回 `-101 账号未登录`。

### 3.5 礼物发送

三个接口都是 POST、`application/x-www-form-urlencoded`、App 签名、需要登录；匿名无法验证发送结果。

| 接口 | 路径 | 表单字段 |
| --- | --- | --- |
| 金瓜子礼物 | `/xlive/revenue/v2/gift/sendGoldMultiUser` | `ruid`、`receive_users`、`gift_id`、`gift_num`、`price`、`biz_code`、`biz_id`、`storm_beat_id`、`live_statistics`、`request_action_id` |
| 银瓜子礼物 | `/xlive/revenue/v2/gift/sendSilverMultiUser` | 同上 |
| 背包礼物 | `/xlive/revenue/v2/gift/sendBagMultiUser` | `ruid`、`receive_users`、`gift_id`、`gift_num`、`biz_code`、`biz_id`、`storm_beat_id`、`bag_id`、`live_statistics`、`all_flag`、`request_action_id` |

说明：

- `ruid` 是主播 uid；`receive_users` 是接收者字符串（多用户送礼时使用；具体序列化格式请从官方客户端调用处确认，本文未匿名验证）。
- `gift_num` 是数量；`price` 是价格（金瓜子/银瓜子接口）；`bag_id` 是背包礼物 id；`all_flag` 是背包全送标记。
- `biz_code` / `biz_id` / `storm_beat_id` 用于特殊业务/活动/风暴；普通送礼可传空/0。
- `live_statistics` 是统计 JSON 字符串；`request_action_id` 是请求动作 id（防重/追踪）。
- APK 里还有 `sendGoldGiftLite`（同一路径，字段少 `request_action_id`），以及 `sendInteractivePayGift`（`/xlive/revenue/v2/interactive_pay/send`，参数未从 Retrofit 注解提取）。普通送礼优先用完整 `sendGoldGift`。
- 响应类型在 APK 中为 `GeneralResponse<String>`；不要假设 `data` 是对象。

### 3.6 钱包/充值/礼物记录

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 我的钱包 | GET `/xlive/revenue/v1/wallet/myWallet` | `need_bp` |
| 货币数据 | GET `/xlive/revenue/v1/wallet/getCurrencyData` | 无（App 签名） |
| 支付限制配置 | GET `/xlive/revenue/v1/payLimit/getConfig` | 未从注解提取 |
| 更新支付限制 | POST `/xlive/revenue/v1/payLimit/updateConfig` | 未从注解提取 |
| 礼物支付记录 | GET `/xlive/revenue/v2/giftStream/payRecord` | `coin_type`、`page_size` |
| 充值提示 | GET `/xlive/app-room/v1/gift/NeedTipRecharge` | `from`、`needGold` |
| 充值动作 | POST `/xlive/app-room/v1/gift/TipRechargeAction` | `from`、`action` |
| 礼物置顶 | POST `/xlive/gift-interface/v1/gift/setGiftTop` | 未从注解提取 |

## 4. 榜单与大航海

### 4.1 贡献榜（在线/日/周/月）

```text
GET https://api.live.bilibili.com/xlive/general-interface/v1/rank/queryContributionRank
```

参数：

| 参数 | 说明 |
| --- | --- |
| `room_id` | 真实房间号 |
| `ruid` | 主播 uid |
| `type` | `online_rank` / `daily_rank` / `weekly_rank` / `monthly_rank` |
| `switch` | `contribution_rank` / `today_rank` / `current_week_rank` / `current_month_rank` |
| `scene` | 可选；实测省略可用 |
| `page` | 页码，从 1 开始 |
| `page_size` | 每页数量；实测 100 可用 |
| `platform` | `web` |
| `web_location` | `444.8` |

`type` 与 `switch` 必须成对：

| 榜单 | `type` | `switch` |
| --- | --- | --- |
| 在线榜 | `online_rank` | `contribution_rank` |
| 日榜 | `daily_rank` | `today_rank` |
| 周榜 | `weekly_rank` | `current_week_rank` |
| 月榜 | `monthly_rank` | `current_month_rank` |

匿名实测四种组合都返回 `code=0`；在线榜 `count=931`、`item` 100 条（`page_size=100`）。日/周/月榜实测 `count=0` 但 `item` 仍有数据，**不要把 `count=0` 当成空榜**。

响应 `data`：

- `count`、`count_text`、`count_format`、`desc_format`、`tips_text`、`config`、`non_expandable`、`bottom_guide`、`list_end_prompt`
- `own_info`：登录用户自己的排名信息；匿名时为 `null`
- `item[]`：`uid`、`name`、`face`、`rank`、`score`、`medal_info`、`guard_level`、`wealth_level`、`is_mystery`、`uinfo`、`icon_show`
  - `medal_info`：`guard_level`、`medal_color_start`、`medal_color_end`、`medal_color_border`、`medal_name`、`level`、`target_id`、`is_light`
  - `uinfo`：`uid`、`base`（`name`、`face`、`name_color`、`is_mystery`、`risk_ctrl_info`、`origin_info`、`official_info`、`name_color_str`）、`medal`、`wealth`、`title`、`guard` 等

真实节选：

```json
{
  "code": 0,
  "message": "OK",
  "data": {
    "count": 931,
    "item": [
      {
        "uid": 272292041,
        "name": "你出院怎么和我保证的",
        "face": "https://i2.hdslb.com/bfs/face/8060d66f2e958c3975110cdf13f15e8b87400dd6.jpg",
        "rank": 1,
        "score": 302,
        "medal_info": {
          "guard_level": 0, "medal_name": "德云色", "level": 33,
          "medal_color_start": 7996451, "medal_color_end": 15304379,
          "medal_color_border": 7996451, "target_id": 8739477, "is_light": 1
        },
        "guard_level": 0,
        "wealth_level": 28,
        "is_mystery": false,
        "uinfo": {"uid": 272292041, "base": {"name": "你出院怎么和我保证的"}}
      }
    ],
    "own_info": null,
    "tips_text": "",
    "count_text": "931"
  }
}
```

### 4.2 高能榜 / 在线榜

```text
GET https://api.live.bilibili.com/xlive/general-interface/v1/rank/getOnlineGoldRank
```

参数：`roomId`（**驼峰**）、`ruid`、`page`、`pageSize`（**驼峰**）。匿名实测 `roomId=545068&ruid=8739477&page=1&pageSize=20` 返回 `code=0`。

响应 `data`：

- `onlineNum`、`onlineNumText`、`tips_text`、`value_text`、`ab`
- `OnlineRankItem[]`（**大写 O**）：`userRank`、`uid`、`name`、`face`、`score`、`medalInfo`、`guard_level`、`wealth_level`、`is_mystery`、`uinfo`
- `ownInfo`：匿名时是 `{uid:0, rank:-1, ...}` 的占位对象，不是 `null`

真实节选：

```json
{
  "code": 0,
  "message": "OK",
  "data": {
    "onlineNum": 935,
    "OnlineRankItem": [
      {
        "userRank": 1, "uid": 272292041, "name": "你出院怎么和我保证的",
        "face": "https://i2.hdslb.com/bfs/face/8060d66f2e958c3975110cdf13f15e8b87400dd6.jpg",
        "score": 302, "medalInfo": null, "guard_level": 0,
        "wealth_level": 28, "is_mystery": false,
        "uinfo": {"uid": 272292041, "base": {"name": "你出院怎么和我保证的"}}
      }
    ],
    "ownInfo": {"uid": 0, "rank": -1, "score": 0},
    "tips_text": "投喂、点赞、发弹幕均可上榜",
    "value_text": "贡献值",
    "onlineNumText": "935"
  }
}
```

### 4.3 大航海榜（Top 榜）

```text
GET https://api.live.bilibili.com/xlive/app-room/v2/guardTab/topListNew
```

参数：`ruid`、`roomid`（**小写、无下划线**）、`page`、`page_size`、`typ`（可选；实测 `typ=1` 和省略都可用）。匿名实测 `ruid=8739477&roomid=545068&page=1&page_size=10` 返回 `code=0`。

响应 `data`：

- `info`：`num`（总人数）、`page`（总页数）、`now`（当前页）、`achievement_level`、`anchor_guard_achieve_level`、`achievement_icon_src`、`buy_guard_icon_src`、`rule_doc_src`、`ex_background_src`、`color_start`、`color_end`、`tab_color`、`title_color`
- `top3[]`、`list[]`：`ruid`、`rank`、`accompany`、`uinfo`、`score`
- `my_follow_info`：`accompany_days`、`auto_renew`、`renew_remind`、`rank`、`ruid`、`uinfo`、`expired_time`
- `guard_warn`：`is_warn`、`warn`、`expired`、`will_expired`、`address`
- `exist_benefit`、`remind_benefit`、`ab`、`remind_msg`、`typ`、`extop`、`guard_leader`、`main_text`、`sub_text`、`btn_type`、`prompt_text`

真实节选：

```json
{
  "code": 0,
  "message": "OK",
  "data": {
    "info": {"num": 297, "page": 30, "now": 1, "achievement_level": 2, "anchor_guard_achieve_level": 100},
    "top3": [{"ruid": 8739477, "rank": 1, "accompany": 1912, "uinfo": {"uid": 47692094, "base": {"name": "深野昂在龙宫"}}, "score": 0}],
    "list": [{"ruid": 8739477, "rank": 4, "accompany": 1907, "uinfo": {"uid": 22394698}, "score": 0}],
    "my_follow_info": {"accompany_days": 0, "auto_renew": 0, "rank": 0, "ruid": 0},
    "guard_warn": {"is_warn": false, "warn": "", "expired": 0, "will_expired": 0, "address": ""},
    "exist_benefit": true,
    "typ": 1
  }
}
```

### 4.4 大航海成员列表

```text
GET https://api.live.bilibili.com/xlive/app-ucenter/v1/guard/MainGuardCardAll
```

参数：`ruid`、`page`、`page_size`。匿名实测 `ruid=8739477&page=1&page_size=20` 返回 `code=0`。

响应 `data`：

- `guard_top_list[]`：`uid`、`ruid`、`rank`、`username`、`face`、`is_alive`、`guard_level`、`guard_sub_level`、`follow_time`、`first_follow_time`
- `achievement_level`、`has_more`、`total_count`、`anchor_guard_achieve_level`

`guard_level`：1=总督，2=提督，3=舰长（来自现有客户端约定）。

真实节选：

```json
{
  "code": 0,
  "message": "OK",
  "data": {
    "guard_top_list": [
      {
        "uid": 34678579, "ruid": 8739477, "rank": 1, "username": "英二zzz",
        "face": "https://i1.hdslb.com/bfs/garb/13c80f9ec8e6481e04227ab5cae5379406b92c72.png",
        "is_alive": 0, "guard_level": 1, "guard_sub_level": 0,
        "follow_time": 0, "first_follow_time": 0
      }
    ],
    "achievement_level": 2,
    "has_more": 1,
    "total_count": 297,
    "anchor_guard_achieve_level": 100
  }
}
```

### 4.5 其他榜单/大航海相关接口

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 大航海权益获奖名单 | GET `/xlive/general-interface/v1/guardBenefit/WinListByUser` | `page`、`page_size` |
| 大航海卡片刷新 | GET `/xlive/general-interface/v1/guard/GuardCardRefresh` | `uid` |
| 大航海荣耀渲染 | GET `/xlive/guard-interface/v1/guard/getGloryRender` | 未从注解提取 |
| 粉丝勋章表情检查 | GET `/xlive/general-interface/v1/medal/CheckMedalEmoji` | `emoji_id`、`emoji_level`、`identity`、`ruid` |
| 用户勋章墙 | GET `/xlive/web-ucenter/user/MedalWall` | `target_id` |
| 用户勋章信息 | GET `/xlive/app-ucenter/v1/fansMedal/user_medal_info` | 未从注解提取 |
| 粉丝勋章详情 | GET `/fans_medal/v1/fans_medal/details` | 未从注解提取 |
| 佩戴粉丝勋章 | POST `/fans_medal/v1/fans_medal/wear_medal` | 未从注解提取 |
| 开通/改名勋章 | POST `/fans_medal/v1/medal/open`、`/fans_medal/v1/medal/rename` | 未从注解提取 |
| 勋章墙/勋章获取 | GET `/fans_medal/v2/medal/get`、`/fans_medal/v2/FansMedal/live_check_gain` | 未从注解提取 |
| 购买粉丝勋章 | POST `/link_group/v1/member/buy_medal` | 未从注解提取 |
| 主播荣耀卡 | GET `/xlive/app-room/v1/card/card_glory_info` | `uid` |
| 作者卡 | GET `/xlive/app-room/v1/card/card_up` | `uid`、`entry_from` |
| 用户卡 | GET `/xlive/app-ucenter/v2/card/user` | `uid`、`ruid`、`source` |
| 主播卡 | GET `/xlive/app-ucenter/v2/card/anchor` | 未从注解提取 |
| 用户标题列表 | GET `/xlive/app-ucenter/v1/user_title/GetTitles` | `data_version` |
| 佩戴标题 | POST `/xlive/app-ucenter/v1/user_title/WearTitle` | `title`、`effect_id`、`room_id` |
| 当前佩戴标题 | GET `/xlive/app-ucenter/v2/title/wearing` | 无 |
| 新标题动画 | GET `/xlive/app-ucenter/v2/title/GetNewAnimationInfo` | 未从注解提取 |

## 5. 弹幕、聊天与房间管理

### 5.1 发送弹幕

App 端：

```text
POST https://api.live.bilibili.com/xlive/app-room/v1/dM/sendmsg
```

APK 注解为 `FieldMap`（Map 表单），需要登录 + App 签名。具体字段可参考 Web 端 `msg/send`（bdFun/PiliPlus 现有实现）：

```text
bubble=0, msg, color=16777215, mode=1, dm_type, emoticonOptions,
room_type=0, jumpfrom=0, reply_mid, reply_attr=0, replay_dmid,
statistics={"appId":100,"platform":5}, reply_type=0, reply_uname="",
fontsize=25, rnd, roomid, csrf, csrf_token
```

Web 端：`POST https://api.live.bilibili.com/msg/send`，需要 Cookie + csrf，PiliPlus 还会做 WBI 签名（`web_location=444.8`）。

### 5.2 弹幕历史/配置/置顶/语音

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 弹幕历史（App） | GET `/xlive/app-room/v1/dM/gethistory` | `room_id`、`scene`、`room_type`；Header `X-Live-Room-Password` |
| 弹幕历史（Web） | GET `/xlive/web-room/v1/dM/gethistory` | `roomid` |
| 弹幕配置 | GET `/xlive/app-room/v1/dM/GetDMConfigByGroup` | `room_id`、`room_type` |
| 置顶弹幕 | POST `/xlive/app-room/v1/dM/pin` | `action`、`room_id`、`id_str`、`msg` |
| 语音弹幕 | POST `/xlive/app-room/v1/dM/SendVoiceDmMsg` | `FieldMap` |
| 语音上传/ASR | POST `/xlive/app-room/v1/dM/asr` | 未从注解提取（Multipart） |
| 弹幕配置设置 | POST `/xlive/app-room/v1/dM/AjaxSetConfig` | 未从注解提取 |
| 获取全部弹幕配置 | GET `/xlive/app-room/v1/dM/GetAll` | 未从注解提取 |
| 弹幕互动详情 | GET `/xlive/app-room/v1/dm/interaction/detail` | `id` |
| 弹幕互动投票 | POST `/xlive/app-room/v1/dm/interaction/doVote` | `room_id`、`interaction_id`、`option_id`、`vote_id`、`msg`、`rnd`、`live_id` |
| 弹幕互动点击 | POST `/xlive/app-room/v1/dm/interaction/doPlacement` | `interaction_id`、`room_id`、`type`、`sub_type`、`relative_id` |

### 5.3 表情

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 房间表情包 | GET `/xlive/web-ucenter/v2/emoticon/GetEmoticons` | `platform=pc`、`room_id` |
| 输入框表情 | GET `/xlive/web-ucenter/v2/emoticon/GetDmInputBoxEmoticons` | 未从注解提取 |
| 表情引导 | GET `/xlive/web-ucenter/v1/emoticon/GetEmoticonGuide` | `room_id` |

### 5.4 点赞/进房/举报/屏蔽/禁言

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 点赞互动（App） | POST `/xlive/web-ucenter/v1/interact/likeInteract` | `roomid`、`live_status`、`av_id` |
| 点赞上报（App） | POST `/xlive/app-ucenter/v1/like_info_v3/like/likeReportV3` | `room_id`、`anchor_id`、`uid`、`click_time` |
| 点赞上报（Web） | POST `/xlive/web-ucenter/v1/like/like_report_v3` | `room_id`、`anchor_id`、`uid`、`click_time` |
| 进房上报 | POST `/xlive/app-room/v1/index/roomEntryAction` | `room_id`、`platform`、`jumpFrom`、`noHistory` |
| 房间举报 | POST `/xlive/app-room/v1/index/roomReportAction` | `room_id`、`type`、`scene` |
| 房间举报（旧） | POST `/room/v1/Room/report` | `room_id`、`picUrl`、`reason` |
| 录制举报 | POST `/xlive/app-room/v1/record/report` | `rid`、`pic_url`、`reason` |
| 弹幕举报 | POST `/xlive/app-ucenter/v1/dMReport/Report` | `roomid`、`tuid`、`msg`、`reason`、`reason_id`、`danmaku_ts`、`danmaku_sign`、`file_id`、`dm_type`、`id_str` |
| 举报原因 | GET `/xlive/app-ucenter/v1/dMReport/ForReason` | 无 |
| 添加屏蔽词 | POST `/xlive/app-ucenter/v1/banned/AddShieldKeyword` | `keyword` |
| 删除屏蔽词 | POST `/xlive/app-ucenter/v1/banned/DelShieldKeyword` | `keyword` |
| 屏蔽词列表 | POST `/xlive/app-ucenter/v1/banned/GetShieldKeywordList` | 无 |
| 添加屏蔽用户 | POST `/xlive/app-ucenter/v1/banned/AddShieldUser` | `shield_uid` |
| 删除屏蔽用户 | POST `/xlive/app-ucenter/v1/banned/DelShieldUser` | `shield_uid` |
| 屏蔽用户列表 | GET `/xlive/app-ucenter/v1/banned/GetShieldUserList` | 无 |
| 添加禁言用户 | POST `/xlive/app-ucenter/v1/banned/AddSilentUser` | `room_id`、`tuid`、`msg`、`msg_time`、`hour`、`type`、`live_id` |
| 解除禁言 | POST `/xlive/app-ucenter/v1/banned/DelSilentUser` | `room_id`、`tuid` |
| 添加黑名单 | POST `/xlive/app-ucenter/v2/xbanned/banned/AddBlack` | 未从注解提取 |
| 任命房管 | POST `/xlive/app-ucenter/v1/roomAdmin/appoint` | `uid` |
| 撤销房管 | POST `/xlive/app-ucenter/v1/roomAdmin/dismiss` | `uid` |
| 内容检查 | POST `/xlive/general-interface/v1/govern/CheckContent` | `content` |
| 移除红点告警 | POST `/xlive/general-interface/v1/redAlarm/remove` | `module`、`ruid`、`room_id` |
| 弹幕 ACK | POST `/xlive/open-interface/v1/dm/message_ack` | `terminal`、`sequence` |
| 用户屏蔽（Web） | POST `/liveact/shield_user` | 见 BiliPai 实现 |
| 用户禁言（Web） | POST `/liveact/user_silent` | 见 BiliPai 实现 |
| 屏蔽词（Web） | POST `/xlive/web-ucenter/v1/banned/AddShieldKeyword`、`DelShieldKeyword` | `keyword` |
| 弹幕举报（Web） | POST `/xlive/web-ucenter/v1/dMReport/Report` | 见 BiliPai 实现 |

### 5.5 房间用户/主播信息

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 房间用户信息（App） | GET `/xlive/app-room/v1/index/getInfoByUser` | `room_id`、`from`、`task_id`、`jump_from`、`support_type`、`not_mock_enter_effect`、`share_reflow`；Header `X-Live-Room-Password` |
| 房间用户信息（Web） | GET `/xlive/web-room/v1/index/getInfoByUser` | `room_id`、`from` |
| 用户额外信息 | GET `/xlive/app-room/v1/index/GetUserExtraInfo` | `room_id`、`area_id`、`parent_area_id` |
| 主播信息（App） | GET `/xlive/app-room/v1/masterInfo/get_master_info` | `uid` |
| 主播信息（Web） | GET `/live_user/v1/Master/info` | `uid` |
| 用户卡 | GET `/xlive/app-ucenter/v2/card/user` | `uid`、`ruid`、`source` |
| 用户信息 | GET `/xlive/app-ucenter/v1/user/get_user_info` | 无 |
| 主播房间信息 | GET `/xlive/app-ucenter/v1/room/GetInfo` | `uId` |

## 6. SuperChat

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| SC 列表（Web） | GET `/av/v1/SuperChat/getMessageList` | `room_id`；匿名实测 `data.list` 可能为 `null` |
| SC 单条（Web） | GET `/av/v1/SuperChat/getMessage` | `room_id`；无 SC 时返回 `code=1` |
| SC 消息信息 | GET `/av/v1/SuperChat/messageInfo` | 未从注解提取 |
| SC 翻译 | GET `/av/v1/SuperChat/messageTranslate` | 未从注解提取 |
| SC 举报 | POST `/av/v1/SuperChat/report` | `id`、`roomid`、`uid`、`msg`、`reason`、`ts`、`sign`、`reason_id`、`token`、`id_str`、`csrf_token`、`csrf`、`visit_id` |
| SC 删除 | POST `/av/v1/SuperChat/remove` | 未从注解提取 |
| SC 举报原因 | GET `/av/v1/SuperChat/forMsgReason` | 未从注解提取 |
| SC 上传图片 | POST `/xlive/general-interface/v1/superChat/uploadImage` | 未从注解提取 |
| SC 审核 ACK | POST `/xlive/general-interface/v1/superChat/ackForAudit` | 未从注解提取 |

`getInfoByRoom` 的 `data.super_chat` 也包含：`status`、`jump_url`、`icon`、`ranked_mark`、`message_list`、`sc_manager`。

## 7. PK / 连麦 / 互动

### 7.1 PK 与 battle

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| PK 信息 | GET `/xlive/pk-interface/v1/pk/info` | `pk_id`、`room_id` |
| PK 关系 | GET `/xlive/pk-interface/v1/pk/getRelationByUids` | `target_uids` |
| 接力目标配置 | GET `/xlive/pk-interface/v1/pk/getRelayTargetConf` | 无 |
| 设置接力目标 | POST `/xlive/pk-interface/v1/pk/setRelayTargetConf` | `relay_target_type`、`relay_target_votes` |
| 下一个接力 | POST `/xlive/pk-interface/v1/pk/nextRelay` | 无 |
| 解散对手 | POST `/xlive/pk-interface/v1/pk/dismissReunionOpponent` | `pk_id` |
| Battle 信息 | GET `/xlive/pk-interface/v1/battle/getInfoById` | `pk_id`、`room_id`、`pk_version`、`is_anchor` |
| Battle 条件列表 | GET `/xlive/pk-interface/v1/battle/conditionList` | `room_id` |
| Battle 加入 | GET `/xlive/pk-interface/v1/battle/join` | `room_id`、`battle_type`、`theme_id`；Header `X-Event-TraceID` |
| Battle 面板 | GET `/xlive/pk-interface/v1/battle/pkPanel` | `room_id`、`device`、`pk_info`、`live_model` |
| Battle 记录 | GET `/xlive/pk-interface/v1/battle/pkRecordList` | `room_id`、`pk_type`、`mid` |
| Battle 抽卡 | POST `/xlive/pk-interface/v1/battle/pkScoreMultiDraw` | `room_id`、`pk_id`、`card_no` |
| Battle 投票 | POST `/xlive/pk-interface/v1/battle/pkScoreMultiVote` | `pk_id`、`room_id`、`card_no` |
| Battle 用户推荐处理 | GET `/xlive/pk-interface/v1/battle/pkUserRecHandle` | `invited_id`、`type`、`uid`、`token`、`checkbox_checked` |
| Battle 设置条件 | POST `/xlive/pk-interface/v1/battle/setCondition` | `room_id`、`condition_type`、`condition_value` |
| Battle 任务挂件 | GET `/xlive/pk-interface/v1/battle/GetPkTaskWidget` | `room_id` |
| 取消 PK 匹配 | GET `/xlive/general-interface/v1/battle/cancel` | `room_id`、`battle_type`、`sub_type`、`need_warn`；Header `X-Event-TraceID` |
| PK 预检查 | GET `/xlive/general-interface/v1/battle/pkPreCheck` | `room_id`、`pk_version`、`uid`；Header `X-Event-TraceID` |
| 多人 PK 观众 | GET `/xlive/general-interface/v2/pk/audience` | `room_id`、`pk_id` |
| 逃跑信息 | GET `/xlive/general-interface/v2/pk/checkEscape` | `room_id`、`pk_id` |
| 跨 PK 成员选择 | POST `/xlive/general-interface/v2/pk/crossPkMemberSelect` | `room_id`、`anchor_uid`、`biz_session_id`、`pk_members` |
| 退出多人 PK | POST `/xlive/general-interface/v2/pk/exit` | `stop_pk`、`anchor_uid` |
| 是否在 PK 面板 | GET `/xlive/general-interface/v2/pk/inPkPanel` | `room_id` |
| PK 玩法文案开关 | POST `/xlive/general-interface/v2/pk/pkPlayTextSwitch` | `room_id`、`pk_id` |
| 发起多人 PK | POST `/xlive/general-interface/v2/pk/startMutiPK` | `biz_session_id`、`mutipk_type`、`invite_uid`、`invited_type`、`invited_type_label`、`anchor_uid`、`score_mode`、`invite_uids` |

### 7.2 连麦/多语音/视频连线

完整清单见附录 A1/A4/A5。常用：

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 多语音申请列表 | GET `/xlive/app-room/v1/multiVoice/MultiVoiceApplicationList` | `anchor_uid` |
| 多语音申请 | POST `/xlive/app-room/v2/multiVoice/Application` | `event`、`uid`、`want_position`、`cdn`；Header `X-Event-TraceID` |
| 多语音回复 | POST `/xlive/app-room/v2/multiVoice/ApplicationReply` | `uid`、`mid`、`reply_type`；Header `X-Event-TraceID` |
| 多语音邀请 | POST `/xlive/app-room/v2/multiVoice/Invitation` | `uid`、`mid`、`want_position`；Header `X-Event-TraceID` |
| 多语音模式 | GET `/xlive/app-room/v1/multiVoice/MVModeInfo` | `room_id`、`anchor_uid`、`mode` |
| 多语音 PK 开始/结束 | POST `/xlive/app-room/v2/multiVoice/MVStartPK`、`MVEndPK` | `room_id`、`anchor_uid`、`duration`、`mode`、`anchor_join`、`biz_session_id`；Header `X-Event-TraceID` |
| 多语音聊天列表 | GET `/xlive/app-room/v1/multiVoice/QueryChatList` | `max_sess_ts`、`room_id` |
| 多语音配置 | GET `/xlive/app-room/v1/multiVoice/QueryPeiPeiConf` | 无 |
| 设置多语音配置 | POST `/xlive/app-room/v1/multiVoice/SetPeiPeiConf` | `display_online` |
| 语音连线申请列表 | GET `/xlive/app-room/v1/voiceConn/applicationList` | `room_id`、`uid` |
| 语音连线申请 | POST `/xlive/app-room/v1/voiceConn/userApplication` | `apply_type`、`category`、`uid`、`room_id`、`msg`、`jumpfrom`、`track_id`、`action_id`、`pay_amount`、`ruid`；Header `X-Event-TraceID` |
| 结束语音连线 | GET `/xlive/app-room/v1/voiceConn/endVoiceConn` | `room_id`、`voice_channel`；Header `X-Event-TraceID` |
| 视频连线申请列表 | GET `/xlive/app-room/v2/multiUserConn/ApplicationList` | `room_id` |
| 视频连线申请 | POST `/xlive/app-room/v2/multiUserConn/Apply` | `room_id`、`apply_type`、`msg`、`jumpfrom`、`track_id`、`pay_amount`、`action_id` |
| 视频连线权限 | GET `/xlive/app-room/v2/multiUserConn/RoomCan` | `room_id` |
| 视频连线竞价 | POST `/xlive/app-room/v2/multiUserConn/BidUp` | `room_id`、`ruid`、`conn_type`、`add_amount` |
| 视频连线预竞价 | GET `/xlive/app-room/v2/multiUserConn/PreBidUp` | `ruid`、`room_id`、`conn_type` |
| 视频连线控制 | POST `/xlive/app-room/v2/multiUserConn/VideoControl` | `biz_session_id`、`room_id`、`enabled`、`video_content_type` |
| 视频连线房间信息 | GET `/xlive/app-room/v1/videoConnection/getConnectionRoomInfo` | `room_id`、`uid` |
| 通用互动处理 | POST `/xlive/app-room/v1/universalInteract/Handle` | `peer_uid`、`biz_session_id`、`action`、`action_type`、`source`、`room_id` |
| 通用互动踢出 | POST `/xlive/app-room/v1/universalInteract/Kick` | `biz_session_id`、`peer_uid`、`anchor_uid`、`room_id`；Header `X-Event-TraceID` |
| 通用互动静音 | POST `/xlive/app-room/v1/universalInteract/Mute` | `biz_session_id`、`target_uid`、`mute_control_type`、`connect_type`、`active`、`room_id`、`anchor_uid` |
| 通用互动退出 | POST `/xlive/app-room/v1/universalInteract/Quit` | 未从注解提取 |
| 通用互动布局 | GET `/xlive/app-room/v2/universalInteract/LayoutData` | `layout_id` |
| 通用互动信息 | GET `/xlive/app-room/v2/universalInteract/UniversalInfo` | `biz_session_id`、`room_id` |
| 观众通用互动信息 | GET `/xlive/app-room/v2/universalInteract/UniversalInfoForAudience` | `biz_session_id`、`room_id` |
| 切换聚光灯 | POST `/xlive/app-room/v2/universalInteract/SwitchSpotlight` | `biz_session_id`、`switch_mode`、`spotlight_uid`、`room_id` |

## 8. 房间装饰、标题、卡片、皮肤

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 用户卡 | GET `/xlive/app-ucenter/v2/card/user` | `uid`、`ruid`、`source` |
| 主播卡 | GET `/xlive/app-ucenter/v2/card/anchor` | 未从注解提取 |
| 用户标题列表 | GET `/xlive/app-ucenter/v1/user_title/GetTitles` | `data_version` |
| 佩戴标题 | POST `/xlive/app-ucenter/v1/user_title/WearTitle` | `title`、`effect_id`、`room_id` |
| 当前佩戴标题 | GET `/xlive/app-ucenter/v2/title/wearing` | 无 |
| 新标题动画 | GET `/xlive/app-ucenter/v2/title/GetNewAnimationInfo` | 未从注解提取 |
| 直播面板 Tab | GET `/xlive/app-ucenter/v2/livePanel/tabs` | `room_id`、`room_type`、`panel_type`、`is_entry_room` |
| 面板图标红点 | POST `/xlive/app-ucenter/v2/livePanel/AckIconMessage` | `biz_id`、`uid`、`icon_widget`、`widget_id` |
| 关注卡展示时间 | POST `/xlive/app-ucenter/v1/follow_card/follow_card/AddFollowCardShowTime` | `uid`、`room_id` |
| 用户引导状态 | POST `/xlive/app-ucenter/v1/guide/guide/setUserGuideStatus` | `uid`、`guide_type` |
| 官方房间事件 | GET `/xlive/app-ucenter/v1/official_room/officialRoom/GetOfficialRoomEvent` | `room_id` |
| 付费直播信息 | GET `/xlive/app-ucenter/v1/payPlay/getInfo` | `room_id` |
| 主播房间信息 | GET `/xlive/app-ucenter/v1/room/GetInfo` | `uId` |
| 用户信息 | GET `/xlive/app-ucenter/v1/user/get_user_info` | 无 |
| 设置房间配置 | POST `/xlive/app-ucenter/v1/conf/SetConf` | 未从注解提取 |
| 内部房间鉴权 | POST `/xlive/app-ucenter/v1/internalRoom/Auth` | `room_id`、`live_token`、`uid` |
| 内部房间绑定 | POST `/xlive/app-ucenter/v1/internalRoom/Bind` | `room_id`、`token`、`uid` |
| 预约日历 | GET `/xlive/app-ucenter/v2/schedule/GetReserveCalendarInfo` | 未从注解提取 |
| 预约信息 | GET `/xlive/app-ucenter/v2/schedule/GetReserveInfo` | 未从注解提取 |
| 添加预约 | POST `/xlive/app-ucenter/v2/schedule/AddReserve` | 未从注解提取 |
| 删除预约 | POST `/xlive/app-ucenter/v2/schedule/DelReserve` | 未从注解提取 |
| 关闭图片 | POST `/xlive/app-ucenter/v2/schedule/ClosePicture` | 未从注解提取 |
| 首页订阅 | POST `/xlive/app-ucenter/v1/activity/subscription` | `aid`、`type`、`status` |
| 直播游戏广告素材 | GET `/xlive/app-ucenter/v1/ad/adLiveGame/getAdLiveGameMaterial` | 未从注解提取 |
| 贴纸 | GET `/xlive/app-room/v1/stickers/getStickers` | `id` |
| 演播室列表 | GET `/xlive/app-room/v1/studio/getStudioList` | `room_id` |
| 主播信息 | GET `/xlive/app-room/v1/masterInfo/get_master_info` | `uid` |
| 房间进度条/标签 | GET `/xlive/app-room/v1/index/getProgressBarInfo` | `roomid` |
| 虚拟热度风暴 | GET `/xlive/app-room/v1/index/getVirtualThermalStormInfo` | `room_id` |
| 房间入口信息 | GET `/xlive/app-room/v1/index/getRoomPostEntryInfo` | `room_id` |
| 分享配置 | GET `/xlive/app-room/v1/index/shareConf` | `room_id`、`target_platform` |
| 密码房校验 | GET `/xlive/app-room/v1/index/verifyRoomPwd` | `room_id`、`pwd` |
| 触发互动 | POST `/xlive/app-room/v1/index/TrigerInteract` | `roomid`、`interact_type` |

## 9. 抽奖、红包、天选、风暴

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 抽奖信息（App） | GET `/xlive/lottery-interface/v1/lottery/getLotteryInfo` | 未从注解提取 |
| 抽奖信息（Web） | GET `/xlive/lottery-interface/v1/lottery/getLotteryInfoWeb` | `roomid`（BiliPai 使用） |
| 天选时刻加入 | POST `/xlive/lottery-interface/v1/storm/Join` | 未从注解提取 |
| 天选获奖记录 | GET `/xlive/lottery-interface/v1/Anchor/AwardRecord` | `next_id`、`month`、`uid` |
| 天选用户获奖记录 | GET `/xlive/lottery-interface/v1/anchor/GetUserAwardRecord` | `page`、`page_size` |
| 天选地址信息 | POST `/xlive/lottery-interface/v1/Anchor/GiveAddressInfo` | `address_id`、`source`、`id`、`uid`、`recipient`、`phone`、`address` |
| 人气红包详情 | GET `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketDetail` | `room_id`、`ruid`、`rp_type` |
| 人气红包领取 | POST `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketDraw` | `room_id`、`ruid`、`lot_id`、`spm_id`、`jump_from`、`session_id` |
| 人气红包中奖名单 | GET `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketGetWinners` | `lot_id`、`write_off_only` |
| 人气红包历史 | GET `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketHistory` | `page`、`page_size`、`rp_type` |
| 发人气红包 | POST `/xlive/lottery-interface/v1/popularityRedPocket/SendRedPocket` | `ruid`、`room_id`、`red_pocket_id`、`danmu_msg`、`live_statistics`、`context_type`、`context_id`、`parent_area_id`、`area_id`、`duration`、`battery_info` |
| 红包结果 | GET `/xlive/lottery-interface/v1/red_pocket/get_result` | 未从注解提取 |
| 红包加入 | POST `/xlive/lottery-interface/v1/red_pocket/join` | 未从注解提取 |
| 天选/风暴旧接口 | GET `/lottery/v1/Storm/appGetAllBeats`、`getMyBeats`；POST `/lottery/v1/Storm/setMyBeats` | 未从注解提取 |
| 抽奖奖励列表/领取 | GET `/lottery/v1/Award/award_list`；POST `/lottery/v1/Award/award_receive` | 未从注解提取 |
| 虚拟热度风暴 | GET `/xlive/app-room/v1/index/getVirtualThermalStormInfo` | `room_id` |
| 风暴节拍 | GET `/appRoom/stormBeats` | 未从注解提取 |

## 10. 直播间电商/购物

直播间内的购物袋/商品接口（完整清单见附录 A1/A7/A8）：

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 购物袋信息 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/get_shopping_info` | 未从注解提取 |
| 购物车列表 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/get_shopping_cart_list` | 未从注解提取 |
| 购物车状态 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/get_shopping_cart_status` | 未从注解提取 |
| 购物助手列表 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/get_shopping_assistant_list` | 未从注解提取 |
| 商品列表 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/get_goods_list_by_goods_id` | 未从注解提取 |
| 商品预约日历 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/get_reserve_calendar_info` | 未从注解提取 |
| 订阅商品直播 | POST `/xlive/e-commerce-interface/v1/ecommerce-user/subscribe_goods_live` | 未从注解提取 |
| 用户购买记录 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/user_get_goods_record_info` | 未从注解提取 |
| 用户去购买 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/user_goto_buy` | 未从注解提取 |
| 热门购买 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/user_hot_buy` | 未从注解提取 |
| 淘宝跳转 | GET `/xlive/e-commerce-interface/v1/ecommerce-user/get_taobao_jump_url` | 未从注解提取 |
| 直播间专属券 | GET `/mall-cbp/web/xlive/e-commerce-interface/v1/ecommerce-user/fetch_room_exclusive_coupon` | 未从注解提取 |
| 专属券详情 | GET `/mall-cbp/web/xlive/e-commerce-interface/v1/ecommerce-user/get_room_exclusive_coupon_detail` | 未从注解提取 |
| 最新商品信息 | GET `/mall-cbp/web/xlive/e-commerce-interface/v1/ecommerce-user/get_shopping_latest_goods_info` | 未从注解提取 |

`getInfoByRoom` 的 `data.shopping_info` 也包含房间购物信息。

## 11. 主播侧/开播/房间管理

完整清单见附录 A2/A5/A6。常用：

| 接口 | 方法/路径 | 参数 |
| --- | --- | --- |
| 创建直播间 | POST `/xlive/app-blink/v1/preLive/CreateRoom` | `scene` |
| 匿名开播统计 | GET `/xlive/app-blink/v1/preLive/GetAnonymityStat` | 未从注解提取 |
| 开播素材 | GET `/xlive/app-blink/v1/material/ListMaterialsV3` | `mtp`、`material_source`、`device` |
| 开播事件列表 | GET `/xlive/app-blink/v1/reportIndex/EventList` | 未从注解提取 |
| 开播事件上报 | POST `/xlive/app-blink/v1/reportIndex/EventAction` | 未从注解提取 |
| 开播语音连接 | POST `/xlive/app-blink/v1/voiceConn/startVoiceConn` | 未从注解提取 |
| 开播 PK 列表 | GET `/xlive/app-blink/v1/pk/GetList` | `page`、`pageSize` |
| 开播 PK 搜索关注 | GET `/xlive/app-blink/v1/pk/SearchAttentionList` | `search`、`page` |
| 开播 PK 互关列表 | GET `/xlive/app-blink/v1/pk/getMutualPeopleList` | `page` |
| 开播 PK 推荐 | GET `/xlive/app-blink/v2/universalInteract/RecommendList` | `session_id`、`label` |
| 开播 PK 搜索 | GET `/xlive/app-blink/v2/universalInteract/Search` | `search`、`page`、`label` |
| 开播 PK 匹配列表 | POST `/xlive/app-blink/v2/universalInteract/MatchList` | `type`、`parent_area_id_list`、`level_list`、`last_id` |
| 开播 PK 匹配配置 | GET `/xlive/app-blink/v2/universalInteract/GetMatchSelect` | 无 |
| 开播 PK 连接 | POST `/xlive/app-blink/v2/universalInteract/Connect` | `peer_uid`、`business_label`、`cancel_current`、`invited_type`、`match_hall_id` |
| 开播 PK 取消邀请 | POST `/xlive/app-blink/v2/universalInteract/CancelMatchInvite` | 无 |
| 开播 PK 布局 | GET `/xlive/app-blink/v2/universalInteract/LayoutData` | `layout_id` |
| 开播 PK 信息 | GET `/xlive/app-blink/v2/universalInteract/UniversalInfo` | `biz_session_id`、`room_id` |
| 开播 PK 批量推荐 | GET `/xlive/app-blink/v2/universalInteract/BatchRecommendList` | `label_map` |
| 开播通用互动处理 | POST `/xlive/app-blink/v1/universalInteract/Handle` | `peer_uid`、`biz_session_id`、`action`、`action_type`、`source`、`room_id` |
| 开播通用互动静音 | POST `/xlive/app-blink/v1/universalInteract/Mute` | `biz_session_id`、`target_uid`、`mute_control_type`、`connect_type`、`active`、`room_id` |
| 开播通用互动退出 | POST `/xlive/app-blink/v1/universalInteract/Quit` | Header `X-Event-TraceID` |
| 开播多语音模式 | GET `/xlive/app-blink/v1/multiVoice/MVModeInfo` | `room_id`、`anchor_uid`、`mode` |
| 开播多语音 PK | POST `/xlive/app-blink/v2/multiVoice/MVStartPK`、`MVEndPK` | `room_id`、`anchor_uid`、`duration`、`mode`、`anchor_join`、`biz_session_id`；Header `X-Event-TraceID` |
| 主播团队信息 | GET `/xlive/anchor-team/v1/info` | `room_id`、`need_more` |
| 主播团队 PK 信息 | GET `/xlive/anchor-team/v1/pk/info` | `room_id` |
| 选择团队成员 | POST `/xlive/anchor-team/v1/select_member` | `room_id`、`target_ruid` |

## 12. WebSocket 实时消息

### 12.1 连接流程

1. 调 `getDanmuInfo`（App 或 Web）拿 `token` 和 `host_list`。
2. 连接 `wss://{host}:{wss_port}/sub`（`host_list[].host` + `wss_port`）。
3. 发送认证包：`operation=7`，JSON body：

```json
{"uid": 0, "roomid": 545068, "protover": 3, "platform": "web", "type": 2, "key": "<token>"}
```

4. 每 30 秒发送心跳包：`operation=2`。
5. 接收消息：`operation=5`，body 可能是 Brotli（`protover=3`）或 zlib 压缩，解压后是 JSON；`cmd` 字段区分消息类型。

包格式（16 字节头）：`total_length(4) + header_length(4, 16) + protover(2) + operation(4) + sequence(4)`，网络字节序。

### 12.2 常用 `cmd`

| `cmd` | 说明 | 关键字段 |
| --- | --- | --- |
| `DANMU_MSG` | 普通弹幕 | `info[1]` 文本、`info[2]` 用户、`info[3]` 勋章、`info[4]` 等级、`info[7]` guard_level、`info[9]` 检查信息；`info[0][15]` 现代用户/额外信息 |
| `SEND_GIFT` / `COMBO_SEND` / `SPECIAL_GIFT` | 送礼/连击/特殊礼物 | `data.uname`、`data.giftName` / `gift_name`、`data.num` / `total_num`、`data.giftId`、`data.price`、`data.coin_type`、`data.combo_num` 等 |
| `GUARD_BUY` / `USER_TOAST_MSG` | 开通/续费大航海 | `data.username` / `uname`、`data.guard_level`、`data.num`、`data.role_name` |
| `SUPER_CHAT_MESSAGE` / `SUPER_CHAT_MESSAGE_JPN` | SuperChat | `data.id`、`data.uid`、`data.message`、`data.price`、`data.time` / `duration`、`data.start_time`、`data.end_time`、`data.user_info`、`data.background_color`、`data.background_bottom_color`、`data.message_font_color`、`data.token`、`data.ts` |
| `SUPER_CHAT_MESSAGE_DELETE` | 删除 SC | `data.ids` / `message_ids` |
| `INTERACT_WORD` / `INTERACT_WORD_V2` | 进房/关注/分享 | `data.uname`、`data.uid`、`data.msg_type`（2 关注、3 分享、其他进房） |
| `WATCHED_CHANGE` | 看过人数变化 | `data.text_large`、`data.text_small` |
| `ONLINE_RANK_COUNT` | 高能榜在线人数 | `data.count` |
| `ONLINE_RANK_V2` | 高能榜更新 | 官方 APK 中由 `LiveRoomUserRankEntranceServiceImpl` 处理；字段以实际消息为准 |
| `ONLINE_RANK` | 在线榜更新 | 官方 APK 中存在该命令 |
| `GOLD_RANK` | 高能榜/金瓜子榜相关 | 官方 APK 中存在该命令 |
| `ROOM_RANK` | 房间榜单更新 | 常见于旧版/部分房间；字段以实际消息为准 |
| `ROOM_REAL_TIME_MESSAGE_UPDATE` | 房间实时信息更新 | `data.title` 等 |
| `ROOM_CHANGE` | 房间信息变更 | `data.title` 等 |
| `ROOM_SILENT_ON` / `ROOM_SILENT_OFF` | 开启/关闭等级禁言 | 无关键字段 |
| `ROOM_BLOCK_MSG` | 用户被禁言 | 无关键字段 |
| `ROOM_ADMINS` | 房管列表变更 | 以实际消息为准 |
| `LIKE_INFO_V3_UPDATE` / `LIKE_INFO_V3_CLICK` | 点赞数/点赞动画 | 以实际消息为准 |
| `ENTRY_EFFECT` / `WELCOME` / `WELCOME_GUARD` | 进房特效/欢迎 | 以实际消息为准 |
| `PK_BATTLE_*` / `BATTLE_*` | PK 开始/过程/结束/结算 | 以实际消息为准 |
| `POPULARITY_RED_POCKET_*` | 人气红包状态 | 以实际消息为准 |
| `ANCHOR_LOT_*` | 天选时刻状态 | 以实际消息为准 |
| `DM_INTERACTION` | 弹幕互动（投票/关注） | `data.type`、`data.data`（JSON 字符串） |
| `RECALL_DANMU_MSG` | 撤回弹幕 | `data.target_id` |
| `PLAYURL_RELOAD` / `LIVE` | 播放地址刷新/开播 | `data.playurl` 等 |
| `PREPARING` | 主播暂未开播 | 无关键字段 |
| `CUT_OFF` / `CUT_OFF_V2` / `WARNING` | 被切断/警告 | `msg` / `message` / `data.msg` |

> 官方 APK 中还存在更多命令（如 `COLLABORATION_LIVE_ONLINE`、`ONLINE_RANK_TOP3` 等）。接入时建议按 `cmd` 前缀/白名单处理，未知命令忽略，不要因未知命令崩溃。

## 13. bdFun 接入建议

### 13.1 现有代码位置

- 直播接口：`infra/bili/.../LiveApi.kt`、`LiveApi2.kt`、`BiliLiveRepository.kt`
- 直播消息解码：`infra/bili/.../mapper/BiliLiveMessageDecoder.kt`
- 直播 WebSocket：`infra/bili/.../live/LiveDanmakuClient.kt`
- 直播页面：`presentation/live/`、`feature/live/`
- 领域接口：`core/domain/.../LiveRepository.kt`、`LiveDanmakuConnection.kt`、`LivePlayback.kt`

### 13.2 建议新增

1. 在 `infra:bili` 新增直播榜单/礼物分片（例如 `LiveRankApi`、`LiveGiftApi`），复用现有 `BiliApiContext` 请求网关；不要往 `BiliApi` 堆逻辑。
2. 榜单接口（`queryContributionRank`、`getOnlineGoldRank`、`guardTab/topListNew`、`MainGuardCardAll`）匿名可用，可直接走现有 Web 请求层；如果遇到 `-352`，再补 WBI。
3. 礼物面板/房间信息/播放/弹幕服务器等 App 端接口需要 App 签名；在现有 `signAppParams` 基础上显式传入直播 appkey/appsec（`1d8b6e7d45233436` / `560c52ccd288fed045859ed18bffd973`），不要复用 `BILI_APP_KEY`。
4. 礼物面板的 `gift_config.base_config.list` 与 `room_gift_list` 需要按 `id`/`gift_id` 关联；不要只解析 `gold_list` 就以为拿到了礼物名称。
5. 榜单字段命名不统一：`medal_info` vs `medalInfo`、`OnlineRankItem` vs `item`、`roomId`/`pageSize` vs `room_id`/`page_size`；DTO 要按接口分别定义，不要复用同一个模型硬套。
6. 礼物发送/背包/用户信息/进房上报等需要登录；先做登录态判断，失败时给出明确错误，不要静默空列表。
7. WebSocket 新增命令处理时，沿用 `BiliLiveMessageDecoder` 的 `cmd.substringBefore(':')` 归一化；未知命令忽略；`ONLINE_RANK_V2`/`ONLINE_RANK_COUNT` 可用于实时刷新高能榜，但最终榜单仍以 HTTP 接口为准。

### 13.3 验收清单

- 匿名打开任意直播间：房间信息、播放地址、弹幕历史、贡献榜、高能榜、大航海榜、大航海成员列表、礼物面板都能出数据。
- 登录后：背包、送礼、进房上报、点赞、弹幕发送、房管/禁言等写操作可用；失败时有明确错误。
- 切换房间/短号：先用 `room_init` 解析真实 `room_id`，所有接口使用真实房间号；`ruid` 使用主播 uid。
- 榜单分页：`page`/`page_size` 正确；日/周/月榜 `count=0` 时仍展示 `item`。
- 礼物面板：`gold_list` 的 `gift_id` 能在 `gift_config.base_config.list` 中找到名称/价格/图标；`tab_list` 的 `tab_id` 能用于 `tabRoomGiftList`。
- WebSocket：认证成功、30 秒心跳、Brotli 解压、`DANMU_MSG`/`SEND_GIFT`/`GUARD_BUY`/`SUPER_CHAT_MESSAGE`/`ONLINE_RANK_COUNT` 能解析；未知命令不崩溃。
- 断网/接口失败：页面有错误态或兜底，不白屏。

## 14. 验证记录（2026-12-24）

匿名实测通过：

- `room/v1/Room/room_init`、`room/v1/Room/get_info`
- `xlive/web-room/v1/index/getH5InfoByRoom`
- `xlive/web-room/v2/index/getRoomPlayInfo`
- `xlive/app-room/v1/index/getInfoByRoom`（App 签名）
- `xlive/app-room/v2/index/getRoomPlayInfo`（App 签名）
- `xlive/app-room/v1/index/getDanmuInfo`（App 签名）
- `xlive/app-room/v1/dM/gethistory`、`xlive/web-room/v1/dM/gethistory`
- `xlive/app-room/v1/giftPanel/roomGiftList`（App 签名）
- `xlive/app-room/v1/giftPanel/getGiftDetail`（App 签名）
- `xlive/app-room/v1/giftPanel/tabRoomGiftList`（App 签名）
- `xlive/general-interface/v1/rank/queryContributionRank`（四种榜单）
- `xlive/general-interface/v1/rank/getOnlineGoldRank`
- `xlive/app-room/v2/guardTab/topListNew`
- `xlive/app-ucenter/v1/guard/MainGuardCardAll`
- `xlive/app-ucenter/v2/card/user`
- `live_user/v1/Master/info`
- `av/v1/SuperChat/getMessageList`、`getMessage`

匿名失败/需登录：

- `xlive/web-room/v1/index/getInfoByRoom`：`-352`（需 WBI/风控头）
- `xlive/web-room/v1/index/getDanmuInfo`：`-352`（需 WBI + buvid3）
- `xlive/app-room/v1/gift/bag_list`：`-101`（需登录）
- `xlive/app-room/v1/index/getInfoByUser`：`-101`（需登录）
- `xlive/app-room/v1/index/getProgressBarInfo`：`-400`（仅 `roomid` 时；可能需 App 签名/更多参数）

未匿名验证（需登录/写操作）：

- 礼物发送、背包发送、弹幕发送、点赞、进房上报、房管/禁言/屏蔽、PK/连麦写操作、抽奖/红包领取等。

## 15. 快速验证命令

榜单类（匿名，直接 curl）：

```bash
curl -sS -A 'Mozilla/5.0' \
  'https://api.live.bilibili.com/xlive/general-interface/v1/rank/queryContributionRank?room_id=545068&ruid=8739477&type=online_rank&switch=contribution_rank&page=1&page_size=10&platform=web&web_location=444.8'

curl -sS -A 'Mozilla/5.0' \
  'https://api.live.bilibili.com/xlive/general-interface/v1/rank/getOnlineGoldRank?roomId=545068&ruid=8739477&page=1&pageSize=20'

curl -sS -A 'Mozilla/5.0' \
  'https://api.live.bilibili.com/xlive/app-room/v2/guardTab/topListNew?ruid=8739477&roomid=545068&page=1&page_size=10'

curl -sS -A 'Mozilla/5.0' \
  'https://api.live.bilibili.com/xlive/app-ucenter/v1/guard/MainGuardCardAll?ruid=8739477&page=1&page_size=20'
```

App 端礼物面板（需要 App 签名；下面这段 Python 实测返回 `code=0`）：

```python
import hashlib, urllib.parse, time, urllib.request, json

APPKEY = "1d8b6e7d45233436"
APPSEC = "560c52ccd288fed045859ed18bffd973"

def live_get(path, extra):
    p = {
        "appkey": APPKEY, "build": "8430300", "version": "8.43.0",
        "mobi_app": "android", "platform": "android", "device": "android",
        "device_name": "android", "device_type": "0", "network": "wifi",
        "c_locale": "zh_CN", "s_locale": "zh_CN", "channel": "master",
    }
    p.update({k: str(v) for k, v in extra.items()})
    p["ts"] = str(int(time.time()))
    q = "&".join(k + "=" + urllib.parse.quote(str(p[k]), safe="") for k in sorted(p))
    p["sign"] = hashlib.md5((q + APPSEC).encode()).hexdigest()
    url = "https://api.live.bilibili.com" + path + "?" + urllib.parse.urlencode(p)
    req = urllib.request.Request(url, headers={
        "User-Agent": "Mozilla/5.0 BiliDroid/8.43.0 (bbcallen@gmail.com) os/android model/android mobi_app/android build/8430300 channel/master innerVer/8430300 osVer/15 network/2",
        "Referer": "https://live.bilibili.com/545068",
    })
    return json.loads(urllib.request.urlopen(req, timeout=30).read())

print(live_get("/xlive/app-room/v1/giftPanel/roomGiftList", {
    "room_id": "545068", "ruid": "8739477",
    "area_parent_id": "3", "area_id": "662", "source": "0",
}).get("code"))
```

## 16. APK 证据（类名/方法名）

以下类名来自官方 APK 8.7.18 的 dex 注解/类结构，便于核对：

- 房间信息：`com.bilibili.bililive.extension.api.room.RoomApi#getInfoByRoomSupportCache` → `/xlive/app-room/v1/index/getInfoByRoom`，返回 `BiliLiveRoomInfo`。
- 弹幕服务器：`com.bilibili.bililive.extension.api.danmaku.DanmakuApi#getRoomSocketConfigV3` → `/xlive/app-room/v1/index/getDanmuInfo`，返回 `BiliLiveSocketConfig`。
- 播放地址：`com.bilibili.bililive.blps.liveplayer.apis.LivePlayerRequestInterceptor` + `getRoomPlayInfoV2` → `/xlive/app-room/v2/index/getRoomPlayInfo`，返回 `LiveRoomPlayerInfo`。
- 礼物面板：`com.bilibili.bililive.biz.uicommon.gift.LiveRoomGiftInfo`；`getGiftRoomGiftInfo` → `/xlive/app-room/v1/giftPanel/roomGiftList`。
- 礼物详情：`getGiftConfigByIds` → `/xlive/app-room/v1/giftPanel/getGiftDetail`，返回 `LiveGiftsAllConfig`。
- 礼物 Tab：`getPrivilegedList` → `/xlive/app-room/v1/giftPanel/tabRoomGiftList`，返回 `BiliLiveGiftPrivileges`。
- 背包：`getPlayerBag` → `/xlive/app-room/v1/gift/bag_list`，返回 `BiliLivePackageData`。
- 送礼：`com.bilibili.bililive.biz.sendgift.api.LiveSendGiftApiService` 的 `sendGoldGift`、`sendSilverGift`、`sendBags`、`sendInteractivePayGift`；请求接口 `ILiveSendGiftRequest`。
- 贡献榜：`getContributionRank` → `/xlive/general-interface/v1/rank/queryContributionRank`，返回 `BiliLiveContributionRank`。
- 高能榜：`getMobileTabRanks` → `/xlive/general-interface/v1/rank/getOnlineGoldRank`，返回 `BiliLiveMobileRank`。
- 大航海榜：`com.bilibili.bililive.room.biz.global.feed.i#getGuardTopList` → `/xlive/app-room/v2/guardTab/topListNew`，返回 `BiliLiveGuardTopList`。
- 公共参数/签名：`com.bilibili.bililive.infra.network.interceptor.LiveCommonHostRequestInterceptor`、`DefaultRequestInterceptor`。
- 实时榜单命令：`com.bilibili.bililive.room.ui.roomv3.ranks` 处理 `ONLINE_RANK_V2`、`ONLINE_RANK_COUNT`、`COLLABORATION_LIVE_ONLINE`；`BiliLiveRankRem` 定义 `GOLD_RANK`、`GUARD`、`ONLINE_RANK`；`BiliLiveOnLineRankData`、`BiliLiveOnlineRankCount` 为对应数据模型。

## 附录 A：APK 提取的直播间端点全量清单

> 来源：官方 APK 8.7.18 的 Retrofit 注解（`dexdump -a`）与 dex 字符串表。参数列只列业务参数/请求头；App 端接口还会由拦截器统一追加公共参数并签名（见正文“公共参数与签名”）。

> 说明：`QueryMap`/`FieldMap` 表示该接口使用 Map 传参，具体键名需看调用方；`—` 表示注解中未声明业务参数。部分接口为 App 端/主播侧/电商/活动接口，是否属于你的接入范围请按需取舍。

### A1. 房间核心（/xlive/app-room/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/app-room/v1/card/card_glory_info` | Query:uid | `getCardGloryInfo` |
| GET | `/xlive/app-room/v1/card/card_up` | Query:uid; Query:entry_from | `getAuthorCardInfo` |
| GET | `/xlive/app-room/v1/dM/GetDMConfigByGroup` | Query:room_id; Query:room_type | `getDanmuConfigV4` |
| POST | `/xlive/app-room/v1/dM/SendVoiceDmMsg` | FieldMap | `sendVoiceDanmaku` |
| GET | `/xlive/app-room/v1/dM/gethistory` | Query:room_id; Query:scene; Header:X-Live-Room-Password; Query:room_type | `getRoomHistoryMsg` |
| POST | `/xlive/app-room/v1/dM/pin` | Field:action; Field:room_id; Field:id_str; Field:msg | `postTopMsg` |
| POST | `/xlive/app-room/v1/dM/sendmsg` | FieldMap | `sendDanmaku` |
| GET | `/xlive/app-room/v1/dm/interaction/detail` | Query:id | `getDanmakuVoteInfo` |
| POST | `/xlive/app-room/v1/dm/interaction/doPlacement` | Field:interaction_id; Field:room_id; Field:type; Field:sub_type; Field:relative_id | `onClickCommonLaunchCardClick` |
| POST | `/xlive/app-room/v1/dm/interaction/doVote` | Field:room_id; Field:interaction_id; Field:option_id; Field:vote_id; Field:msg; Field:rnd; Field:live_id | `doDanmakuVote` |
| GET | `/xlive/app-room/v1/gift/NeedTipRecharge` | Query:from; Query:needGold | `needTipRecharge` |
| POST | `/xlive/app-room/v1/gift/TipRechargeAction` | Field:from; Field:action | `tipRechargeAction` |
| GET | `/xlive/app-room/v1/gift/bag_list` | Query:room_id; Query:receive_users | `getPlayerBag` |
| GET | `/xlive/app-room/v1/giftPanel/getGiftDetail` | Query:gift_ids; Query:room_id; Query:area_parent_id; Query:area_id; Query:source | `getGiftConfigByIds` |
| GET | `/xlive/app-room/v1/giftPanel/giftMessageV2` | Query:room_id; Query:target_id; Query:gift_id; Query:price; Query:coin_type; Query:is_fans_club_ticket; Query:gift_attrs; Query:anchor_guest; Query:upgrade_original_gift_id | `getGiftMessage` |
| GET | `/xlive/app-room/v1/giftPanel/giftSource` | Query:gift_id | `getGiftPanelLocationData` |
| GET | `/xlive/app-room/v1/giftPanel/roomGiftList` | Query:room_id; Query:ruid; Query:area_parent_id; Query:area_id; Query:source; Query:attr; Query:receive_users; Query:base_version; Query:scene | `getGiftRoomGiftInfo` |
| GET | `/xlive/app-room/v1/giftPanel/tabRoomGiftList` | Query:room_id; Query:area_parent_id; Query:area_id; Query:source; Query:tab_id; Query:receive_users | `getPrivilegedList` |
| POST | `/xlive/app-room/v1/giftPopup/giftPopupVerify` | Field:room_id; Field:popup_type | `giftPopupVerify` |
| GET | `/xlive/app-room/v1/index/GetUserExtraInfo` | Query:room_id; Query:area_id; Query:parent_area_id | `getUserExtraInfo` |
| POST | `/xlive/app-room/v1/index/TrigerInteract` | Field:roomid; Field:interact_type | `triggerInteract` |
| GET | `/xlive/app-room/v1/index/getDanmuInfo` | Query:room_id; Query:free_type; Query:is_anchor | `getRoomSocketConfigV3` |
| GET | `/xlive/app-room/v1/index/getInfoByRoom` | Query:room_id; Header:X-Live-Room-Password; Query:hardware_info; QueryMap; Query:gaia_vtoken; Query:jump_from; Query:network | `getInfoByRoomSupportCache` |
| GET | `/xlive/app-room/v1/index/getInfoByUser` | Query:room_id; Query:from; Query:task_id; Query:jump_from; Query:support_type; Query:not_mock_enter_effect; Query:share_reflow; Header:X-Live-Room-Password | `getInfoByUser` |
| GET | `/xlive/app-room/v1/index/getInfoByUser` | Query:room_id; Query:from; Query:task_id; Query:jump_from; Query:support_type; Query:not_mock_enter_effect; Query:action; Query:share_reflow; Header:X-Live-Room-Password | `getInfoByUserSupportCache` |
| GET | `/xlive/app-room/v1/index/getMatchInfo` | Query:room_id | `requestMatchRoomInfo` |
| GET | `/xlive/app-room/v1/index/getOffLiveList` | Query:room_id; Query:area_id; Query:qn; Query:device_name; Query:https_url_req; Query:network | `getLiveRecommend` |
| GET | `/xlive/app-room/v1/index/getProgressBarInfo` | Query:roomid | `getPlayTagList` |
| GET | `/xlive/app-room/v1/index/getRoomPostEntryInfo` | Query:room_id | `getRoomPostEntryInfo` |
| GET | `/xlive/app-room/v1/index/getVirtualThermalStormInfo` | Query:room_id | `getVirtualThermalStorm` |
| POST | `/xlive/app-room/v1/index/roomEntryAction` | Field:room_id; Field:platform; Field:jumpFrom; Field:noHistory | `roomEntryAction` |
| POST | `/xlive/app-room/v1/index/roomReportAction` | Field:room_id; Field:type; Field:scene | `liveRoomReportAction` |
| GET | `/xlive/app-room/v1/index/shareConf` | Query:room_id; Query:target_platform | `getShareConf` |
| GET | `/xlive/app-room/v1/index/verifyRoomPwd` | Query:room_id; Query:pwd | `verifyRoomPwd` |
| GET | `/xlive/app-room/v1/masterInfo/get_master_info` | Query:uid | `getLiveRoomUpInfo` |
| GET | `/xlive/app-room/v1/multiVoice/GetPeipeiIdentity` | — | `getPeipeiIdentity` |
| GET | `/xlive/app-room/v1/multiVoice/InvitationList` | Query:mid | `invitationList` |
| GET | `/xlive/app-room/v1/multiVoice/MVModeInfo` | Query:room_id; Query:anchor_uid; Query:mode | `getMVModeInfo` |
| GET | `/xlive/app-room/v1/multiVoice/MultiVoiceApplicationList` | Query:anchor_uid | `applicationList` |
| GET | `/xlive/app-room/v1/multiVoice/QueryChatList` | Query:max_sess_ts; Query:room_id | `querySessionList` |
| GET | `/xlive/app-room/v1/multiVoice/QueryPeiPeiConf` | — | `querySwitchWithMultiVoiceSetting` |
| POST | `/xlive/app-room/v1/multiVoice/SetPeiPeiConf` | Field:display_online | `setSwitchWithMultiVoiceSetting` |
| POST | `/xlive/app-room/v1/multiVoice/UpdateLiveRoomSingleUnread` | Field:talker_id | `clearSession` |
| GET | `/xlive/app-room/v1/pk/GetInfoById` | Query:room_id; Query:pk_version | `getVSInfo` |
| POST | `/xlive/app-room/v1/record/report` | Field:rid; Field:pic_url; Field:reason | `liveRecordReport` |
| GET | `/xlive/app-room/v1/stickers/getStickers` | Query:id | `getStickerById` |
| GET | `/xlive/app-room/v1/studio/getStudioList` | Query:room_id | `getStudioInfo` |
| POST | `/xlive/app-room/v1/universalInteract/Handle` | Field:peer_uid; Field:biz_session_id; Field:action; Field:action_type; Field:source; Field:room_id | `acceptOrRejectJoinChannelV2` |
| POST | `/xlive/app-room/v1/universalInteract/Handle` | Field:peer_uid; Field:biz_session_id; Field:action; Field:action_type; Field:source; Field:room_id | `handleLiveRoom` |
| POST | `/xlive/app-room/v1/universalInteract/Kick` | Field:biz_session_id; Field:peer_uid; Field:anchor_uid; Field:room_id; Header:X-Event-TraceID | `removeV2` |
| POST | `/xlive/app-room/v1/universalInteract/Mute` | Field:biz_session_id; Field:target_uid; Field:mute_control_type; Field:connect_type; Field:active; Field:room_id; Field:anchor_uid | `muteForC` |
| POST | `/xlive/app-room/v1/universalInteract/Quit` | Header:X-Event-TraceID | `quitInteractLinkForC` |
| GET | `/xlive/app-room/v1/videoConnection/getConnectionRoomInfo` | Query:room_id; Query:uid | `getVideoLinkInfo` |
| GET | `/xlive/app-room/v1/voiceConn/applicationList` | Query:room_id; Query:uid | `getVoiceJoinList` |
| GET | `/xlive/app-room/v1/voiceConn/endVoiceConn` | Query:room_id; Query:voice_channel; Header:X-Event-TraceID | `stopVoiceConnect` |
| POST | `/xlive/app-room/v1/voiceConn/userApplication` | Field:apply_type; Field:category; Field:uid; Field:room_id; Field:msg; Field:jumpfrom; Field:track_id; Field:action_id; Field:pay_amount; Field:ruid; Header:X-Event-TraceID | `voiceApplyCreate` |
| GET | `/xlive/app-room/v2/guardTab/topListNew` | Query:ruid; Query:roomid; Query:page; Query:page_size; Query:typ | `getGuardTopList` |
| GET | `/xlive/app-room/v2/index/getRoomPlayInfo` | Query:room_id; Query:no_playurl; Query:qn; Query:free_type; Query:http; Query:dolby; Query:network; Query:mask; Query:media_type; Query:only_video; Query:play_type; Query:protocol; Query:format; Query:codec; Query:device_name; Query:special_scenario; Query:supported_drms; Query:eotf; Header:X-Live-Room-Password; Header:X-Live-Room-B-Staff-Token; Query:req_reason; Query:cam_id | `getRoomPlayInfoV2` |
| GET | `/xlive/app-room/v2/index/getRoomPlayInfo` | Query:room_id; Query:no_playurl; Query:qn; Query:free_type; Query:http; Query:dolby; Query:network; Query:mask; Query:media_type; Query:only_video; Query:play_type; Query:protocol; Query:format; Query:codec; Query:device_name; Query:eotf; Query:special_scenario; Query:supported_drms; Header:X-Live-Room-Password; Header:X-Live-Room-B-Staff-Token | `getRoomPlayInfoV2` |
| GET | `/xlive/app-room/v2/multiUserConn/ApplicationList` | Query:room_id | `getVideoJoinList` |
| POST | `/xlive/app-room/v2/multiUserConn/Apply` | Field:room_id; Field:apply_type; Field:msg; Field:jumpfrom; Field:track_id; Field:pay_amount; Field:action_id | `videoLinkApply` |
| POST | `/xlive/app-room/v2/multiUserConn/BidUp` | Field:room_id; Field:ruid; Field:conn_type; Field:add_amount | `bidUp` |
| GET | `/xlive/app-room/v2/multiUserConn/PreBidUp` | Query:ruid; Query:room_id; Query:conn_type | `preBidUp` |
| GET | `/xlive/app-room/v2/multiUserConn/RoomCan` | Query:room_id | `getVideoJoinPermission` |
| POST | `/xlive/app-room/v2/multiUserConn/VideoControl` | Field:biz_session_id; Field:room_id; Field:enabled; Field:video_content_type | `videoControl` |
| POST | `/xlive/app-room/v2/multiVoice/Application` | Field:event; Field:uid; Field:want_position; Field:cdn; Header:X-Event-TraceID | `applicationV2` |
| POST | `/xlive/app-room/v2/multiVoice/ApplicationReply` | Field:uid; Field:mid; Field:reply_type; Header:X-Event-TraceID | `applicationReplyV2` |
| POST | `/xlive/app-room/v2/multiVoice/Invitation` | Field:uid; Field:mid; Field:want_position; Header:X-Event-TraceID | `invitationV2` |
| POST | `/xlive/app-room/v2/multiVoice/MVEndPK` | Field:room_id; Field:anchor_uid; Field:pk_id; Field:biz_session_id; Header:X-Event-TraceID | `endPKV2` |
| POST | `/xlive/app-room/v2/multiVoice/MVStartPK` | Field:room_id; Field:anchor_uid; Field:duration; Field:mode; Field:anchor_join; Field:biz_session_id; Header:X-Event-TraceID | `startPKV2` |
| GET | `/xlive/app-room/v2/universalInteract/LayoutData` | Query:layout_id | `getLayoutDataForC` |
| POST | `/xlive/app-room/v2/universalInteract/SwitchSpotlight` | Field:biz_session_id; Field:switch_mode; Field:spotlight_uid; Field:room_id | `switchSpotlight` |
| GET | `/xlive/app-room/v2/universalInteract/UniversalInfo` | Query:biz_session_id; Query:room_id | `getUniversalInfoForC` |
| GET | `/xlive/app-room/v2/universalInteract/UniversalInfoForAudience` | Query:biz_session_id; Query:room_id | `getUniversalInfoWithoutRtcForC` |

### A2. 用户/管理/主播侧（/xlive/app-ucenter/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| POST | `/xlive/app-ucenter/v1/activity/subscription` | Field:aid; Field:type; Field:status | `postHomeSubscription` |
| GET | `/xlive/app-ucenter/v1/ad/adLiveGame/getAdLiveGameMaterial` | QueryMap | `getAdLiveCardMaterial` |
| POST | `/xlive/app-ucenter/v1/banned/AddShieldKeyword` | Field:keyword | `addDanmakuShieldKeyword` |
| POST | `/xlive/app-ucenter/v1/banned/AddShieldUser` | Field:shield_uid | `addShieldUser` |
| POST | `/xlive/app-ucenter/v1/banned/AddSilentUser` | Field:room_id; Field:tuid; Field:msg; Field:msg_time; Field:hour; Field:type; Field:live_id | `postUserSilent` |
| POST | `/xlive/app-ucenter/v1/banned/DelShieldKeyword` | Field:keyword | `removeDanmakuShieldKeyword` |
| POST | `/xlive/app-ucenter/v1/banned/DelShieldUser` | Field:shield_uid | `delShieldUser` |
| POST | `/xlive/app-ucenter/v1/banned/DelSilentUser` | Field:room_id; Field:tuid | `rmUserSilent` |
| POST | `/xlive/app-ucenter/v1/banned/GetShieldKeywordList` | — | `getDanmakuShieldKeywordList` |
| GET | `/xlive/app-ucenter/v1/banned/GetShieldUserList` | — | `getShieldUserList` |
| POST | `/xlive/app-ucenter/v1/conf/SetConf` | Field:type; Field:content; Field:target_id | `changeGuardTipsNotice` |
| GET | `/xlive/app-ucenter/v1/dMReport/ForReason` | — | `getTipOffReasons` |
| POST | `/xlive/app-ucenter/v1/dMReport/Report` | Field:roomid; Field:tuid; Field:msg; Field:reason; Field:reason_id; Field:danmaku_ts; Field:danmaku_sign; Field:file_id; Field:dm_type; Field:id_str | `postDanmuReport` |
| GET | `/xlive/app-ucenter/v1/fansMedal/user_medal_info` | Query:uid; Query:up_uid | `getWearedMedal` |
| POST | `/xlive/app-ucenter/v1/follow_card/follow_card/AddFollowCardShowTime` | Field:uid; Field:room_id | `postFollowCardShowed` |
| POST | `/xlive/app-ucenter/v1/guide/guide/setUserGuideStatus` | Field:uid; Field:guide_type | `postUserGuideStatus` |
| POST | `/xlive/app-ucenter/v1/internalRoom/Auth` | Field:room_id; Field:live_token; Field:uid | `verifyInnerToken` |
| POST | `/xlive/app-ucenter/v1/internalRoom/Bind` | Field:room_id; Field:token; Field:uid | `getInnerToken` |
| POST | `/xlive/app-ucenter/v1/like_info_v3/like/likeReportV3` | Query:room_id; Query:anchor_id; Query:uid; Query:click_time | `uploadLikeCount` |
| GET | `/xlive/app-ucenter/v1/official_room/officialRoom/GetOfficialRoomEvent` | Query:room_id | `getOfficialRoomEvent` |
| GET | `/xlive/app-ucenter/v1/payPlay/getInfo` | Query:room_id | `getPayLiveInfo` |
| GET | `/xlive/app-ucenter/v1/room/GetInfo` | Query:uId | `getStreamRoomInfo` |
| POST | `/xlive/app-ucenter/v1/roomAdmin/appoint` | Field:uid | `postAddRoomAdmin` |
| POST | `/xlive/app-ucenter/v1/roomAdmin/dismiss` | Field:uid | `postRemoveRoomAdmin` |
| GET | `/xlive/app-ucenter/v1/user/get_user_info` | — | `getUserSeeds2` |
| GET | `/xlive/app-ucenter/v1/user_title/GetTitles` | Query:data_version | `getAppUserTitle` |
| POST | `/xlive/app-ucenter/v1/user_title/WearTitle` | Field:title; Field:effect_id; Field:room_id | `wearTitle` |
| GET | `/xlive/app-ucenter/v2/card/anchor` | Query:uid; Query:room_owner_uid; Query:entry_from | `getAnchorCardInfo` |
| GET | `/xlive/app-ucenter/v2/card/user` | Query:uid; Query:ruid; Query:close_mystery; Query:mystery_special; Query:mystery_name; Query:canal; Query:source | `getFeedRoomUserCardInfo` |
| GET | `/xlive/app-ucenter/v2/card/user` | Query:uid; Query:ruid; Query:source | `getUserInfo` |
| POST | `/xlive/app-ucenter/v2/livePanel/AckIconMessage` | Field:biz_id; Field:uid; Field:icon_widget; Field:widget_id | `reqIconRedDotOrBubble` |
| GET | `/xlive/app-ucenter/v2/livePanel/tabs` | Query:room_id; Query:room_type; Query:panel_type; Query:is_entry_room | `getNewSettingInteractionData` |
| POST | `/xlive/app-ucenter/v2/schedule/AddReserve` | Field:sid; Field:uid; Field:anchor_id; Field:oid; Field:from; Field:typ | `addReserve` |
| POST | `/xlive/app-ucenter/v2/schedule/ClosePicture` | Field:uid; Field:anchor_id; Field:report_type | `closeCalendarBanner` |
| POST | `/xlive/app-ucenter/v2/schedule/DelReserve` | Field:sid; Field:uid; Field:anchor_id | `deleteReverse` |
| GET | `/xlive/app-ucenter/v2/schedule/GetReserveCalendarInfo` | Query:sid | `getReserveCalendarInfo` |
| GET | `/xlive/app-ucenter/v2/schedule/GetReserveInfo` | Query:uid; Query:report_type; Query:anchor_id | `getReserveInfo` |
| GET | `/xlive/app-ucenter/v2/title/GetNewAnimationInfo` | Query:uid; Query:is_need_eliminated; Query:id | `getNewAnimationInfo` |
| GET | `/xlive/app-ucenter/v2/title/wearing` | — | `getUserWaringTitle` |

### A3. 通用接口：榜单/大航海/互动（/xlive/general-interface/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/general-interface/v1/battle/cancel` | Query:room_id; Query:battle_type; Query:sub_type; Header:X-Event-TraceID; Query:need_warn | `cancelPkMatch` |
| GET | `/xlive/general-interface/v1/battle/pkPreCheck` | Query:room_id; Query:pk_version; Query:uid; Header:X-Event-TraceID | `getPkPreCheck` |
| GET | `/xlive/general-interface/v1/content/get` | Query:key | `getRevenueResourceConfig` |
| GET | `/xlive/general-interface/v1/fullScSpecialEffect/GetEffectConfListV2` | Query:room_id; Query:area_parent_id; Query:area_id; Query:source; Query:base_version | `getFullscreenAnimationConfigV2` |
| POST | `/xlive/general-interface/v1/govern/CheckContent` | Field:content | `checkContent` |
| GET | `/xlive/general-interface/v1/guard/GuardCardRefresh` | Query:uid | `refreshHomePageGuardRenewTip` |
| GET | `/xlive/general-interface/v1/guardBenefit/WinListByUser` | Query:page; Query:page_size | `getGuardBenefitsAwardList` |
| GET | `/xlive/general-interface/v1/medal/CheckMedalEmoji` | Query:emoji_id; Query:emoji_level; Query:identity; Query:ruid | `checkMedalEmoji` |
| GET | `/xlive/general-interface/v1/rank/getOnlineGoldRank` | Query:roomId; Query:ruid; Query:page; Query:pageSize | `getMobileTabRanks` |
| GET | `/xlive/general-interface/v1/rank/queryContributionRank` | Query:room_id; Query:ruid; Query:type; Query:switch; Query:scene | `getContributionRank` |
| POST | `/xlive/general-interface/v1/redAlarm/remove` | Query:module; Query:ruid; Query:room_id | `removeRedAlarm` |
| POST | `/xlive/general-interface/v1/superChat/ackForAudit` | Field:ids | `ackForAudit` |
| POST | `/xlive/general-interface/v1/superChat/uploadImage` | Part:None | `uploadImgNew` |
| GET | `/xlive/general-interface/v2/pk/audience` | Query:room_id; Query:pk_id | `getPkAudience` |
| GET | `/xlive/general-interface/v2/pk/checkEscape` | Query:room_id; Query:pk_id | `getEscapeInfo` |
| POST | `/xlive/general-interface/v2/pk/crossPkMemberSelect` | Query:room_id; Query:anchor_uid; Query:biz_session_id; Query:pk_members | `setPkMemberSelect` |
| POST | `/xlive/general-interface/v2/pk/exit` | Field:stop_pk; Field:anchor_uid | `exitMultiPk` |
| GET | `/xlive/general-interface/v2/pk/inPkPanel` | Query:room_id | `getInPkPanelInfo` |
| POST | `/xlive/general-interface/v2/pk/pkPlayTextSwitch` | Field:room_id; Field:pk_id | `switchPKPlayRuleText` |
| POST | `/xlive/general-interface/v2/pk/startMutiPK` | Field:biz_session_id; Field:mutipk_type; Field:invite_uid; Field:invited_type; Field:invited_type_label; Field:anchor_uid; Field:score_mode; Field:invite_uids | `startMultiPk` |
| POST | `/xlive/general-interface/v2/pk/startMutiPK` | Field:biz_session_id; Field:mutipk_type; Field:invite_uid; Field:invited_type; Field:invited_type_label; Field:anchor_uid; Field:pk_duration; Field:min_val | `startRelayPk` |

### A4. PK/连麦（/xlive/pk-interface/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| POST | `/xlive/pk-interface/multiVoice/MVVideoInviteFeedback` | Field:biz_session_id; Field:room_id; Field:inviter_uid; Field:action | `videoInviteFeedback` |
| GET | `/xlive/pk-interface/multiVoice/getPositionLabel` | Query:position; Query:room_id | `getPositionLabel` |
| POST | `/xlive/pk-interface/multiVoice/submitLabel` | Field:label_version; Field:room_id; Field:position_label_list | `submitLabel` |
| GET | `/xlive/pk-interface/v1/battle/GetPkTaskWidget` | Query:room_id | `getPkTaskWidget` |
| GET | `/xlive/pk-interface/v1/battle/conditionList` | Query:room_id | `getPkConditionList` |
| GET | `/xlive/pk-interface/v1/battle/getInfoById` | Query:pk_id; Query:room_id; Query:pk_version | `getBattleInfoV2` |
| GET | `/xlive/pk-interface/v1/battle/getInfoById` | Query:pk_id; Query:room_id; Query:pk_version; Query:is_anchor | `getPkBattleInfoV2` |
| GET | `/xlive/pk-interface/v1/battle/join` | Query:room_id; Query:battle_type; Header:X-Event-TraceID; Query:theme_id | `startPkMatch` |
| GET | `/xlive/pk-interface/v1/battle/pkPanel` | Query:room_id; Query:device; Query:pk_info; Query:live_model | `getMainPanelInfo` |
| GET | `/xlive/pk-interface/v1/battle/pkRecordList` | Query:room_id; Query:pk_type; Query:mid | `getPkHistoryDataList` |
| POST | `/xlive/pk-interface/v1/battle/pkScoreMultiDraw` | Query:room_id; Query:pk_id; Query:card_no | `drawCard` |
| POST | `/xlive/pk-interface/v1/battle/pkScoreMultiVote` | Query:pk_id; Query:room_id; Query:card_no | `pkScoreMultiVote` |
| GET | `/xlive/pk-interface/v1/battle/pkUserRecHandle` | Query:invited_id; Query:type; Query:uid; Query:token; Query:checkbox_checked | `pkUserRecHandle` |
| POST | `/xlive/pk-interface/v1/battle/setCondition` | Query:room_id; Query:condition_type; Query:condition_value | `postPkCondition` |
| POST | `/xlive/pk-interface/v1/pk/dismissReunionOpponent` | Field:pk_id | `dismissReunionOpponent` |
| GET | `/xlive/pk-interface/v1/pk/getRelationByUids` | Query:target_uids | `getRelationByUids` |
| GET | `/xlive/pk-interface/v1/pk/getRelayTargetConf` | — | `getRelayTargetConf` |
| GET | `/xlive/pk-interface/v1/pk/info` | Query:pk_id; Query:room_id | `getPkInfoV2` |
| POST | `/xlive/pk-interface/v1/pk/nextRelay` | — | `nextRelay` |
| POST | `/xlive/pk-interface/v1/pk/setRelayTargetConf` | Field:relay_target_type; Field:relay_target_votes | `setRelayTargetConf` |

### A5. 主播侧/开播/连麦（/xlive/app-blink/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/app-blink/v1/material/ListMaterialsV3` | Query:mtp; Query:material_source; Query:device | `queryByteEffectBeautyRes` |
| GET | `/xlive/app-blink/v1/multiVoice/MVModeInfo` | Query:room_id; Query:anchor_uid; Query:mode | `getMVModeInfo` |
| GET | `/xlive/app-blink/v1/pk/GetList` | Query:page; Query:pageSize | `getPkRecommendList` |
| GET | `/xlive/app-blink/v1/pk/SearchAttentionList` | Query:search; Query:page | `searchPKAnchors` |
| GET | `/xlive/app-blink/v1/pk/getMutualPeopleList` | Query:page | `getPkAttentionList` |
| POST | `/xlive/app-blink/v1/preLive/CreateRoom` | Field:scene | `createRoom` |
| POST | `/xlive/app-blink/v1/reportIndex/EventAction` | Field:event | `requestInvestigationParam` |
| GET | `/xlive/app-blink/v1/reportIndex/EventList` | — | `requestInvestigationEvent` |
| POST | `/xlive/app-blink/v1/universalInteract/Handle` | Field:peer_uid; Field:biz_session_id; Field:action; Field:action_type; Field:source; Field:room_id | `handle` |
| POST | `/xlive/app-blink/v1/universalInteract/Mute` | Field:biz_session_id; Field:target_uid; Field:mute_control_type; Field:connect_type; Field:active; Field:room_id | `muteForB` |
| POST | `/xlive/app-blink/v1/universalInteract/Quit` | Header:X-Event-TraceID | `quitInteractLinkForB` |
| POST | `/xlive/app-blink/v2/multiVoice/MVEndPK` | Field:room_id; Field:anchor_uid; Field:pk_id; Field:biz_session_id; Header:X-Event-TraceID | `endPK` |
| POST | `/xlive/app-blink/v2/multiVoice/MVStartPK` | Field:room_id; Field:anchor_uid; Field:duration; Field:mode; Field:anchor_join; Field:biz_session_id; Header:X-Event-TraceID | `startPK` |
| GET | `/xlive/app-blink/v2/universalInteract/BatchRecommendList` | Query:label_map | `getBatchPkRecommendList` |
| POST | `/xlive/app-blink/v2/universalInteract/CancelMatchInvite` | — | `cancelMatchInvite` |
| POST | `/xlive/app-blink/v2/universalInteract/Connect` | Field:peer_uid; Field:business_label; Field:cancel_current; Field:invited_type; Field:match_hall_id | `connect` |
| GET | `/xlive/app-blink/v2/universalInteract/GetMatchSelect` | — | `getPkMatchConfig` |
| GET | `/xlive/app-blink/v2/universalInteract/LayoutData` | Query:layout_id | `getLayoutDataForB` |
| POST | `/xlive/app-blink/v2/universalInteract/MatchList` | Field:type; Field:parent_area_id_list; Field:level_list; Field:last_id | `getPkMatchHallList` |
| GET | `/xlive/app-blink/v2/universalInteract/RecommendList` | Query:session_id; Query:label | `getVoiceRoomPkRecommendList` |
| GET | `/xlive/app-blink/v2/universalInteract/Search` | Query:search; Query:page; Query:label | `searchPKAnchorsV2` |
| GET | `/xlive/app-blink/v2/universalInteract/UniversalInfo` | Query:biz_session_id; Query:room_id | `getUniversalInfoForB` |

### A6. 主播团队（/xlive/anchor-team/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/anchor-team/v1/info` | Query:room_id; Query:need_more | `getAnchorTeamInfo` |
| GET | `/xlive/anchor-team/v1/pk/info` | Query:room_id | `getAnchorTeamPkInfo` |
| POST | `/xlive/anchor-team/v1/select_member` | Field:room_id; Field:target_ruid | `selectAnchorTeamMember` |

### A7. 礼物/钱包/支付（/xlive/revenue/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/revenue/v1/payLimit/getConfig` | — | `getConsumptionManagerData` |
| POST | `/xlive/revenue/v1/payLimit/updateConfig` | Field:user_switch; Field:price | `updateUserConsumptionManagerData` |
| GET | `/xlive/revenue/v1/wallet/getCurrencyData` | — | `getCurrencyData` |
| GET | `/xlive/revenue/v1/wallet/myWallet` | Query:need_bp | `getMyWallet` |
| POST | `/xlive/revenue/v2/gift/sendBagMultiUser` | Field:ruid; Field:receive_users; Field:gift_id; Field:gift_num; Field:biz_code; Field:biz_id; Field:storm_beat_id; Field:bag_id; Field:live_statistics; Field:all_flag; Field:request_action_id | `sendBags` |
| POST | `/xlive/revenue/v2/gift/sendGoldMultiUser` | Field:ruid; Field:receive_users; Field:gift_id; Field:gift_num; Field:price; Field:biz_code; Field:biz_id; Field:storm_beat_id; Field:live_statistics; Field:request_action_id | `sendGoldGift` |
| POST | `/xlive/revenue/v2/gift/sendGoldMultiUser` | Field:ruid; Field:receive_users; Field:gift_id; Field:gift_num; Field:price; Field:biz_code; Field:biz_id; Field:storm_beat_id; Field:live_statistics | `sendGoldGiftLite` |
| POST | `/xlive/revenue/v2/gift/sendSilverMultiUser` | Field:ruid; Field:receive_users; Field:gift_id; Field:gift_num; Field:price; Field:biz_code; Field:biz_id; Field:storm_beat_id; Field:live_statistics; Field:request_action_id | `sendSilverGift` |
| GET | `/xlive/revenue/v2/giftStream/payRecord` | Query:coin_type; Query:page_size | `getPayRecord` |
| GET | `/xlive/revenue/v2/giftStream/payRecord` | Query:coin_type; Query:page_size; QueryMap | `getPayRecord` |

### A8. 抽奖/红包/天选（/xlive/lottery-interface/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/lottery-interface/v1/Anchor/AwardRecord` | Query:next_id; Query:month; Query:uid | `getAnchorAwardList` |
| POST | `/xlive/lottery-interface/v1/Anchor/GiveAddressInfo` | Field:address_id; Field:source; Field:id; Field:uid; Field:recipient; Field:phone; Field:address | `editAnchorAwardAddressInfo` |
| GET | `/xlive/lottery-interface/v1/anchor/GetUserAwardRecord` | Query:page; Query:page_size | `getChosenJourneyAwardList` |
| GET | `/xlive/lottery-interface/v1/lottery/getLotteryInfo` | Query:roomid; Query:need_guard | `getLotteryInfo` |
| GET | `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketDetail` | Query:room_id; Query:ruid; Query:rp_type | `getPopularRedPacketPanelInfo` |
| POST | `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketDraw` | Field:room_id; Field:ruid; Field:lot_id; Field:spm_id; Field:jump_from; Field:session_id | `joinPopularRedPacketInfo` |
| GET | `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketGetWinners` | Query:lot_id; Query:write_off_only | `getGuardRedPacketResult` |
| GET | `/xlive/lottery-interface/v1/popularityRedPocket/RedPocketHistory` | Query:page; Query:page_size; Query:rp_type | `getPopularRedPacketSendRecord` |
| POST | `/xlive/lottery-interface/v1/popularityRedPocket/SendRedPocket` | Field:ruid; Field:room_id; Field:red_pocket_id; Field:danmu_msg; Field:live_statistics; Field:context_type; Field:context_id; Field:parent_area_id; Field:area_id; Field:duration; Field:battery_info | `sendPopularRedPacket` |
| GET | `/xlive/lottery-interface/v1/red_pocket/get_result` | Query:id; Query:serverHash | `getRedPacketLotteryResult` |
| POST | `/xlive/lottery-interface/v1/red_pocket/join` | Field:roomId; Field:id; Field:spm_id; Field:jump_from; Field:session_id | `joinRedPacketLottery` |
| POST | `/xlive/lottery-interface/v1/storm/Join` | Field:id | `joinStormBeatsGift` |

### A9. 礼物/大航海/开放接口/心跳等

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| POST | `/xlive/data-interface/v1/heartbeat/mobileEntry` | Field:platform; Field:uuid; Field:buvid; Field:seq_id; Field:room_id; Field:parent_id; Field:area_id; Field:client_ts; Field:is_patch; Field:heart_beat; Field:up_id | `postHeartBeatWhenEnterRoom` |
| POST | `/xlive/data-interface/v1/heartbeat/mobileHeartBeat` | Field:platform; Field:uuid; Field:buvid; Field:seq_id; Field:room_id; Field:parent_id; Field:area_id; Field:timestamp; Field:secret_key; Field:client_sign; Field:watch_time; Field:up_id; Field:up_level; Field:jump_from; Field:gu_id; Field:play_type; Field:play_url; Field:s_time; Field:data_behavior_id; Field:data_source_id; Field:up_session; Field:visit_id; Field:watch_status; Field:click_id; Field:session_id; Field:player_type; Field:client_ts | `postHeartBeatInRoom` |
| POST | `/xlive/gift-interface/v1/gift/setGiftTop` | Query:gift_id; Query:action | `setGiftTop` |
| GET | `/xlive/guard-interface/v1/guard/getGloryRender` | Query:ruid; Query:room_id | `getGloryRender` |
| GET | `/xlive/open-interface/v1/app_abtest` | Query:keys | `getDioscuriV2` |
| POST | `/xlive/open-interface/v1/dm/message_ack` | Field:terminal; Field:sequence | `messageAck` |
| GET | `/xlive/open-interface/v1/fetch_client_resource` | Query:business; Query:customize | `getKvConfigV2` |
| GET | `/xlive/open-interface/v1/fetch_resource` | Query:hash | `getPreReSource` |
| GET | `/xlive/open-interface/v1/get_ab` | Query:keys | `getABTest` |
| GET | `/xlive/open-interface/v1/rtc/getAsrProxyServer` | Query:lang; Query:biz; Query:ctx | `getAsrProxyServer` |
| GET | `/xlive/open-interface/v1/rtc/getTimestamp` | — | `getSystemCurrentTime` |
| POST | `/xlive/open-interface/v1/verifycode/Getcode` | Query:path; Query:show; Query:Referer | `loadCaptchaInfo` |
| POST | `/xlive/open-interface/v1/verifycode/Verifycode` | Query:path; Query:data; Query:type; Query:Referer | `verifyCaptcha` |
| POST | `/xlive/open-interface/v2/rtc/getJoinToken` | Body | `requestBiliRTCJoinToken` |
| GET | `/xlive/open-interface/v2/tracker/conf` | QueryMap | `getLiveTracker` |
| GET | `/xlive/play-gateway/room/brief` | Query:room_id | `getRoomBriefStatus` |
| POST | `/xlive/rdata-interface/v1/heartbeat/mobileHeartBeat` | Field:hb | `postHeartBeatWhenInRoom` |

### A10. Web 用户侧（/xlive/web-ucenter/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/web-ucenter/v1/emoticon/GetEmoticonGuide` | Query:room_id | `getEmoticonGuide` |
| POST | `/xlive/web-ucenter/v1/interact/likeInteract` | Field:roomid; Field:live_status; Field:av_id | `sendLikeInteract` |
| GET | `/xlive/web-ucenter/v2/emoticon/GetDmInputBoxEmoticons` | Query:room_id | `getShortcutEmoticons` |
| GET | `/xlive/web-ucenter/v2/emoticon/GetEmoticons` | Query:room_id | `getEmoticons` |

### A11. 房间状态/反馈/话题（/xlive/app-interface/ 中与直播间相关）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/xlive/app-interface/v1/config/getConf` | Query:key | `getRoomAttentionConfig` |
| GET | `/xlive/app-interface/v2/index/feedback` | Query:room_id; Query:id; Query:id_type; Query:type; Query:page; Query:index; Query:card_type; Query:source; Query:from_spmid; Query:spmid; Query:goto; Query:track_id; Query:reason_id; Query:action_id; Query:state; Query:req_version | `feedback` |
| GET | `/xlive/app-interface/v2/index/getClosedRoomIds` | Query:room_ids | `getClosedRoomIds` |
| GET | `/xlive/app-interface/v2/index/getRoomBaseInfo` | Query:ids | `getLiveRoomStatus` |
| GET | `/xlive/app-interface/v2/index/getUserFeat` | Query:uid | `getUserFeat` |
| GET | `/xlive/app-interface/v2/topic/getList` | Query:topic_id; Query:entry_type; Query:offset; Query:type_offset; Query:landing_room_id; Query:network; Query:page; Query:platform | `getTopicList` |

### A12. 房间/旧版接口（/room/v1/Room/、/live_user/、/av/v1/SuperChat/、/fans_medal/、/msg/、/liveact/、/gift/v2/live/、/link_group/、/pay/v2/Pay/、/lottery/v1/、/heartbeat/v1/、/danmu/v1/、/rankdb/、/AppRoom/、/appRoom/、/app-room/）

| 方法 | 路径 | 业务参数 | 方法名 |
| --- | --- | --- | --- |
| GET | `/av/v1/SuperChat/forMsgReason` | — | `getSuperChatReportReason` |
| GET | `/av/v1/SuperChat/getMessage` | Query:order_id | `getSuperChatDetailByOrderId` |
| GET | `/av/v1/SuperChat/messageInfo` | Query:id | `getSuperChatDetailById` |
| GET | `/av/v1/SuperChat/messageTranslate` | Query:room_id; Query:ruid; Query:parent_area_id; Query:area_id; Query:msg | `translateMessage` |
| POST | `/av/v1/SuperChat/remove` | Field:id | `removeSuperChatMsg` |
| POST | `/av/v1/SuperChat/report` | Field:id; Field:roomid; Field:reason; Field:token; Field:ts | `reportSuperChatMsg` |
| POST | `/fans_medal/v1/medal/open` | Field:uid; Field:medal_name; Field:source | `setFansMedal` |
| POST | `/fans_medal/v1/medal/rename` | Field:uid; Field:medal_name; Field:source | `renameMedal` |
| GET | `/fans_medal/v2/FansMedal/live_check_gain` | Query:uid; Query:target_id | `getFansMedalGain` |
| POST | `/fans_medal/v2/medal/get` | Field:uid; Field:source | `getMedalInfo` |
| GET | `/live_user/v1/BarrageSetting/get` | Query:roomid | `getBarrageSetting` |
| POST | `/live_user/v1/BarrageSetting/set` | FieldMap | `setBarrageSetting` |
| POST | `/live_user/v1/UserSetting/set_vip_status` | Field:status | `setVipViewStatus` |
| GET | `/lottery/v1/Award/award_list` | Query:page | `getAwardList` |
| POST | `/lottery/v1/Award/award_receive` | Field:id; Field:room_id | `getSeaAwardsInfoByRoomId` |
| POST | `/lottery/v1/Award/award_receive` | Field:id; Field:uid | `getSeaAwardsInfoByUid` |
| POST | `/lottery/v1/Award/award_receive` | FieldMap | `uploadAwardsInfo` |
| GET | `/lottery/v1/Storm/appGetAllBeats` | — | `getAppRoomAllBeats` |
| GET | `/lottery/v1/Storm/getMyBeats` | — | `getRhythmDanmuList` |
| POST | `/lottery/v1/Storm/setMyBeats` | Field:id; Field:content | `submitRhythmDanmu` |
| POST | `/pay/v2/Pay/buyGold` | Field:coin_num | `payBuyGold` |
| GET | `/rankdb/v1/Common/roomRank` | Query:roomid; Query:ruid; Query:area_v2_parent_id; Query:area_v2_id | `getRoomOperationRank` |
| GET | `/room/v1/Room/getBannedInfo` | Query:roomid | `getRoomBannedInfo` |
| POST | `/room/v1/Room/report` | Field:room_id; Field:picUrl; Field:reason | `liveRoomReport` |

### A13. APK 中存在、但未从 Retrofit 注解提取到参数的直播间端点

> 这些路径来自 APK 字符串表，可能由 Ktor/OkHttp 直接拼接、位于其它 dex，或属于旧版/重复入口。接入前请先抓包或查调用方确认方法和参数，不要猜。

| 路径 | 备注 |
| --- | --- |
| `/AppRoom/report` | 方法/参数未从 Retrofit 注解提取 |
| `/app-room/v1/dM/sendmsg` | 方法/参数未从 Retrofit 注解提取 |
| `/appRoom/stormBeats` | 方法/参数未从 Retrofit 注解提取 |
| `/danmu/v1/danmu/send` | 方法/参数未从 Retrofit 注解提取 |
| `/fans_medal/v1/fans_medal/details` | 方法/参数未从 Retrofit 注解提取 |
| `/fans_medal/v1/fans_medal/wear_medal` | 方法/参数未从 Retrofit 注解提取 |
| `/gift/v2/live/bag_send` | 方法/参数未从 Retrofit 注解提取 |
| `/heartbeat/v1/OnLine/mobileOnline` | 方法/参数未从 Retrofit 注解提取 |
| `/link_group/v1/member/buy_medal` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-blink/v1/multiVoice/ApplicationReply` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-blink/v1/multiVoice/CreateChannel` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-blink/v1/multiVoice/Invitation` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-blink/v1/multiVoice/MVEndPK` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-blink/v1/multiVoice/MVStartPK` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-blink/v1/multiVoice/Remove` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-blink/v1/voiceConn/startVoiceConn` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/dM/AjaxSetConfig` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/dM/GetAll` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/dM/asr` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/multiVoice/Application` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/multiVoice/ApplicationReply` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/multiVoice/Invitation` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/multiVoice/MVEndPK` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/multiVoice/MVStartPK` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/multiVoice/Remove` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-room/v1/xInteract/AcceptOrRejectJoinChannel` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/app-ucenter/v2/xbanned/banned/AddBlack` | 方法/参数未从 Retrofit 注解提取 |
| `/xlive/revenue/v2/interactive_pay/send` | 方法/参数未从 Retrofit 注解提取 |


## 附录 B：Web 端兼容接口（bdFun / PiliPlus / BiliPai 使用，非 APK 注解）

> 这些接口在现有客户端中已经使用；部分需要 WBI/Cookie/csrf。App 端接口见附录 A。

| 用途 | 方法 | 路径 | 参数 | 备注 |
| --- | --- | --- | --- | --- |
| 房间初始化 | GET | `/room/v1/Room/room_init` | `id` | ✅ 匿名可用 |
| 房间信息（旧） | GET | `/room/v1/Room/get_info` | `room_id` | ✅ 匿名可用 |
| 旧版播放地址 | GET | `/room/v1/Room/playUrl` | `cid`、`qn`、`platform` | 🧪 |
| 房间封禁信息 | GET | `/room/v1/Room/getBannedInfo` | `roomid` | 🧪 |
| 房间举报 | POST | `/room/v1/Room/report` | `room_id`、`picUrl`、`reason` | 🔐 |
| 房间信息（Web） | GET | `/xlive/web-room/v1/index/getInfoByRoom` | `room_id` | ⚠️ 匿名 -352，需 WBI/风控头 |
| 房间 H5 信息 | GET | `/xlive/web-room/v1/index/getH5InfoByRoom` | `room_id` | ✅ 匿名可用 |
| 播放地址（Web） | GET | `/xlive/web-room/v2/index/getRoomPlayInfo` | `room_id`、`protocol=0,1`、`format=0,1,2`、`codec=0,1`、`qn`、`platform=web`、`ptype=8`、`dolby=5`、`panorama=1`、`web_location=444.8` | ✅ 匿名可用 |
| 弹幕服务器（Web） | GET | `/xlive/web-room/v1/index/getDanmuInfo` | `id`、`type=0`、`web_location=444.8` | ⚠️ 需 WBI + buvid3 |
| 弹幕历史（Web） | GET | `/xlive/web-room/v1/dM/gethistory` | `roomid` | ✅ 匿名可用 |
| 弹幕配置（Web） | GET | `/xlive/web-room/v1/dM/GetDMConfigByGroup` | `room_id`、`room_type` | 🧪 |
| 用户进房信息（Web） | GET | `/xlive/web-room/v1/index/getInfoByUser` | `room_id`、`from` | 🔐 |
| 进房上报（Web） | POST | `/xlive/web-room/v1/index/roomEntryAction` | `room_id`、`platform`、`jumpFrom`、`noHistory` | 🔐 |
| 房间表情包（Web） | GET | `/xlive/web-ucenter/v2/emoticon/GetEmoticons` | `platform=pc`、`room_id` | 🧪 |
| 表情引导（Web） | GET | `/xlive/web-ucenter/v1/emoticon/GetEmoticonGuide` | `room_id` | 🧪 |
| 点赞互动（Web） | POST | `/xlive/web-ucenter/v1/interact/likeInteract` | `roomid`、`live_status`、`av_id` | 🔐 |
| 点赞上报（Web） | POST | `/xlive/web-ucenter/v1/like/like_report_v3` | `room_id`、`anchor_id`、`uid`、`click_time` | 🔐 |
| 添加屏蔽词（Web） | POST | `/xlive/web-ucenter/v1/banned/AddShieldKeyword` | `keyword` | 🔐 |
| 删除屏蔽词（Web） | POST | `/xlive/web-ucenter/v1/banned/DelShieldKeyword` | `keyword` | 🔐 |
| 弹幕举报（Web） | POST | `/xlive/web-ucenter/v1/dMReport/Report` | 见 BiliPai 实现 | 🔐 |
| 用户屏蔽（Web） | POST | `/liveact/shield_user` | 见 BiliPai 实现 | 🔐 |
| 用户禁言（Web） | POST | `/liveact/user_silent` | 见 BiliPai 实现 | 🔐 |
| 发送弹幕（Web） | POST | `/msg/send` | 见 §5.1 | 🔐 WBI |
| 勋章墙（Web） | GET | `/xlive/web-ucenter/user/MedalWall` | `target_id` | 🧪 |
| 大航海成员列表 | GET | `/xlive/app-ucenter/v1/guard/MainGuardCardAll` | `ruid`、`page`、`page_size` | ✅ 匿名可用 |
| 主播信息（Web） | GET | `/live_user/v1/Master/info` | `uid` | ✅ 匿名可用 |
| SC 列表（Web） | GET | `/av/v1/SuperChat/getMessageList` | `room_id` | ✅ 匿名可用 |
| SC 举报（Web） | POST | `/av/v1/SuperChat/report` | 见 §6 | 🔐 |
| 抽奖信息（Web） | GET | `/xlive/lottery-interface/v1/lottery/getLotteryInfoWeb` | `roomid` | 🧪 |
| 弹幕投票面板（Web） | GET | `/xlive/app-room/v1/dm/interaction/votePanel` | `room_id` | 🧪 |
| 弹幕投票历史（Web） | GET | `/xlive/app-room/v1/dm/interaction/voteHistory` | `room_id` | 🧪 |
