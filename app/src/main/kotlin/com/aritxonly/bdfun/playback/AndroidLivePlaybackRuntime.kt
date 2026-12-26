package com.aritxonly.bdfun.playback

import android.content.Context
import android.view.View
import com.aritxonly.bdfun.feature.live.presentation.LivePlaybackRuntime
import com.aritxonly.bdfun.infra.playback.Media3LivePlayback

internal class AndroidLivePlaybackRuntime(private val platform: Media3LivePlayback) :
    LivePlaybackRuntime, com.aritxonly.bdfun.core.domain.LivePlayback by platform {
    override val aspectRatio = platform.aspectRatio
    override val sessionToken get() = platform.sessionToken
    override fun setAudioOnly(enabled: Boolean) = platform.setAudioOnly(enabled)
    override fun createView(context: Context): View = platform.createView(context)
    override fun bindView(view: View) = platform.bindView(view)
    override fun releaseView(view: View) = platform.releaseView(view)
}
