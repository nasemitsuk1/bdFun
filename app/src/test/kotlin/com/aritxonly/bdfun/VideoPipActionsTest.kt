package com.aritxonly.bdfun

import com.aritxonly.bdfun.core.application.PlaybackSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoPipActionsTest {
    private fun mode(
        enabled: Boolean = true,
        owned: Boolean = true,
        receiverReady: Boolean = true,
        playWhenReady: Boolean = true,
        ended: Boolean = false,
    ) = pipActionMode(
        enabled = enabled,
        owned = owned,
        receiverReady = receiverReady,
        playback = PlaybackSnapshot(playWhenReady = playWhenReady, ended = ended),
    )

    @Test fun disabledFeatureHidesAction() = assertEquals(PipActionMode.Hidden, mode(enabled = false))

    @Test fun pageWithoutOwnershipHidesAction() = assertEquals(PipActionMode.Hidden, mode(owned = false))

    @Test fun receiverRegistrationFailureHidesAction() =
        assertEquals(PipActionMode.Hidden, mode(receiverReady = false))

    @Test fun playingShowsPause() = assertEquals(PipActionMode.Pause, mode())

    @Test fun pausedShowsPlay() = assertEquals(PipActionMode.Play, mode(playWhenReady = false))

    @Test fun endedShowsPlayEvenWhenPlaybackIntentIsReady() =
        assertEquals(PipActionMode.Play, mode(playWhenReady = true, ended = true))

    @Test fun refreshOnlyWhenDerivedModeChanges() {
        val rendered = mutableListOf<PipActionMode>()
        val tracker = PipActionChangeTracker { rendered.add(it) }
        tracker.update(PipActionMode.Hidden)
        tracker.update(PipActionMode.Hidden)
        tracker.update(PipActionMode.Pause)
        tracker.update(PipActionMode.Pause)
        tracker.update(PipActionMode.Play)
        tracker.update(PipActionMode.Play)
        tracker.update(PipActionMode.Hidden)
        assertEquals(
            listOf(PipActionMode.Hidden, PipActionMode.Pause, PipActionMode.Play, PipActionMode.Hidden),
            rendered,
        )
    }

    @Test fun resetAllowsSendingSameModeAgainAfterReenter() {
        val rendered = mutableListOf<PipActionMode>()
        val tracker = PipActionChangeTracker { rendered.add(it) }
        tracker.update(PipActionMode.Pause)
        tracker.reset()
        tracker.update(PipActionMode.Pause)
        assertEquals(listOf(PipActionMode.Pause, PipActionMode.Pause), rendered)
    }

    @Test fun toggleOnlyAcceptsPageActionAndRunsOnce() {
        var toggles = 0
        dispatchPipToggle("page-a", null) { toggles++ }
        dispatchPipToggle("page-a", "page-b") { toggles++ }
        dispatchPipToggle("page-a", "page-a") { toggles++ }
        assertEquals(1, toggles)
    }
}
