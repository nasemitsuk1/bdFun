package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.PortraitSearchActivity
import com.aritxonly.bdfun.navigateToVideoByBvid
import com.aritxonly.bdfun.core.application.EmojiPanelStateHolder
import com.aritxonly.bdfun.core.application.EmoteStore
import com.aritxonly.bdfun.core.application.VideoLinkTitleStore
import com.aritxonly.bdfun.presentation.EmotePresentationState
import com.aritxonly.bdfun.ui.RichTextDependencies

internal fun assembleRichText(
    emotes: EmotePresentationState,
    titles: VideoLinkTitleStore,
    store: EmoteStore,
    images: coil.ImageLoader?,
) = RichTextDependencies(
    emotes, titles, { scope -> EmojiPanelStateHolder(store, scope) },
    { context, bvid -> navigateToVideoByBvid(context, bvid) },
    { context, keyword ->
        context.startActivity(android.content.Intent(context, PortraitSearchActivity::class.java)
            .putExtra(PortraitSearchActivity.EXTRA_TAG_QUERY, keyword))
    },
    images,
)
