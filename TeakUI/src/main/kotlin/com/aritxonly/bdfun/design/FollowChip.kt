package com.aritxonly.bdfun.design

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teakui.icons.AppGlyph
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Ok

val LocalFollowMenu = androidx.compose.runtime.staticCompositionLocalOf<
    (@Composable (Long, Boolean, () -> Unit) -> (() -> Unit)?)?
> { null }

@Composable
fun FollowChip(followed: Boolean, surface: Color, accent: Color, secondary: Color,
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    label: String = if (followed) "已关注" else "关注", showIcon: Boolean = !followed,
    mid: Long = 0L, iconOnly: Boolean = false,
) {
    val onLongClick = if (mid > 0) LocalFollowMenu.current?.invoke(mid, followed, onClick) else null
    val accentContent = themedAccentContent()
    val shape = if (iconOnly) CircleShape else Capsule()
    val outer = if (iconOnly) modifier.size(22.dp) else modifier
    val inner = if (iconOnly) Modifier else Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
    Row(outer.clip(shape).background(if (followed) surface else accent)
        .combinedClickable(interactionSource = null, indication = null, enabled = enabled,
            onClick = onClick, onLongClick = onLongClick, onLongClickLabel = "关注选项")
        .then(inner),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (iconOnly) {
            AppGlyph(
                if (followed) MiuixIcons.Regular.Ok else MiuixIcons.Regular.Add,
                if (followed) secondary else accentContent,
                size = 12.dp,
                contentDescription = if (followed) "已关注" else "关注",
            )
        } else if (showIcon) {
            AppGlyph(teakIcons.Add, if (followed) Color.White else accentContent, size = 12.dp)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 3.dp))
        }
        if (!iconOnly) Text(label, color = if (followed) secondary else accentContent, fontSize = 12.sp)
    }
}
