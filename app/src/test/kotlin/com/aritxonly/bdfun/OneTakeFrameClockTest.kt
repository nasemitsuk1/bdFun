package com.aritxonly.bdfun

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class OneTakeFrameClockTest {
    private class Frames : MonotonicFrameClock {
        val times = Channel<Long>(Channel.UNLIMITED)
        var requests = 0
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            requests++
            return onFrame(times.receive())
        }
    }

    @Test fun alreadyQueuedFrameCannotRecomposeDuringClose() = runBlocking {
        val source = Frames()
        val clock = OneTakeFrameClock(source)
        val received = mutableListOf<Long>()
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            clock.withFrameNanos<String?> { received.add(it); null }
        }
        assertEquals(1, source.requests)
        clock.pause()
        source.times.send(11L)
        yield()
        assertEquals(emptyList<Long>(), received)
        assertFalse(pending.isCompleted)
        assertEquals(1, source.requests)
        clock.resume()
        source.times.send(22L)
        assertNull(pending.await())
        assertEquals(listOf(22L), received)
    }

    @Test fun cancellingPausedRequestNeverRunsItOnResume() = runBlocking {
        val source = Frames()
        val clock = OneTakeFrameClock(source)
        clock.pause()
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            clock.withFrameNanos { error("已取消的回调不能交付") }
        }
        pending.cancelAndJoin()
        assertEquals(0, source.requests)
        clock.resume()
        source.times.send(33L)
        assertEquals(33L, clock.withFrameNanos { it })
    }
}
