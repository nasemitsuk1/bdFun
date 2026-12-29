package com.aritxonly.bdfun

/** 仅在主线程使用。完成、销毁和超时可能先后到达，每个释放操作只执行一次。 */
internal class TransitionCleanup {
    private val actions = ArrayDeque<() -> Unit>()
    private var finished = false
    val pending get() = actions.isNotEmpty()

    fun enqueue(action: () -> Unit) {
        if (finished) action() else actions.addLast(action)
    }

    fun finish() {
        finished = true
        while (actions.isNotEmpty()) actions.removeFirst().invoke()
    }
}
