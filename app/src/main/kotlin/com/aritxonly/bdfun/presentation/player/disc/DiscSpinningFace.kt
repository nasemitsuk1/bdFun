package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
internal fun DiscSpinningFace(runtime: DiscRuntime, visual: DiscVisual) {
    val cover = runtime.ui.displayedCover
    val context = runtime.context
    val coverPx = runtime.coverPx
    val coverRequest = remember(cover, coverPx) {
        coil.request.ImageRequest.Builder(context)
            .data(cover)
            .size(coverPx)
            .crossfade(false)
            .build()
    }
    DiscFace(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .graphicsLayer { rotationZ = runtime.ui.spin }
            .then(
                if (visual.glassBlurDp > 0.1f) {
                    Modifier.blur(
                        visual.glassBlurDp.dp,
                        // 裁成圆形：模糊量不变，只是不再把方形模糊边缘露出来。
                        edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment(CircleShape),
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        if (cover.isNotBlank()) {
            val ui = runtime.ui
            val blurVisible by remember(ui) { derivedStateOf { ui.coverBlur > 0f } }
            AsyncImage(
                model = coverRequest,
                contentDescription = "正在播放",
                contentScale = ContentScale.Crop,
                // 换封面保持原来的单独模糊（8dp、Unbounded）。
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blurVisible) Modifier.graphicsLayer {
                        val radius = ui.coverBlur * 8.dp.toPx()
                        renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
                    } else Modifier),
            )
        }
    }
}
