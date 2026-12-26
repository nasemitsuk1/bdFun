package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.core.model.live.LiveRoomInfo

/** main的离线/未开播回退，按页面创建，不保存全局可变状态。 */
internal fun liveFallbackRoom() = LiveRoomInfo(
    roomId = 7734200L,
    title = "直播间",
    uname = "",
    uid = 0L,
)
