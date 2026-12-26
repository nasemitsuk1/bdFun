package com.aritxonly.bdfun

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.AccountVipBadge

@Composable
internal fun SpaceProfileBadges(
    content: SpaceScreenContent, actions: SpaceScreenActions,
) {
    UserProfileBadges(content.snapshot.profile.space?.profile)
}

@Composable
internal fun UserProfileBadges(profile: com.aritxonly.bdfun.core.model.user.UserProfile?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        SpaceProfileLevelVip(profile)
        SpaceProfileMedal(profile)
    }
}

@Composable
internal fun SpaceProfileLevelVip(
    profile: com.aritxonly.bdfun.core.model.user.UserProfile?,
) {
    UserLevelBadge(profile?.level ?: 0)
    // 大会员等级胶囊与「我的」页共用 AccountVipBadge：有大会员用品牌粉底白字，
    // 没有大会员也显示灰色的「大会员」；年度/十年/百年等文字来自接口 vip.label.text。
    Spacer(Modifier.width(5.dp))
    val isVip = profile?.vip == true
    AccountVipBadge(
        text = if (isVip) profile?.vipLabel.orEmpty().ifBlank { "大会员" } else "大会员",
        active = isVip,
    )
}

@Composable
internal fun UserLevelBadge(level: Int, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(
            id = when (level.coerceIn(1, 6)) {
                1 -> R.drawable.bili_lv1
                2 -> R.drawable.bili_lv2
                3 -> R.drawable.bili_lv3
                4 -> R.drawable.bili_lv4
                5 -> R.drawable.bili_lv5
                else -> R.drawable.bili_lv6
            },
        ),
        contentDescription = "LV${level}",
        modifier = modifier.size(width = 26.dp, height = 12.dp),
    )
}

@Composable
internal fun SpaceProfileMedal(
    profile: com.aritxonly.bdfun.core.model.user.UserProfile?,
) {
    if (profile == null || profile.fansMedalName.isBlank()) return
    Spacer(Modifier.width(5.dp))
    com.aritxonly.bdfun.ui.FansMedal(profile.fansMedalName, profile.fansMedalLevel, profile.fansMedalColor)
}
