package com.aritxonly.bdfun.core.application

interface AudioPreviewController : AutoCloseable {
    val positionMs: Long
    val durationMs: Long
    fun start(url: String)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
}

enum class AudioPreviewStatus { Idle, Loading, Playing, Paused, Failed }
