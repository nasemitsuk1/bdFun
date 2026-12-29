package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.icons.AppGlyph
import com.aritxonly.teakui.material.TeakGlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CommentComposerRow(content: CommentComposerContent, actions: CommentComposerActions, material: CommentComposerMaterial, field: @Composable (Boolean) -> Unit, morphing: Boolean) {
    val recipe = material.recipe
    val backdrop = material.backdrop
    Row(verticalAlignment = Alignment.CenterVertically) {
        CommentComposerInput(content, actions, material, field, morphing)
        Spacer(Modifier.width(8.dp))
        if (LocalFullscreenCommentPanel.current &&
            com.aritxonly.teakui.LocalTeakThemeMode.current == com.aritxonly.teakui.ThemeMode.Origin) {
            // 全屏面板没有独立的视频底片，避免液态按钮对播放器层产生拖拽形变。
            Box(Modifier.size(46.dp).clip(CircleShape).background(FullscreenCommentPanelFill)
                .clickable(onClick = actions::toggleEmojiFromBar), contentAlignment = Alignment.Center) {
                AppGlyph(teakIcons.drawables.FaceGrinning, size = 19.dp, tint = Color.White)
            }
        } else TeakGlassIconButton(
            onClick = actions::toggleEmojiFromBar,
            size = 46.dp,
            recipe = recipe,
            backdrop = backdrop,
        ) {
            AppGlyph(teakIcons.drawables.FaceGrinning, size = 19.dp, tint = MiuixTheme.colorScheme.onBackgroundVariant)
        }
    }

}
