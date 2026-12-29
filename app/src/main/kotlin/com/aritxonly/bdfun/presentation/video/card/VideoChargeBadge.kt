package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** 视频封面右上角的「充电」小胶囊：所有列表卡共用同一个位置与配色。 */
@Composable
internal fun BoxScope.VideoChargeBadge(isCharge: Boolean) {
    if (!isCharge) return
    ChargeBadge(Modifier.align(Alignment.TopEnd).padding(top = VideoBadgeInset, end = VideoBadgeInset))
}

@Composable
internal fun ChargeBadge(modifier: Modifier = Modifier) {
    RoleBadge(
        text = "充电",
        color = VideoBadgeBackground,
        modifier = modifier,
        backgroundAlpha = VideoBadgeBackground.alpha,
        textColor = Color.Black,
    )
}
