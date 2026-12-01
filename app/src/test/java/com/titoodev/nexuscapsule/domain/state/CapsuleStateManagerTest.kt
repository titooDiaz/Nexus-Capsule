package com.titoodev.nexuscapsule.domain.state

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.titoodev.nexuscapsule.core.coroutines.DispatcherProvider
import com.titoodev.nexuscapsule.data.preferences.DataStorePreferencesRepository
import com.titoodev.nexuscapsule.domain.events.DefaultCapsuleEventBus
import com.titoodev.nexuscapsule.domain.model.ActivityCategory
import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import com.titoodev.nexuscapsule.domain.model.DownloadStatus
import com.titoodev.nexuscapsule.domain.model.GestureAction
import com.titoodev.nexuscapsule.domain.model.GestureType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CapsuleStateManagerTest {

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder()

    private fun testDispatchers(dispatcher: CoroutineDispatcher) = object : DispatcherProvider {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
        override val unconfined: CoroutineDispatcher = dispatcher
    }

    @Test
    fun `keeps simultaneous activities and orders by configurable priority`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tmpFolder.newFile("state_mgr_priority.preferences_pb") }
        )
        val prefsRepo = DataStorePreferencesRepository(dataStore)
        prefsRepo.setCapsuleEnabled(true)

        var virtualNowMs = 1_000L
        val bus = DefaultCapsuleEventBus()
        val manager = CapsuleStateManager(
            eventBus = bus,
            preferencesRepository = prefsRepo,
            scope = backgroundScope,
            dispatchers = testDispatchers(dispatcher),
            clockMs = { virtualNowMs }
        )
        manager.start()
        runCurrent()

        val media = CapsuleActivity.MediaActivity(
            id = "media:spotify",
            timestampMs = virtualNowMs,
            packageName = "com.spotify.music",
            appName = "Spotify",
            title = "Song A",
            artist = "Artist",
            isPlaying = true,
            positionMs = 10_000L,
            durationMs = 180_000L
        )
        val download = CapsuleActivity.DownloadActivity(
            id = "dl:1",
            timestampMs = virtualNowMs,
            packageName = "com.android.vending",
            downloadKey = "1",
            appName = "Play Store",
            fileName = "Update.apk",
            progressPercent = 45,
            bytesDownloaded = 45L,
            totalBytes = 100L,
            speedBytesPerSec = 10L,
            status = DownloadStatus.RUNNING
        )
        val normalNotif = CapsuleActivity.NotificationActivity(
            id = "notif:1",
            timestampMs = virtualNowMs,
            packageName = "com.whatsapp",
            notificationKey = "k1",
            appName = "WhatsApp",
            title = "Alex",
            text = "Hola!",
            ttlMs = 5_000L
        )

        bus.emit(CapsuleEvent.MediaStarted(media))
        bus.emit(CapsuleEvent.DownloadStarted(download))
        bus.emit(CapsuleEvent.NotificationReceived(normalNotif))
        runCurrent()

        val state = manager.uiState.value
        assertEquals(3, state.totalActivities)
        // Media has higher priority than Download and Normal Notification
        assertEquals("media:spotify", state.activeActivity?.id)

        // User cycles to next activity -> sees Download without destroying Media
        manager.selectNextActivity()
        assertEquals("dl:1", manager.uiState.value.activeActivity?.id)
        assertEquals(3, manager.uiState.value.totalActivities)

        // Reorder priority so DOWNLOAD outranks MEDIA
        prefsRepo.updatePreferences { prefs ->
            val reordered = listOf(
                ActivityCategory.DOWNLOAD,
                ActivityCategory.CALL,
                ActivityCategory.URGENT_NOTIFICATION,
                ActivityCategory.MEDIA,
                ActivityCategory.TIMER_STOPWATCH,
                ActivityCategory.SYSTEM_CONTROL,
                ActivityCategory.NOTIFICATION,
                ActivityCategory.BATTERY,
                ActivityCategory.SHORTCUT_HUB
            )
            prefs.copy(behavior = prefs.behavior.copy(priorityOrder = reordered))
        }
        runCurrent()

        // Active stays pinned until dismissed, then next top priority is Download
        manager.dismissActivity("dl:1")
        assertEquals("media:spotify", manager.uiState.value.activeActivity?.id)
        assertEquals(2, manager.uiState.value.totalActivities)

        manager.stop()
    }

    @Test
    fun `temporary notifications expire after TTL without destroying persistent media`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tmpFolder.newFile("state_mgr_ttl.preferences_pb") }
        )
        val prefsRepo = DataStorePreferencesRepository(dataStore)
        prefsRepo.setCapsuleEnabled(true)

        var virtualNowMs = 10_000L
        val bus = DefaultCapsuleEventBus()
        val manager = CapsuleStateManager(
            eventBus = bus,
            preferencesRepository = prefsRepo,
            scope = backgroundScope,
            dispatchers = testDispatchers(dispatcher),
            clockMs = { virtualNowMs }
        )
        manager.start()
        runCurrent()

        val notif = CapsuleActivity.NotificationActivity(
            id = "notif:urgent",
            timestampMs = virtualNowMs,
            packageName = "com.whatsapp",
            notificationKey = "k2",
            appName = "WhatsApp",
            title = "Urgent",
            text = "Call me",
            isUrgent = true,
            ttlMs = 3_000L
        )
        val media = CapsuleActivity.MediaActivity(
            id = "media:ytm",
            timestampMs = virtualNowMs,
            packageName = "com.google.android.apps.youtube.music",
            appName = "YT Music",
            title = "Track",
            artist = "Band",
            isPlaying = true,
            positionMs = 0L,
            durationMs = 200_000L
        )

        bus.emit(CapsuleEvent.MediaStarted(media))
        bus.emit(CapsuleEvent.NotificationReceived(notif))
        runCurrent()

        assertEquals("notif:urgent", manager.uiState.value.activeActivity?.id)
        assertEquals(CapsuleDisplayMode.TEMPORARY_NOTIFICATION, manager.uiState.value.displayMode)

        virtualNowMs += 3_100L
        advanceTimeBy(3_100L)
        runCurrent()

        // Notification expired, persistent media remains active in MINIMIZED mode
        assertEquals("media:ytm", manager.uiState.value.activeActivity?.id)
        assertEquals(1, manager.uiState.value.totalActivities)
        assertEquals(CapsuleDisplayMode.MINIMIZED, manager.uiState.value.displayMode)

        bus.emit(CapsuleEvent.MediaStopped("com.google.android.apps.youtube.music"))
        runCurrent()

        assertNull(manager.uiState.value.activeActivity)
        assertEquals(CapsuleDisplayMode.HIDDEN, manager.uiState.value.displayMode)

        manager.stop()
    }

    @Test
    fun `respects notification filters and gesture triggers`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tmpFolder.newFile("state_mgr_filters.preferences_pb") }
        )
        val prefsRepo = DataStorePreferencesRepository(dataStore)
        prefsRepo.setCapsuleEnabled(true)
        prefsRepo.updatePreferences { prefs ->
            prefs.copy(
                notifications = prefs.notifications.copy(blockedPackages = setOf("com.noisy.app")),
                gestureMappings = prefs.gestureMappings + (GestureType.DOUBLE_TAP to GestureAction.EXPAND_OR_COLLAPSE)
            )
        }

        val bus = DefaultCapsuleEventBus()
        val manager = CapsuleStateManager(
            eventBus = bus,
            preferencesRepository = prefsRepo,
            scope = backgroundScope,
            dispatchers = testDispatchers(dispatcher),
            clockMs = { 5_000L }
        )
        manager.start()
        runCurrent()

        bus.emit(
            CapsuleEvent.NotificationReceived(
                CapsuleActivity.NotificationActivity(
                    id = "blocked",
                    timestampMs = 5_000L,
                    packageName = "com.noisy.app",
                    notificationKey = "b1",
                    appName = "Noisy",
                    title = "Spam",
                    text = "Ignore"
                )
            )
        )
        runCurrent()
        assertTrue(manager.uiState.value.queuedActivities.isEmpty())

        bus.emit(CapsuleEvent.GestureTriggered(GestureType.DOUBLE_TAP))
        runCurrent()
        assertEquals(CapsuleDisplayMode.EXPANDED, manager.uiState.value.displayMode)

        manager.stop()
        advanceUntilIdle()
    }
}
