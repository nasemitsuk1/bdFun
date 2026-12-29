package com.aritxonly.bdfun.core.model.pgc

/** 番剧页卡片：最近追番与推荐共用。 */
data class BangumiCard(
    val seasonId: Long,
    val title: String,
    val cover: String,
    /** 集数文案，例如「全12话」「更新至第8话」，显示在视频卡片的 UP 主位置。 */
    val indexShow: String = "",
    /** 追番数文案，例如「1234.5万追番」，显示在视频卡片的播放量位置。 */
    val followText: String = "",
    /** 需要大会员：封面右上角角标。 */
    val vip: Boolean = false,
    /** 接口 badge 文案，例如「独家」；大会员角标走 [vip]，这里不再重复显示「大会员」。 */
    val badge: String = "",
    /** 一句话简介（番剧详情 subtitle/evaluate），头图副标题用；列表卡片不显示。 */
    val subtitle: String = "",
    val watchProgress: String = "",
    val renewalTime: String = "",
    val searchMeta: BangumiSearchMeta = BangumiSearchMeta(),
) {
    val premiere: String get() = searchMeta.premiere
    val areas: String get() = searchMeta.areas
    val styles: String get() = searchMeta.styles
}

/** 搜索/追番卡片可选的展示元信息，与核心字段分组避免主构造器继续膨胀。 */
data class BangumiSearchMeta(
    val premiere: String = "",
    val areas: String = "",
    val styles: String = "",
)
