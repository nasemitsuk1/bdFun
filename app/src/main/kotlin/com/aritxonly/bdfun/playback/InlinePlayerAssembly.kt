package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.Color

internal fun inlinePlayerAppearance(accent: Color) = InlinePlayerAppearance(
    TeakIcon.PlayerPlay, accent, TeakIcon.PlayerNext,
)

@Composable
internal fun InlinePlayerCover(cover: String, modifier: Modifier) {
    AsyncImage(model = rememberImageRequest(cover), contentDescription = null,
        contentScale = ContentScale.Crop, modifier = modifier)
}
