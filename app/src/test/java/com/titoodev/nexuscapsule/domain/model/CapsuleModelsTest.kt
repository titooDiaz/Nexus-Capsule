package com.titoodev.nexuscapsule.domain.model

import android.os.Build
import com.titoodev.nexuscapsule.core.animations.AnimationPreset
import com.titoodev.nexuscapsule.core.permissions.AppPermission
import com.titoodev.nexuscapsule.core.permissions.PermissionStatus
import com.titoodev.nexuscapsule.core.permissions.PermissionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsuleModelsTest {

    @Test
    fun `media progress fraction clamps safely within 0 and 1`() {
        val active = CapsuleActivity.MediaActivity(
            id = "m1",
            timestampMs = 1L,
            packageName = "com.spotify.music",
            appName = "Spotify",
            title = "Track",
            artist = "Artist",
            isPlaying = true,
            positionMs = 50_000L,
            durationMs = 100_000L
        )
        assertEquals(0.5f, active.progressFraction, 0.001f)

        val zeroDuration = active.copy(durationMs = 0L)
        assertEquals(0f, zeroDuration.progressFraction, 0.001f)
    }

    @Test
    fun `animation preferences resolve clamps extreme speed and bounce`() {
        val extreme = AnimationPreferences(
            preset = AnimationPreset.EXPRESSIVE_SPRING,
            speedMultiplier = 10f,
            bounceFactor = 10f,
            enableMediaWaveAnimation = false
        ).resolve()

        assertTrue(extreme.dampingRatio in 0.45f..1.0f)
        assertTrue(extreme.stiffness in 120f..1200f)
        assertTrue(extreme.durationMs in 80..900)
        assertFalse(extreme.enableMediaWaveAnimation)
    }

    @Test
    fun `permission requirements respect API thresholds`() {
        assertFalse(AppPermission.POST_NOTIFICATIONS.isRequiredOnApi(Build.VERSION_CODES.S))
        assertTrue(AppPermission.POST_NOTIFICATIONS.isRequiredOnApi(Build.VERSION_CODES.TIRAMISU))

        val satisfied = PermissionSummary(
            permission = AppPermission.POST_NOTIFICATIONS,
            status = PermissionStatus.NOT_REQUIRED
        )
        assertTrue(satisfied.isSatisfied)
    }

    @Test
    fun `capsule ui state tracks multiple activities`() {
        val m1 = CapsuleActivity.TimerActivity("t1", 1L, "Timer", 10_000L, 60_000L, true, false)
        val m2 = CapsuleActivity.BatteryActivity("b1", 2L, 85, true, false)
        val state = CapsuleUiState(
            displayMode = CapsuleDisplayMode.COMPACT,
            activeActivity = m1,
            queuedActivities = listOf(m1, m2)
        )
        assertEquals(2, state.totalActivities)
        assertTrue(state.hasMultipleActivities)
    }
}
