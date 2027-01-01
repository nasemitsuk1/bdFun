package com.aritxonly.bdfun

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.navigationevent.NavigationEvent
import top.yukonga.miuix.kmp.nav.gesture.LocalNavBackDistance

internal fun paneBackProgress(start: NavigationEvent, event: NavigationEvent, width: Int) =
    com.aritxonly.bdfun.ui.fingerBackProgress(start, event, width)

@Composable
internal fun FingerBackPane(modifier: Modifier, content: @Composable (Modifier) -> Unit) {
    val width = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val distance = remember {
        { start: NavigationEvent, event: NavigationEvent -> paneBackProgress(start, event, width.intValue) }
    }
    CompositionLocalProvider(LocalNavBackDistance provides distance) {
        content(modifier.onSizeChanged { width.intValue = it.width })
    }
}
