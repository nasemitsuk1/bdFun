package com.aritxonly.bdfun

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.aritxonly.bdfun.core.model.video.VideoMusic
import com.aritxonly.bdfun.input.setContent
import com.aritxonly.bdfun.ui.*

internal fun openVideoMusic(context: Context, song: VideoMusic, videos: Boolean = false) {
    context.startActivity(Intent(context, VideoMusicActivity::class.java).apply {
        putExtra("music_id", song.id)
        putExtra("title", song.title)
        putExtra("artist", song.actor)
        putExtra("cover", song.cover)
        putExtra("aid", song.aid)
        putExtra("cid", song.cid)
        putExtra("videos", videos)
    })
}

class VideoMusicActivity : BdFunActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppGraph.ensure(applicationContext)
        val song = VideoMusic(
            intent.getStringExtra("music_id").orEmpty(), intent.getStringExtra("title").orEmpty(),
            intent.getStringExtra("artist").orEmpty(), "", intent.getLongExtra("aid", 0),
            intent.getLongExtra("cid", 0), intent.getStringExtra("cover").orEmpty(),
        )
        val videos = intent.getBooleanExtra("videos", false)
        setContent {
            val scope = rememberCoroutineScope()
            val page = remember { AppGraph.videoPageState(scope) }
            val holder = remember { page.dependencies.controllers.music() }
            val resolver = remember { page.dependencies.controllers.audioPreview() }
            val music by holder.state.collectAsState()
            val preview = rememberMusicPreview(music.detail?.mv, resolver, AppGraph.settings,
                create = { bvid, status -> AppGraph.audioPreview(applicationContext, bvid, status) },
                pauseOthers = { page.pauseAll() })
            val host = remember { CommentThreadOverlayHost() }
            CompositionLocalProvider(LocalVideoPageState provides page, LocalCommentThreadOverlayHost provides host) {
                com.aritxonly.teakui.navigation.TeakMorphMenuProvider {
                    PhotoViewerRoot(animationsEnabled = AppGraph.settings.animationsEnabled) {
                        VideoMusicScreen(song, videos, holder, AppGraph.settings, ::finish) { MusicProgress(preview) }
                    }
                }
            }
        }
    }
}
