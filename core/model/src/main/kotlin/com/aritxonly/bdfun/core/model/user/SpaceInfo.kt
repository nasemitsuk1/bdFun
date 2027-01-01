package com.aritxonly.bdfun.core.model.user

import com.aritxonly.bdfun.core.model.video.VideoItem

data class SpaceInfo(
    val profile: UserProfile,
    val videos: List<VideoItem>,
    val videoCount: Int = 0,
    val isFollowed: Boolean = false,
    val liveRoomId: Long = 0L,
    /** 原始粉丝入口资源（官方 contract_resource）；为空表示该 UP 未开通或当前不可加入。 */
    val contract: ContractResource? = null,
)

/** 主页响应 contract_resource.contract_card：官方触发卡的文案与图标。 */
data class ContractResource(
    val title: String = "",
    val subtitle: String = "",
    val icon: String = "",
)

/** layer_info 浮层：签订前展示的说明、权益、规则与按钮文案。 */
data class ContractLayer(
    val title: String = "",
    val desc: String = "",
    val buttonDesc: String = "",
    val buttonSucceed: String = "",
    val isContracted: Boolean = false,
    val rewards: List<ContractReward> = emptyList(),
    val rules: List<String> = emptyList(),
)

data class ContractReward(
    val title: String = "",
    val desc: String = "",
    val remark: String = "",
)

/** add_contract 的业务结果：158001 是已经签约，不是一次新的成功。 */
enum class ContractSignResult { Signed, AlreadySigned }
