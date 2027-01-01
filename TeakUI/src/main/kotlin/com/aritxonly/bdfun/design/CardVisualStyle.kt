package com.aritxonly.bdfun.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import com.aritxonly.teakui.theme.TeakDesign
import com.aritxonly.teakui.theme.TeakUiStyle

/** 适用于随界面风格切换直角的卡片底板。 */
fun cardSurfaceShape(shape: AdaptiveCardShape): Shape = cardSurfaceShape(TeakUiStyle.design, shape)

internal fun cardSurfaceShape(design: TeakDesign, shape: AdaptiveCardShape): Shape = design.cardShape(shape)

@Composable
fun rememberCardSurfaceShape(): Shape = cardSurfaceShape(rememberCardShape())

/** 内容卡在经典风格下继续沿用原有圆角，适用于有独立视觉边界的内容。 */
@Composable
fun rememberRoundedContentCardShape(level: CardLevel? = null): AdaptiveCardShape = rememberCardShape(level)
