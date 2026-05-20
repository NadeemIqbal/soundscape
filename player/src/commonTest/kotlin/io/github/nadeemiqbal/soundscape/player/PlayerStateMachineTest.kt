package io.github.nadeemiqbal.soundscape.player

import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PlayerStateMachineTest {
    @Test
    fun idleToBufferingOnPrepare() {
        assertEquals(PlaybackState.Buffering, PlayerStateMachine.transition(PlaybackState.Idle, PlayerEvent.Prepare))
    }

    @Test
    fun bufferingToReadyOnBufferReady() {
        assertEquals(PlaybackState.Ready, PlayerStateMachine.transition(PlaybackState.Buffering, PlayerEvent.BufferReady))
    }

    @Test
    fun readyToPlayingOnPlay() {
        assertEquals(PlaybackState.Playing, PlayerStateMachine.transition(PlaybackState.Ready, PlayerEvent.Play))
    }

    @Test
    fun pausedToPlayingOnPlay() {
        assertEquals(PlaybackState.Playing, PlayerStateMachine.transition(PlaybackState.Paused, PlayerEvent.Play))
    }

    @Test
    fun playingToPausedOnPause() {
        assertEquals(PlaybackState.Paused, PlayerStateMachine.transition(PlaybackState.Playing, PlayerEvent.Pause))
    }

    @Test
    fun playingToEndedOnCompleted() {
        assertEquals(PlaybackState.Ended, PlayerStateMachine.transition(PlaybackState.Playing, PlayerEvent.Completed))
    }

    @Test
    fun anyToIdleOnStop() {
        assertEquals(PlaybackState.Idle, PlayerStateMachine.transition(PlaybackState.Playing, PlayerEvent.Stop))
        assertEquals(PlaybackState.Idle, PlayerStateMachine.transition(PlaybackState.Buffering, PlayerEvent.Stop))
    }

    @Test
    fun failedTransitionsToError() {
        val err = SoundscapeException.PlatformError("boom")
        val state = PlayerStateMachine.transition(PlaybackState.Playing, PlayerEvent.Failed(err))
        assertIs<PlaybackState.Error>(state)
        assertEquals(err, state.cause)
    }

    @Test
    fun unrelatedEventsDoNotChangeState() {
        assertEquals(PlaybackState.Idle, PlayerStateMachine.transition(PlaybackState.Idle, PlayerEvent.Pause))
        assertEquals(PlaybackState.Idle, PlayerStateMachine.transition(PlaybackState.Idle, PlayerEvent.BufferReady))
    }
}

class QueueTest {
    @Test
    fun emptyQueueHasNoCurrent() {
        val q = PlayerQueue()
        kotlin.test.assertNull(q.current)
        kotlin.test.assertFalse(q.hasNext)
        kotlin.test.assertFalse(q.hasPrev)
    }

    @Test
    fun nextAdvancesAndPrevRetreats() {
        val items = (1..3).map { item("$it") }
        val q = PlayerQueue()
        q.set(items)
        assertEquals(items[0], q.current)
        assertEquals(items[1], q.next())
        assertEquals(items[2], q.next())
        kotlin.test.assertNull(q.next())
        assertEquals(items[1], q.prev())
    }

    @Test
    fun jumpToOutOfBoundsReturnsNull() {
        val q = PlayerQueue()
        q.set(listOf(item("a")))
        kotlin.test.assertNull(q.jumpTo(5))
    }

    private fun item(id: String) = MediaItem(
        id = id,
        source = io.github.nadeemiqbal.soundscape.core.AudioSource.File("/tmp/$id"),
    )
}
