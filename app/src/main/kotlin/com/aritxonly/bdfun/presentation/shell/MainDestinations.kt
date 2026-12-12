package com.aritxonly.bdfun

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.aritxonly.teakui.TeakTab
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource

internal typealias Destination = TeakTab

@Composable
internal fun rememberMainDestinations(): List<Destination> {
    val home = ImageVector.vectorResource(id = R.drawable.ic_nav_home_filled)
    val dynamics = ImageVector.vectorResource(id = R.drawable.ic_nav_dynamic_filled)
    val mine = ImageVector.vectorResource(id = R.drawable.ic_nav_mine_filled)
    return remember(home, dynamics, mine) {
        listOf(
            Destination("home", "首页", home),
            Destination("dynamics", "动态", dynamics),
            Destination("mine", "我的", mine),
        )
    }
}
