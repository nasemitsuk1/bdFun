package com.aritxonly.bdfun.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.feature.video.R
import com.aritxonly.teakui.chrome.topBarMaterialAlphaProvider
import com.aritxonly.teakui.material.LocalTeakMaterialSpec
import com.aritxonly.teakui.material.TeakGlassRecipes
import com.aritxonly.teakui.material.TeakGlassSurface
import com.aritxonly.teakui.material.teakContentControlShadow
import com.aritxonly.teakui.theme.LocalTeakContentColors
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.offset

/** 共用一个胶囊：开启时展示输入入口 + 半胶囊开关，关闭时横向收起为单独开关按钮。 */
@Composable
internal fun VideoDanmakuControl(
    compact: Boolean,
    enabled: Boolean,
    onOpenInput: () -> Unit,
    onToggle: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val material = LocalTeakMaterialSpec.current
    val alphaProvider = topBarMaterialAlphaProvider()
    val animSpec = tween<androidx.compose.ui.unit.IntSize>(durationMillis = 220, easing = FastOutSlowInEasing)

    TeakGlassSurface(
        modifier = Modifier.teakContentControlShadow(Capsule(), 1f, alphaProvider).height(40.dp),
        shape = Capsule(),
        recipe = TeakGlassRecipes.floatingNavigation(material.fineTuning),
        materialAlpha = 1f,
        materialAlphaProvider = alphaProvider,
        // 与 TeakPagerTabs / segment 共用同一平面底色和材质过渡，避免未显现时透明。
        flatBackgroundAlpha = 1f,
        flatBackgroundColor = LocalTeakContentColors.current.groupedBackground,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(
                visible = enabled,
                enter = fadeIn(tween(180)) + expandHorizontally(animSpec, expandFrom = Alignment.End),
                exit = fadeOut(tween(140)) + shrinkHorizontally(animSpec, shrinkTowards = Alignment.End),
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                role = Role.Button,
                                onClick = onOpenInput,
                            )
                            .padding(start = if (compact) 12.dp else 14.dp, end = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "点我发弹幕",
                            color = colors.onBackground.copy(alpha = 0.62f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .fillMaxHeight()
                            .background(colors.onBackground.copy(alpha = if (isDark) 0.10f else 0.08f)),
                    )
                }
            }

            DanmakuInlineToggle(
                enabled = enabled,
                isDark = isDark,
                onToggle = onToggle,
            )
        }
    }
}

@Composable
private fun DanmakuInlineToggle(
    enabled: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    // 展开时右侧半胶囊带一层自适应黑白模式的微对比底色，收起时恢复纯净圆按钮。
    val halfCapsuleTint by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isDark -> Color.Black.copy(alpha = 0.24f)
            else -> Color.Black.copy(alpha = 0.055f)
        },
        animationSpec = tween(200),
        label = "danmaku_half_capsule_tint",
    )

    Box(
        modifier = Modifier
            .width(40.dp)
            .fillMaxHeight()
            .background(halfCapsuleTint)
            .semantics {
                contentDescription = "弹幕开关"
                stateDescription = if (enabled) "已开启" else "已关闭"
            }
            .toggleable(
                value = enabled,
                interactionSource = null,
                indication = null,
                role = Role.Switch,
                onValueChange = { onToggle() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = enabled,
            modifier = Modifier.offset(y = (-0.7).dp),
            animationSpec = tween(180),
            label = "danmaku_toggle_icon",
        ) { isOn ->
            if (isOn) {
                Box(modifier = Modifier.size(20.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_inline_danmaku_on_body),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        tint = colors.onBackground.copy(alpha = 0.78f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_inline_danmaku_on_check),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        tint = colors.primary,
                    )
                }
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_inline_danmaku_off),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.onBackground.copy(alpha = 0.52f),
                )
            }
        }
    }
}