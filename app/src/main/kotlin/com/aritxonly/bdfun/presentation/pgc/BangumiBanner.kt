package com.aritxonly.bdfun.presentation.pgc

import com.aritxonly.bdfun.ui.openSeason
import com.aritxonly.bdfun.design.rememberRoundedContentCardShape
import com.aritxonly.bdfun.presentation.common.card.rememberCardRadiusPx
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.runtime.derivedStateOf
import kotlin.math.floor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.aritxonly.bdfun.ui.rememberImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/** 顶部头图的一张：横版封面 + 标题 + 一句推荐语。 */
internal data class BangumiBannerItem(
    val image: String,
    val title: String,
    val subtitle: String,
    val seasonId: Long,
    val link: String? = null,
    val key: String = "season:$seasonId",
)

/** 在已确认的扇形比例上整体放大 10%：卡宽、间距、高度、圆角、字号一起放大。 */
private const val FAN_SCALE = 1.1f

/** 单张卡占舞台宽度的比例；中间那张要撑住画面主体。 */
private const val CARD_WIDTH_RATIO = 0.72f * FAN_SCALE

/** 相邻槽位的水平间距，相对卡片宽度；两侧各露出一小条且整排不超出屏幕。 */
private const val SPACING_TO_CARD = 0.15f

/** 宽屏上限，避免平板上头图高得离谱。 */
private val MaxCardWidth = 360.dp * FAN_SCALE

/** 卡片高度之外的舞台余量，给透视倾斜留一点呼吸空间。 */
private val StageExtraHeight = 40.dp * FAN_SCALE

/** 相机距离（越大透视越轻）；默认值 8 对这么大的卡片太近，近边会明显放大、底边下坠。 */
internal const val CARD_CAMERA_DISTANCE = 36f * FAN_SCALE

/** 自动切换间隔：留出动画时间后整体约 3.8 秒一张，与改造前一致。 */
private const val CYCLE_MS = 3_200L

/** 手动点卡/划动后暂停自动切换的时长；期间再操作会重新计时。 */
private const val MANUAL_PAUSE_MS = 8_000L
private const val EXIT_TRAVEL_MS = 420
private const val PER_SLOT_MS = 180

private val FanEasing = CubicBezierEasing(0.32f, 0.04f, 0.22f, 1f)

/**
 * 番剧页顶部的扇形卡片：中间一张摆正，左右各两张像折屏一样绕竖轴向内收，
 * 最后一张停在右侧隐藏位等待入场。
 *
 * 切换时所有卡片沿同一方向移动一个槽位：出场的卡继续向内旋转并淡出，
 * 右（左）侧那张则转回 0°、放大、升到最前，落到中间。点侧边卡可以主动摆正，
 * 点中间卡打开对应番剧。
 */
@Composable
internal fun BangumiBanner(
    items: List<BangumiBannerItem>, interactive: Boolean,
    onOpen: (BangumiBannerItem) -> Unit,
) {
    val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    if (landscape && com.aritxonly.bdfun.core.domain.isTabletDevice(
            androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp
        ) && items.isNotEmpty()
    ) {
        TiledBanners(items, onOpen)
        return
    }
    // 竖屏 5 张可见，横屏 9 张可见；多留一张停在隐藏位等待入场。
    val visibleRadius = if (landscape) 4f else 2f
    val slotCount = if (landscape) 10 else BANGUMI_FAN_SLOT_COUNT
    val fan = remember(items, slotCount) { items.distinctBy { it.key } }
    if (fan.isEmpty()) {
        BangumiBannerPlaceholder()
        return
    }
    // 标题或简介更新时保持焦点；官方物料使用独立稳定键。
    val fanIds = remember(fan) { fan.map { it.key } }
    val count = fan.size
    // 卡数达到槽位数时有隐藏卡过渡；不足时退化为静态扇形。
    val canCycle = count >= slotCount
    val focus = remember(fanIds) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // 手动操作后暂停自动轮播；每次点卡/划动都重新计时 8 秒。
    var pausedUntil by remember(fanIds) { mutableLongStateOf(0L) }

    val focused = interactive && androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(fanIds, canCycle, focused, pausedUntil) {
        if (!canCycle || !focused) return@LaunchedEffect
        if (!focus.isRunning && focus.value != focus.targetValue) focus.snapTo(focus.value.roundToInt().toFloat())
        while (isActive) {
            val remaining = pausedUntil - SystemClock.elapsedRealtime()
            delay(maxOf(CYCLE_MS, remaining))
            if (SystemClock.elapsedRealtime() < pausedUntil) continue
            focus.animateTo(focus.targetValue + 1f, fanTween(1f))
        }
    }

    fun pauseAuto() {
        pausedUntil = SystemClock.elapsedRealtime() + MANUAL_PAUSE_MS
    }

    BangumiFanStage(
        fan = fan,
        canCycle = canCycle,
        focus = focus,
        visibleRadius = visibleRadius,
        onSelect = { index ->
            val item = fan[index]
            val target = focus.targetValue
            val targetSlot = bangumiFanSlot(index, target, count, visibleRadius)
            when {
                !canCycle -> onOpen(item)
                abs(targetSlot) < 0.5f -> onOpen(item)
                else -> {
                    pauseAuto()
                    scope.launch {
                        focus.animateTo(target + targetSlot, fanTween(targetSlot))
                    }
                }
            }
        },
        onSwipe = { direction ->
            if (canCycle) {
                pauseAuto()
                scope.launch { focus.animateTo(focus.targetValue + direction, fanTween(1f)) }
            }
        },
    )
}

@Composable
private fun BangumiFanStage(
    fan: List<BangumiBannerItem>,
    canCycle: Boolean,
    focus: Animatable<Float, AnimationVector1D>,
    visibleRadius: Float,
    onSelect: (Int) -> Unit,
    onSwipe: (Int) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 卡片保持原有大小；横屏只是把更多卡延伸到屏幕外，不缩小。
        val cardWidth = (maxWidth * CARD_WIDTH_RATIO).coerceAtMost(MaxCardWidth)
        val cardHeight = cardWidth * 9f / 16f
        val stageHeight = cardHeight + StageExtraHeight
        val density = LocalDensity.current
        val spacingPx = with(density) { (cardWidth * SPACING_TO_CARD).toPx() }
        val swipeThresholdPx = with(density) { 42.dp.toPx() }

        Box(
            Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .pointerInput(canCycle, onSwipe) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var totalX = 0f
                        var totalY = 0f
                        var claimed = false
                        var switched = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            totalX += change.positionChange().x
                            totalY += change.positionChange().y
                            if (!claimed && abs(totalX) > viewConfiguration.touchSlop &&
                                abs(totalX) > abs(totalY)
                            ) {
                                claimed = true
                            }
                            if (claimed) {
                                change.consume()
                                if (!switched && abs(totalX) >= swipeThresholdPx) {
                                    onSwipe(if (totalX < 0f) 1 else -1)
                                    switched = true
                                }
                            }
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // 保留相邻卡在扇形中的原始位置，再复用它的显示列表平滑过渡到前景。
            // 整数槽位才更新层级，反向切换沿相同路径返回，无需二次解码图片。
            val base by remember(focus) { derivedStateOf { floor(focus.value) } }
            val incoming = rememberGraphicsLayer()
            fan.forEachIndexed { index, item ->
                val slot = bangumiFanSlot(index, base, fan.size, visibleRadius)
                key(item.key) {
                    BangumiFanCard(
                        item = item,
                        slot = slot,
                        incoming = if (canCycle && slot == 1f) incoming else null,
                        focus = focus,
                        index = index,
                        count = fan.size,
                        radius = visibleRadius,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        spacingPx = spacingPx,
                        onClick = { onSelect(index) },
                    )
                }
            }
            if (canCycle) {
                Box(Modifier.fillMaxSize().zIndex(11f).graphicsLayer {
                    alpha = fanBlend((focus.value - base - .08f) / .84f)
                }.drawWithContent {
                    translate(
                        left = ((size.width - incoming.size.width) * .5f).roundToInt().toFloat(),
                        top = ((size.height - incoming.size.height) * .5f).roundToInt().toFloat(),
                    ) { drawLayer(incoming) }
                })
            }
        }
    }
}

@Composable
private fun TiledBanners(items: List<BangumiBannerItem>, onOpen: (BangumiBannerItem) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / 260.dp).toInt().coerceIn(2, 5).coerceAtMost(items.size)
        val width = (maxWidth - 10.dp * (columns - 1)) / columns
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
            items(items.size) { index ->
                val item = items[index]
                val anchor = com.aritxonly.bdfun.ui.rememberOneTakeAnchor()
                val context = androidx.compose.ui.platform.LocalContext.current
                val cardShape = rememberRoundedContentCardShape()
                val radiusPx = rememberCardRadiusPx(anchor, cardShape)
                Box(anchor.modifier.width(width).aspectRatio(16f / 9f).clip(cardShape).clickable {
                    if (item.link == null) anchor.openSeason(context, item.seasonId, radiusPx()) { onOpen(item) } else onOpen(item)
                }) {
                    AsyncImage(rememberImageRequest(item.image), item.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))))
                    BangumiFanCardLabels(item, Modifier.align(Alignment.BottomStart))
                }
            }
        }
    }
}

@Composable
internal fun BangumiFanCardLabels(item: BangumiBannerItem, modifier: Modifier) {
    Column(
        modifier
            .padding(start = 13.dp, end = 13.dp, bottom = 11.dp),
    ) {
        Text(
            text = item.title,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                color = Color(0xCCFFFFFF),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun BangumiBannerPlaceholder() {
    Box(
        Modifier.fillMaxWidth().height(218.dp)
            .padding(top = 4.dp)
            .clip(rememberRoundedContentCardShape())
            .background(MiuixTheme.colorScheme.surfaceContainer),
    )
}

/** 位移越大动画越长，点两张之外的卡时不会显得急停。 */
private fun fanTween(distance: Float): TweenSpec<Float> =
    tween(
        durationMillis = EXIT_TRAVEL_MS + (abs(distance) * PER_SLOT_MS).roundToInt(),
        easing = FanEasing,
    )
