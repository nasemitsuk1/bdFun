package com.aritxonly.bdfun

import android.view.View
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** 由底页持有已提交的退场。取消协程本身不能保证 finally 在下一次测量前运行。 */
internal class ActivitySlideTail(
    private val source: BdFunActivity,
    private val destination: Class<*>,
    private val page: View,
    private var progress: Float,
    private val render: (Float) -> Unit,
    private val remove: () -> Unit,
) {
    private var job: Job? = null
    private var released = false

    fun progressFor(type: Class<*>, content: View): Float? =
        progress.coerceIn(0f, 1f).takeIf { !released && type == destination && page === content }

    fun start(animate: suspend (Float, (Float) -> Unit) -> Unit) {
        render(progress)
        job = source.lifecycleScope.launch(AndroidUiDispatcher.CurrentThread) {
            try {
                animate(progress) { next ->
                    if (!released && source.slideTail === this@ActivitySlideTail) {
                        progress = next
                        render(next)
                    }
                }
            } finally {
                release()
            }
        }
    }

    fun stop() {
        job?.cancel()
        release()
    }

    private fun release() {
        if (released) return
        released = true
        if (source.slideTail === this) source.slideTail = null
        remove()
    }
}
