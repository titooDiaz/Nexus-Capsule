package com.titoodev.nexuscapsule.ui.state

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.WindowMetrics
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.titoodev.nexuscapsule.core.device.AndroidDeviceProfileDetector
import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.core.device.DeviceProfileDetector
import com.titoodev.nexuscapsule.core.device.DisplayOrientation
import com.titoodev.nexuscapsule.core.overlay.OverlayController
import com.titoodev.nexuscapsule.core.overlay.OverlayRuntimeStatus
import com.titoodev.nexuscapsule.core.permissions.AppPermission
import com.titoodev.nexuscapsule.core.permissions.PermissionChecker
import com.titoodev.nexuscapsule.core.permissions.PermissionStatus
import com.titoodev.nexuscapsule.core.permissions.PermissionSummary
import com.titoodev.nexuscapsule.data.preferences.DataStorePreferencesRepository
import com.titoodev.nexuscapsule.domain.events.DefaultCapsuleEventBus
import com.titoodev.nexuscapsule.domain.state.CapsuleStateManager
import com.titoodev.nexuscapsule.domain.model.ActivityCategory
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsuleStyle
import com.titoodev.nexuscapsule.domain.model.GestureAction
import com.titoodev.nexuscapsule.domain.model.GestureType
import com.titoodev.nexuscapsule.domain.model.ShortcutItem
import com.titoodev.nexuscapsule.domain.model.ShortcutType
import com.titoodev.nexuscapsule.domain.model.SystemQuickAction
import com.titoodev.nexuscapsule.domain.model.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class MainUiViewModelTest {

    @get:Rule
    val tmpFolder: TemporaryFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `updates preferences, overlay controller, priorities, widgets and resets to defaults`() = runTest(testDispatcher) {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tmpFolder.newFile("vm_test_prefs.preferences_pb") }
        )
        val repository = DataStorePreferencesRepository(dataStore)
        var overlayGranted = false
        val fakePermissions = object : PermissionChecker {
            override fun checkStatus(permission: AppPermission): PermissionStatus =
                if (permission == AppPermission.SYSTEM_ALERT_WINDOW && !overlayGranted) {
                    PermissionStatus.DENIED
                } else {
                    PermissionStatus.GRANTED
                }

            override fun checkAll(): List<PermissionSummary> =
                AppPermission.entries.map { PermissionSummary(it, checkStatus(it)) }

            override fun buildSettingsIntent(permission: AppPermission): Intent? = null
        }
        val fakeDetector = object : DeviceProfileDetector {
            private val profile = AndroidDeviceProfileDetector.buildProfile(
                manufacturer = "Google",
                modelName = "Pixel 10 Pro",
                deviceCodeName = "blazer",
                apiLevel = 36,
                screenWidthPx = 1280,
                screenHeightPx = 2856,
                density = 3f,
                densityDpi = 480,
                statusBarHeightPx = 120,
                safeTopInsetPx = 120,
                cutoutLeftPx = 602,
                cutoutTopPx = 30,
                cutoutRightPx = 678,
                cutoutBottomPx = 106,
                orientation = DisplayOrientation.PORTRAIT,
                isFullscreen = false
            )

            override fun detectCurrentProfile(context: Context): DeviceProfile = profile
            override fun detectFromWindowMetrics(
                windowMetrics: WindowMetrics,
                configuration: Configuration,
                rotation: Int
            ): DeviceProfile = profile
        }
        val fakeOverlayController = object : OverlayController {
            private val _status = MutableStateFlow(OverlayRuntimeStatus())
            override val status: StateFlow<OverlayRuntimeStatus> = _status
            override fun startOverlay(): Boolean {
                _status.update { it.copy(isServiceRunning = true, isOverlayAttached = true) }
                return true
            }
            override fun stopOverlay() {
                _status.value = OverlayRuntimeStatus()
            }
            override fun syncWithPreference(enabled: Boolean): Boolean =
                if (enabled) startOverlay() else { stopOverlay(); true }
            override fun updateStatus(transform: (OverlayRuntimeStatus) -> OverlayRuntimeStatus) {
                _status.update(transform)
            }
        }

        val bus = DefaultCapsuleEventBus()
        val stateManager = CapsuleStateManager(
            eventBus = bus,
            preferencesRepository = repository,
            scope = backgroundScope,
            dispatchers = object : com.titoodev.nexuscapsule.core.coroutines.DispatcherProvider {
                override val main = testDispatcher
                override val io = testDispatcher
                override val default = testDispatcher
                override val unconfined = testDispatcher
            }
        ).apply { start() }

        val viewModel = MainUiViewModel(
            preferencesRepository = repository,
            permissionChecker = fakePermissions,
            deviceProfileDetector = fakeDetector,
            overlayController = fakeOverlayController,
            capsuleEventBus = bus,
            capsuleStateManager = stateManager
        )

        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }

        // Requesting enable without SYSTEM_ALERT_WINDOW opens rationale instead of starting service
        viewModel.setCapsuleEnabled(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showOverlayPermissionRationale)
        assertFalse(fakeOverlayController.status.value.isServiceRunning)

        // Grant permission and enable
        overlayGranted = true
        viewModel.dismissOverlayPermissionRationale()
        viewModel.refreshPermissions()
        viewModel.setCapsuleEnabled(true)
        advanceUntilIdle()
        assertTrue(fakeOverlayController.status.value.isServiceRunning)

        viewModel.completeOnboarding()
        viewModel.setPreviewMode(CapsuleDisplayMode.EXPANDED)
        viewModel.setPreviewScenario(PreviewScenario.DOWNLOAD)
        viewModel.updateAppearance { it.copy(style = CapsuleStyle.INTERACTIVE_BAR, widthDp = 200f) }
        viewModel.setGestureMapping(GestureType.SINGLE_TAP, GestureAction.TOGGLE_FLASHLIGHT)
        viewModel.toggleWidget(WidgetType.TIMER, true)
        viewModel.movePriority(ActivityCategory.MEDIA, moveUp = true)
        viewModel.addShortcut(
            ShortcutItem(
                id = "custom_1",
                label = "No Molestar",
                type = ShortcutType.SYSTEM_ACTION,
                systemAction = SystemQuickAction.DND_TOGGLE
            )
        )
        advanceUntilIdle()

        val state = viewModel.uiState.first { !it.isLoading }
        assertTrue(state.preferences.onboardingCompleted)
        assertTrue(state.preferences.capsuleEnabled)
        assertTrue(state.overlayStatus.isServiceRunning)
        assertEquals(CapsuleDisplayMode.EXPANDED, state.previewMode)
        assertEquals(PreviewScenario.DOWNLOAD, state.previewScenario)
        assertEquals(CapsuleStyle.INTERACTIVE_BAR, state.preferences.appearance.style)
        assertEquals(
            GestureAction.TOGGLE_FLASHLIGHT,
            state.preferences.gestureMappings[GestureType.SINGLE_TAP]
        )
        assertTrue(state.preferences.widgets.first { it.type == WidgetType.TIMER }.isEnabled)
        assertEquals(ActivityCategory.MEDIA, state.preferences.behavior.priorityOrder[1])
        assertTrue(state.preferences.shortcuts.any { it.id == "custom_1" })
        assertTrue(state.essentialPermissionsGranted)

        viewModel.resetPreferences()
        advanceUntilIdle()

        val resetState = viewModel.uiState.first { !it.isLoading && !it.preferences.capsuleEnabled }
        assertFalse(resetState.preferences.capsuleEnabled)
        assertFalse(fakeOverlayController.status.value.isServiceRunning)
        assertEquals(CapsuleStyle.CLASSIC, resetState.preferences.appearance.style)

        collectJob.cancel()
    }
}
