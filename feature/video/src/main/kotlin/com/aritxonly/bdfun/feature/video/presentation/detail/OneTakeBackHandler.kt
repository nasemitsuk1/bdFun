package com.aritxonly.bdfun.ui

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.map

interface OneTakeBackTarget {
    fun previewBack(progress: Float)
    fun stopPreview()
}

@Composable
fun OneTakeBackHandler(preview: Boolean = true, onBack: () -> Unit) {
    val target = LocalActivity.current as? OneTakeBackTarget
    PredictiveBackHandler { events ->
        runOneTakeBack(if (preview) target else null, events.map { it.progress }, onBack)
    }
}

internal suspend fun runOneTakeBack(
    target: OneTakeBackTarget?, progress: kotlinx.coroutines.flow.Flow<Float>, onBack: () -> Unit,
) {
    try {
        progress.collect { target?.previewBack(it) }
        onBack()
    } finally {
        target?.stopPreview()
    }
}
