package com.titoodev.nexuscapsule.domain.events

import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CapsuleEventBusTest {

    @Test
    fun `emits and delivers events to subscribers in order`() = runTest(UnconfinedTestDispatcher()) {
        val bus = DefaultCapsuleEventBus()

        val collectedDeferred = async {
            bus.events.take(2).toList()
        }

        val mediaEvent = CapsuleEvent.MediaStarted(
            activity = CapsuleActivity.MediaActivity(
                id = "media:com.spotify.music",
                timestampMs = 1_000L,
                packageName = "com.spotify.music",
                appName = "Spotify",
                title = "Midnight City",
                artist = "M83",
                isPlaying = true,
                positionMs = 15_000L,
                durationMs = 240_000L
            )
        )
        val flashlightEvent = CapsuleEvent.FlashlightChanged(
            enabled = true,
            strengthLevel = 3,
            maxStrengthLevel = 5
        )

        assertTrue(bus.tryEmit(mediaEvent))
        bus.emit(flashlightEvent)

        val collected = collectedDeferred.await()
        assertEquals(2, collected.size)
        assertEquals(mediaEvent, collected[0])
        assertEquals(flashlightEvent, collected[1])
    }
}
