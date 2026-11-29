package com.titoodev.nexuscapsule.ui.state

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.core.device.DeviceProfileDetector
import com.titoodev.nexuscapsule.core.di.AppContainer
import com.titoodev.nexuscapsule.core.overlay.OverlayController
import com.titoodev.nexuscapsule.core.overlay.OverlayRuntimeStatus
import com.titoodev.nexuscapsule.core.permissions.AppPermission
import com.titoodev.nexuscapsule.core.permissions.PermissionChecker
import com.titoodev.nexuscapsule.core.permissions.PermissionStatus
import com.titoodev.nexuscapsule.core.permissions.PermissionSummary
import com.titoodev.nexuscapsule.domain.events.CapsuleEventBus
import com.titoodev.nexuscapsule.domain.model.ActivityCategory
import com.titoodev.nexuscapsule.domain.model.AnimationPreferences
import com.titoodev.nexuscapsule.domain.model.AppearancePreferences
import com.titoodev.nexuscapsule.domain.model.BehaviorPreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleUiState
import com.titoodev.nexuscapsule.domain.model.ColorPreferences
import com.titoodev.nexuscapsule.domain.model.GestureAction
import com.titoodev.nexuscapsule.domain.model.GestureType
import com.titoodev.nexuscapsule.domain.model.NotificationFilterPreferences
import com.titoodev.nexuscapsule.domain.model.ShortcutItem
import com.titoodev.nexuscapsule.domain.model.WidgetType
import com.titoodev.nexuscapsule.domain.repository.PreferencesRepository
import com.titoodev.nexuscapsule.domain.state.CapsuleStateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PreviewScenario(val label: String) {
    IDLE("Reposo"),
    MEDIA("Multimedia"),
    NOTIFICATION("Notificación"),
    DOWNLOAD("Descarga"),
    QUICK_CONTROLS("Controles")
}

data class MainUiState(
    val isLoading: Boolean = true,
    val preferences: CapsulePreferences = CapsulePreferences(),
    val deviceProfile: DeviceProfile? = null,
    val permissions: List<PermissionSummary> = emptyList(),
    val overlayStatus: OverlayRuntimeStatus = OverlayRuntimeStatus(),
    val capsuleEngineState: CapsuleUiState = CapsuleUiState(),
    val previewMode: CapsuleDisplayMode = CapsuleDisplayMode.COMPACT,
    val previewScenario: PreviewScenario = PreviewScenario.MEDIA,
    val showOverlayPermissionRationale: Boolean = false
) {
    val essentialPermissionsGranted: Boolean
        get() = permissions
            .filter { !it.permission.isOptional }
            .all { it.isSatisfied }

    val grantedPermissionsCount: Int
        get() = permissions.count { it.isSatisfied }

    val overlayPermissionGranted: Boolean
        get() = permissions
            .firstOrNull { it.permission == AppPermission.SYSTEM_ALERT_WINDOW }
            ?.isSatisfied == true
}

class MainUiViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val permissionChecker: PermissionChecker,
    private val deviceProfileDetector: DeviceProfileDetector,
    private val overlayController: OverlayController,
    private val capsuleEventBus: CapsuleEventBus,
    private val capsuleStateManager: CapsuleStateManager
) : ViewModel() {

    private val deviceProfileState = MutableStateFlow<DeviceProfile?>(null)
    private val permissionsState = MutableStateFlow(permissionChecker.checkAll())
    private val previewModeState = MutableStateFlow(CapsuleDisplayMode.COMPACT)
    private val previewScenarioState = MutableStateFlow(PreviewScenario.MEDIA)
    private val rationaleState = MutableStateFlow(false)
    private var pendingEnableAfterPermission = false

    private val runtimeStates = combine(
        deviceProfileState,
        permissionsState,
        overlayController.status,
        capsuleStateManager.uiState
    ) { profile, permissions, overlay, engineState ->
        RuntimeBundle(profile, permissions, overlay, engineState)
    }

    private val previewAndDialogState = combine(
        previewModeState,
        previewScenarioState,
        rationaleState
    ) { mode, scenario, showRationale ->
        Triple(mode, scenario, showRationale)
    }

    val uiState: StateFlow<MainUiState> = combine(
        preferencesRepository.preferences,
        runtimeStates,
        previewAndDialogState
    ) { preferences, runtime, (previewMode, previewScenario, showRationale) ->
        MainUiState(
            isLoading = false,
            preferences = preferences,
            deviceProfile = runtime.profile,
            permissions = runtime.permissions,
            overlayStatus = runtime.overlayStatus,
            capsuleEngineState = runtime.engineState,
            previewMode = previewMode,
            previewScenario = previewScenario,
            showOverlayPermissionRationale = showRationale
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            isLoading = true,
            permissions = permissionChecker.checkAll()
        )
    )

    private data class RuntimeBundle(
        val profile: DeviceProfile?,
        val permissions: List<PermissionSummary>,
        val overlayStatus: OverlayRuntimeStatus,
        val engineState: CapsuleUiState
    )

    fun refreshSystemState(context: Context) {
        val updatedPermissions = permissionChecker.checkAll()
        permissionsState.value = updatedPermissions

        val profile = deviceProfileDetector.detectCurrentProfile(context)
        deviceProfileState.value = profile
        capsuleEventBus.tryEmit(CapsuleEvent.DeviceProfileUpdated(profile))

        val canDraw = updatedPermissions
            .firstOrNull { it.permission == AppPermission.SYSTEM_ALERT_WINDOW }
            ?.isSatisfied == true

        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            if (pendingEnableAfterPermission && canDraw) {
                pendingEnableAfterPermission = false
                preferencesRepository.setCapsuleEnabled(true)
                overlayController.startOverlay()
            } else if (prefs.capsuleEnabled && canDraw && !overlayController.status.value.isServiceRunning) {
                overlayController.startOverlay()
            } else if (!canDraw && overlayController.status.value.isServiceRunning) {
                overlayController.stopOverlay()
            }
        }
    }

    fun refreshPermissions() {
        permissionsState.value = permissionChecker.checkAll()
    }

    fun setPreviewMode(mode: CapsuleDisplayMode) {
        previewModeState.value = mode
    }

    fun setPreviewScenario(scenario: PreviewScenario) {
        previewScenarioState.value = scenario
    }

    fun setCapsuleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                pendingEnableAfterPermission = false
                preferencesRepository.setCapsuleEnabled(false)
                overlayController.stopOverlay()
                return@launch
            }

            val canDraw = permissionChecker.checkStatus(AppPermission.SYSTEM_ALERT_WINDOW) == PermissionStatus.GRANTED
            if (!canDraw) {
                pendingEnableAfterPermission = true
                rationaleState.value = true
                return@launch
            }

            preferencesRepository.setCapsuleEnabled(true)
            overlayController.startOverlay()
        }
    }

    fun dismissOverlayPermissionRationale() {
        pendingEnableAfterPermission = false
        rationaleState.value = false
    }

    fun requestOverlayPermissionSettings(): Intent? {
        rationaleState.value = false
        return permissionChecker.buildSettingsIntent(AppPermission.SYSTEM_ALERT_WINDOW)
    }

    fun triggerFloatingOverlayTest() {
        viewModelScope.launch {
            val canDraw = permissionChecker.checkStatus(AppPermission.SYSTEM_ALERT_WINDOW) == PermissionStatus.GRANTED
            if (!canDraw) {
                pendingEnableAfterPermission = true
                rationaleState.value = true
                return@launch
            }
            if (!uiState.value.preferences.capsuleEnabled) {
                preferencesRepository.setCapsuleEnabled(true)
            }
            if (overlayController.startOverlay()) {
                capsuleEventBus.emit(CapsuleEvent.CapsuleModeRequested(CapsuleDisplayMode.EXPANDED))
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun updateAppearance(transform: (AppearancePreferences) -> AppearancePreferences) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                prefs.copy(appearance = transform(prefs.appearance))
            }
        }
    }

    fun updateColors(transform: (ColorPreferences) -> ColorPreferences) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                prefs.copy(colors = transform(prefs.colors))
            }
        }
    }

    fun updateAnimations(transform: (AnimationPreferences) -> AnimationPreferences) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                prefs.copy(animations = transform(prefs.animations))
            }
        }
    }

    fun updateBehavior(transform: (BehaviorPreferences) -> BehaviorPreferences) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                prefs.copy(behavior = transform(prefs.behavior))
            }
        }
    }

    fun updateNotificationFilters(
        transform: (NotificationFilterPreferences) -> NotificationFilterPreferences
    ) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                prefs.copy(notifications = transform(prefs.notifications))
            }
        }
    }

    fun setGestureMapping(gestureType: GestureType, action: GestureAction) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                prefs.copy(gestureMappings = prefs.gestureMappings + (gestureType to action))
            }
        }
    }

    fun toggleWidget(widgetType: WidgetType, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                val updated = prefs.widgets.map { widget ->
                    if (widget.type == widgetType) widget.copy(isEnabled = enabled) else widget
                }
                prefs.copy(widgets = updated)
            }
        }
    }

    fun moveWidget(widgetType: WidgetType, moveUp: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                val ordered = prefs.widgets.sortedBy { it.orderIndex }.toMutableList()
                val index = ordered.indexOfFirst { it.type == widgetType }
                if (index == -1) return@updatePreferences prefs
                val targetIndex = if (moveUp) index - 1 else index + 1
                if (targetIndex !in ordered.indices) return@updatePreferences prefs
                val item = ordered.removeAt(index)
                ordered.add(targetIndex, item)
                val reindexed = ordered.mapIndexed { idx, w -> w.copy(orderIndex = idx) }
                prefs.copy(widgets = reindexed)
            }
        }
    }

    fun toggleShortcut(shortcutId: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                val updated = prefs.shortcuts.map { shortcut ->
                    if (shortcut.id == shortcutId) shortcut.copy(isEnabled = enabled) else shortcut
                }
                prefs.copy(shortcuts = updated)
            }
        }
    }

    fun addShortcut(shortcut: ShortcutItem) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                val nextIndex = (prefs.shortcuts.maxOfOrNull { it.orderIndex } ?: -1) + 1
                prefs.copy(shortcuts = prefs.shortcuts + shortcut.copy(orderIndex = nextIndex))
            }
        }
    }

    fun removeShortcut(shortcutId: String) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                val filtered = prefs.shortcuts
                    .filterNot { it.id == shortcutId }
                    .sortedBy { it.orderIndex }
                    .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
                prefs.copy(shortcuts = filtered)
            }
        }
    }

    fun movePriority(category: ActivityCategory, moveUp: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                val list = prefs.behavior.priorityOrder.toMutableList()
                val index = list.indexOf(category)
                if (index == -1) return@updatePreferences prefs
                val targetIndex = if (moveUp) index - 1 else index + 1
                if (targetIndex !in list.indices) return@updatePreferences prefs
                val item = list.removeAt(index)
                list.add(targetIndex, item)
                prefs.copy(behavior = prefs.behavior.copy(priorityOrder = list))
            }
        }
    }

    fun resetPreferences() {
        viewModelScope.launch {
            preferencesRepository.resetToDefaults()
            overlayController.stopOverlay()
        }
    }

    fun buildSettingsIntent(permission: AppPermission) =
        permissionChecker.buildSettingsIntent(permission)
}

class MainUiViewModelFactory(
    private val appContainer: AppContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainUiViewModel::class.java)) {
            return MainUiViewModel(
                preferencesRepository = appContainer.preferencesRepository,
                permissionChecker = appContainer.permissionChecker,
                deviceProfileDetector = appContainer.deviceProfileDetector,
                overlayController = appContainer.overlayController,
                capsuleEventBus = appContainer.capsuleEventBus,
                capsuleStateManager = appContainer.capsuleStateManager
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
