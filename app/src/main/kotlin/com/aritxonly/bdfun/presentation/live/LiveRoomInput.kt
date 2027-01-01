package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Gift
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.AppAccent
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import com.aritxonly.teakui.material.teakMediaControlMaterial
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.icons.AppGlyph
import com.kyant.shapes.Capsule

@Composable
internal fun liveInputBottomRaise() =
    if (LocalSettingsBindings.current.bottomBarRaise) TeakChromeDefaults.RaisedBottomBarExtra else 0.dp

@Composable
internal fun BoxScope.LiveInputBar(
    onSend: (String) -> Unit,
    onLike: () -> Unit,
    modifier: Modifier = Modifier,
    liked: Boolean,
    onGifts: (() -> Unit)? = null,
) {
    val inputState = remember { LiveInputStateHolder() }
    var text by inputState::text
    var editing by remember { mutableStateOf(false) }
    var emoji by remember { mutableStateOf(false) }
    val requester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun close() { editing = false; emoji = false; focus.clearFocus(); keyboard?.hide() }
    fun send() {
        val value = text.trim()
        if (value.isEmpty()) return
        onSend(value)
        text = ""
        close()
    }
    BackHandler(enabled = editing, onBack = ::close)
    ComposerImeDismissEffect(editing, emoji, ::close)
    LaunchedEffect(editing, emoji) {
        if (editing && !emoji) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
            keyboard?.show()
        }
    }
    FullscreenCommentTheme {
        CommentEditorScrim(editing, emoji, dismiss = ::close)
        CommentEditorSheet(
            expanded = editing, showEmoji = emoji, bottomRaise = liveInputBottomRaise(), modifier = modifier,
            trigger = {
                Box(Modifier.fillMaxWidth().height(44.dp).teakMediaControlMaterial(Capsule(), Color(0xAF35363F))
                    .clip(Capsule())
                    .clickable(interactionSource = null, indication = null) { editing = true }
                    .padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text.ifBlank { "弹幕支持下～" }, Modifier.weight(1f), maxLines = 1,
                            color = Color.White, style = ComposerTextStyle)
                        ComposerIconButton(kind = ComposerIcon.Emoji, tint = Color.White.copy(0.8f),
                            onClick = { editing = true; emoji = true })
                    }
                }
            },
            collapsedAction = { LiveInputActions(onLike, onGifts, liked) },
            field = {
                Box(Modifier.fillMaxWidth().heightIn(min = 116.dp, max = 160.dp)
                    .background(composerSurfaceColor(), ContinuousCornerShape(18.dp))) {
                    BasicTextField(value = text, onValueChange = { text = it }, singleLine = true,
                        textStyle = ComposerTextStyle.copy(color = Color.White), cursorBrush = SolidColor(AppAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(requester).padding(16.dp),
                        decorationBox = { inner -> Box {
                            if (text.isEmpty()) Text("发一条友善的弹幕", color = Color.White.copy(alpha = 0.45f), style = ComposerTextStyle)
                            inner()
                        } })
                }
            },
            toolbar = {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ComposerIconButton(kind = ComposerIcon.Emoji, tint = Color.White.copy(alpha = 0.75f), onClick = {
                        emoji = !emoji
                        if (emoji) keyboard?.hide()
                    })
                    Spacer(Modifier.weight(1f))
                    ComposerPublishButton("发送", text.isNotBlank(), ::send)
                }
            },
            onPickEmoji = { text += it }, status = {},
        )
    }
}

internal tailrec fun Context.findLiveActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is ContextWrapper -> baseContext.findLiveActivity()
    else -> null
}

@Composable
private fun LiveInputActions(onLike: () -> Unit, onGifts: (() -> Unit)?, liked: Boolean) {
    Box(Modifier.size(44.dp).teakMediaControlMaterial(CircleShape, Color(0xAF35363F)).clip(CircleShape)
        .clickable(onClick = onLike), contentAlignment = Alignment.Center) {
        AppGlyph(teakIcons.drawables.like(true), size = 23.dp,
            tint = if (liked) AppAccent else Color.White, contentDescription = "点赞")
    }
    if (onGifts != null) {
        Spacer(Modifier.width(6.dp))
        Box(Modifier.size(44.dp).background(Color(0xAF35363F), CircleShape).clip(CircleShape)
            .clickable(onClick = onGifts), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(MiuixIcons.Glass.Gift, "礼物", Modifier.size(27.dp), tint = Color.White)
        }
    }
}
