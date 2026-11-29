package com.titoodev.nexuscapsule.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.titoodev.nexuscapsule.core.animations.AnimationPreset
import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleStyle
import com.titoodev.nexuscapsule.domain.model.GestureAction
import com.titoodev.nexuscapsule.domain.model.GestureType
import com.titoodev.nexuscapsule.domain.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class DataStorePreferencesRepositoryTest {

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder()

    private fun createRepository(scope: CoroutineScope): DataStorePreferencesRepository {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tmpFolder.newFile("test_nexus_prefs.preferences_pb") }
        )
        return DataStorePreferencesRepository(dataStore = dataStore)
    }

    @Test
    fun `returns default preferences initially`() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(backgroundScope)

        val prefs = repository.preferences.first()

        assertEquals(CapsulePreferences(), prefs)
        assertFalse(prefs.capsuleEnabled)
        assertFalse(prefs.onboardingCompleted)
    }

    @Test
    fun `persists updates and resets back to defaults`() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(backgroundScope)

        repository.setCapsuleEnabled(true)
        repository.setOnboardingCompleted(true)
        repository.updatePreferences { current ->
            current.copy(
                appearance = current.appearance.copy(
                    style = CapsuleStyle.EXTENDED,
                    widthDp = 180f,
                    cornerRadiusDp = 30f
                ),
                colors = current.colors.copy(
                    themeMode = ThemeMode.DARK
                ),
                animations = current.animations.copy(
                    preset = AnimationPreset.SNAPPY,
                    speedMultiplier = 1.4f
                ),
                gestureMappings = current.gestureMappings + (GestureType.DOUBLE_TAP to GestureAction.TOGGLE_PLAY_PAUSE),
                notifications = current.notifications.copy(
                    blockedPackages = setOf("com.example.noisy"),
                    hideSensitiveContent = true
                )
            )
        }

        val updated = repository.preferences.first()
        assertTrue(updated.capsuleEnabled)
        assertTrue(updated.onboardingCompleted)
        assertEquals(CapsuleStyle.EXTENDED, updated.appearance.style)
        assertEquals(180f, updated.appearance.widthDp, 0.01f)
        assertEquals(ThemeMode.DARK, updated.colors.themeMode)
        assertEquals(AnimationPreset.SNAPPY, updated.animations.preset)
        assertEquals(GestureAction.TOGGLE_PLAY_PAUSE, updated.gestureMappings[GestureType.DOUBLE_TAP])
        assertTrue("com.example.noisy" in updated.notifications.blockedPackages)
        assertTrue(updated.notifications.hideSensitiveContent)

        repository.resetToDefaults()
        val reset = repository.preferences.first()
        assertEquals(CapsulePreferences(), reset)
    }
}
