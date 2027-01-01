package com.aritxonly.bdfun.core.model.user

/** Relationship here always belongs to the logged-in account, never the viewed space owner. */
data class RelationUser(
    val mid: Long, val name: String, val face: String, val sign: String,
    val attribute: Int? = null,
    val vip: Boolean? = null,
    /** 原始粉丝 / 老粉徽章文案（contract_info.is_contractor 时才有）。 */
    val contractLabel: String = "",
) {
    val followed: Boolean get() = attribute == 2 || attribute == 4 || attribute == 6
}
