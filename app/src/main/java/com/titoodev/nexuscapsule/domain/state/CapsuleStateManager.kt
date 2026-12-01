package com.titoodev.nexuscapsule.domain.state

import com.titoodev.nexuscapsule.core.coroutines.DispatcherProvider
import com.titoodev.nexuscapsule.domain.events.CapsuleEventBus
import com.titoodev.nexuscapsule.domain.model.ActivityCategory
import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleUiState
import com.titoodev.nexuscapsule.domain.model.GestureAction
import com.titoodev.nexuscapsule.domain.model.SystemControlType
import com.titoodev.nexuscapsule.domain.repository.PreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Central state engine for Nexus Capsule.
 *
 * Manages simultaneous [CapsuleActivity] entries, configurable priority ordering,
 * event TTL expiration, timed state auto-collapse transitions, and error recovery.
 */
class CapsuleStateManager(
    private val eventBus: CapsuleEventBus,
    private val preferencesRepository: PreferencesRepository,
    private val scope: CoroutineScope,
    private val dispatchers: DispatcherProvider,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private data class ManagedActivity(
        val activity: CapsuleActivity,
        val updatedAtMs: Long,
        val expiresAtMs: Long?
    )

    private val lock = Any()
    private val activitiesById = LinkedHashMap<String, ManagedActivity>()
    private var currentPreferences = CapsulePreferences()
    private var pinnedActivityId: String? = null
    private var currentDisplayMode: CapsuleDisplayMode = CapsuleDisplayMode.HIDDEN
    private var started = false
    private var expirationJob: Job? = null
    private var autoCollapseTimerJob: Job? = null
    private var eventCollectorJob: Job? = null
    private var prefsCollectorJob: Job? = null

    private val _uiState = MutableStateFlow(CapsuleUiState())
    val uiState: StateFlow<CapsuleUiState> = _uiState.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun start() {
        synchronized(lock) {
            if (started) return
            started = true
        }

        prefsCollectorJob = scope.launch(dispatchers.default) {
            runSafely("preferences") {
                preferencesRepository.preferences.collect { prefs ->
                    synchronized(lock) {
                        currentPreferences = prefs
                        if (!prefs.capsuleEnabled) {
                            currentDisplayMode = CapsuleDisplayMode.HIDDEN
                            autoCollapseTimerJob?.cancel()
                        }
                        recomputeAndPublishLocked()
                    }
                }
            }
        }

        eventCollectorJob = scope.launch(dispatchers.default) {
            runSafely("events") {
                eventBus.events.collect { event ->
                    handleEventSafely(event)
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            started = false
            expirationJob?.cancel()
            autoCollapseTimerJob?.cancel()
            expirationJob = null
            autoCollapseTimerJob = null
        }
        prefsCollectorJob?.cancel()
        eventCollectorJob?.cancel()
        prefsCollectorJob = null
        eventCollectorJob = null
    }

    fun processEvent(event: CapsuleEvent) {
        handleEventSafely(event)
    }

    fun requestDisplayMode(mode: CapsuleDisplayMode) {
        synchronized(lock) {
            currentDisplayMode = mode
            if (mode == CapsuleDisplayMode.EXPANDED || mode == CapsuleDisplayMode.MINIMIZED) {
                autoCollapseTimerJob?.cancel()
            }
            recomputeAndPublishLocked()
        }
    }

    fun selectNextActivity() {
        synchronized(lock) {
            val ordered = orderedActivitiesLocked()
            if (ordered.size <= 1) return
            val currentId = resolveActiveActivityLocked(ordered)?.id
            val currentIdx = ordered.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
            val nextIdx = (currentIdx + 1) % ordered.size
            pinnedActivityId = ordered[nextIdx].id
            recomputeAndPublishLocked()
        }
    }

    fun selectPreviousActivity() {
        synchronized(lock) {
            val ordered = orderedActivitiesLocked()
            if (ordered.size <= 1) return
            val currentId = resolveActiveActivityLocked(ordered)?.id
            val currentIdx = ordered.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
            val prevIdx = if (currentIdx - 1 < 0) ordered.lastIndex else currentIdx - 1
            pinnedActivityId = ordered[prevIdx].id
            recomputeAndPublishLocked()
        }
    }

    fun dismissActivity(activityId: String) {
        synchronized(lock) {
            activitiesById.remove(activityId)
            if (pinnedActivityId == activityId) {
                pinnedActivityId = null
            }
            if (activitiesById.isEmpty() && !currentPreferences.behavior.alwaysVisibleWhenIdle) {
                currentDisplayMode = CapsuleDisplayMode.HIDDEN
                autoCollapseTimerJob?.cancel()
            } else if (currentDisplayMode == CapsuleDisplayMode.EXPANDED && activitiesById.isEmpty()) {
                currentDisplayMode = CapsuleDisplayMode.COMPACT
            }
            recomputeAndPublishLocked()
            scheduleNextExpirationLocked()
        }
    }

    fun clearAllActivities() {
        synchronized(lock) {
            activitiesById.clear()
            pinnedActivityId = null
            autoCollapseTimerJob?.cancel()
            currentDisplayMode = if (currentPreferences.capsuleEnabled &&
                currentPreferences.behavior.alwaysVisibleWhenIdle
            ) {
                CapsuleDisplayMode.COMPACT
            } else {
                CapsuleDisplayMode.HIDDEN
            }
            recomputeAndPublishLocked()
            scheduleNextExpirationLocked()
        }
    }

    private suspend fun runSafely(tag: String, block: suspend () -> Unit) {
        while (true) {
            try {
                block()
                break
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                _lastError.value = "Recuperado error en $tag: ${throwable.message ?: "desconocido"}"
                delay(500L)
            }
        }
    }

    private fun handleEventSafely(event: CapsuleEvent) {
        try {
            synchronized(lock) {
                handleEventLocked(event)
                _lastError.value = null
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            _lastError.value = "Error procesando ${event::class.simpleName}: ${throwable.message}"
        }
    }

    private fun handleEventLocked(event: CapsuleEvent) {
        val now = clockMs()
        when (event) {
            is CapsuleEvent.MediaStarted -> {
                upsertActivityLocked(event.activity, now, promoteIfHigherOrIdle = true)
            }
            is CapsuleEvent.MediaChanged -> {
                val existing = activitiesById[event.activity.id]?.activity as? CapsuleActivity.MediaActivity
                val trackChanged = existing == null || existing.title != event.activity.title
                upsertActivityLocked(event.activity, now, promoteIfHigherOrIdle = trackChanged)
            }
            is CapsuleEvent.MediaPaused -> {
                val existing = activitiesById.values
                    .map { it.activity }
                    .filterIsInstance<CapsuleActivity.MediaActivity>()
                    .firstOrNull { it.packageName == event.packageName }
                if (existing != null) {
                    val paused = existing.copy(
                        isPlaying = false,
                        positionMs = event.positionMs,
                        timestampMs = now
                    )
                    upsertActivityLocked(paused, now, promoteIfHigherOrIdle = false)
                }
            }
            is CapsuleEvent.MediaStopped -> {
                val matchingIds = activitiesById.values
                    .map { it.activity }
                    .filterIsInstance<CapsuleActivity.MediaActivity>()
                    .filter { it.packageName == event.packageName }
                    .map { it.id }
                matchingIds.forEach { id ->
                    activitiesById.remove(id)
                    if (pinnedActivityId == id) pinnedActivityId = null
                }
                if (activitiesById.isEmpty() && !currentPreferences.behavior.alwaysVisibleWhenIdle) {
                    currentDisplayMode = CapsuleDisplayMode.HIDDEN
                    autoCollapseTimerJob?.cancel()
                }
                recomputeAndPublishLocked()
                scheduleNextExpirationLocked()
            }
            is CapsuleEvent.NotificationReceived -> {
                if (!isNotificationAllowedLocked(event.activity)) return
                val customTtl = currentPreferences.behavior.notificationDisplayDurationMs.coerceAtLeast(1_500L)
                val adjusted = event.activity.copy(ttlMs = event.activity.ttlMs ?: customTtl)
                upsertActivityLocked(
                    activity = adjusted,
                    nowMs = now,
                    promoteIfHigherOrIdle = true,
                    preferTemporaryBanner = true
                )
            }
            is CapsuleEvent.NotificationRemoved -> {
                val matchingIds = activitiesById.values
                    .map { it.activity }
                    .filterIsInstance<CapsuleActivity.NotificationActivity>()
                    .filter { it.notificationKey == event.notificationKey }
                    .map { it.id }
                matchingIds.forEach { id ->
                    activitiesById.remove(id)
                    if (pinnedActivityId == id) pinnedActivityId = null
                }
                if (activitiesById.isEmpty() && !currentPreferences.behavior.alwaysVisibleWhenIdle) {
                    currentDisplayMode = CapsuleDisplayMode.HIDDEN
                    autoCollapseTimerJob?.cancel()
                }
                recomputeAndPublishLocked()
                scheduleNextExpirationLocked()
            }
            is CapsuleEvent.DownloadStarted,
            is CapsuleEvent.DownloadProgress,
            is CapsuleEvent.DownloadCompleted,
            is CapsuleEvent.DownloadFailed -> {
                val activity = when (event) {
                    is CapsuleEvent.DownloadStarted -> event.activity
                    is CapsuleEvent.DownloadProgress -> event.activity
                    is CapsuleEvent.DownloadCompleted -> event.activity
                    is CapsuleEvent.DownloadFailed -> event.activity
                }
                upsertActivityLocked(
                    activity = activity,
                    nowMs = now,
                    promoteIfHigherOrIdle = event is CapsuleEvent.DownloadStarted
                )
            }
            is CapsuleEvent.FlashlightChanged -> {
                val percent = if (!event.enabled) {
                    0
                } else if (event.maxStrengthLevel > 1) {
                    ((event.strengthLevel.toFloat() / event.maxStrengthLevel) * 100f).toInt().coerceIn(1, 100)
                } else {
                    100
                }
                val activity = CapsuleActivity.SystemControlActivity(
                    id = "sys:flashlight",
                    timestampMs = now,
                    controlType = SystemControlType.FLASHLIGHT,
                    label = if (event.enabled) "Linterna encendida" else "Linterna apagada",
                    percent = percent,
                    isActive = event.enabled,
                    currentLevel = event.strengthLevel,
                    maxLevel = event.maxStrengthLevel
                )
                upsertActivityLocked(activity, now, promoteIfHigherOrIdle = true)
            }
            is CapsuleEvent.VolumeChanged -> {
                val percent = if (event.maxLevel > 0) {
                    ((event.currentLevel.toFloat() / event.maxLevel) * 100f).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                val activity = CapsuleActivity.SystemControlActivity(
                    id = "sys:volume:${event.streamName}",
                    timestampMs = now,
                    controlType = SystemControlType.VOLUME,
                    label = "Volumen ${event.streamName}",
                    percent = percent,
                    isActive = event.currentLevel > 0,
                    currentLevel = event.currentLevel,
                    maxLevel = event.maxLevel
                )
                upsertActivityLocked(activity, now, promoteIfHigherOrIdle = true)
            }
            is CapsuleEvent.BrightnessChanged -> {
                val activity = CapsuleActivity.SystemControlActivity(
                    id = "sys:brightness",
                    timestampMs = now,
                    controlType = SystemControlType.BRIGHTNESS,
                    label = if (event.isAutoBrightness) "Brillo automático" else "Brillo",
                    percent = event.brightnessPercent.coerceIn(0, 100),
                    isActive = true,
                    currentLevel = event.brightnessPercent,
                    maxLevel = 100
                )
                upsertActivityLocked(activity, now, promoteIfHigherOrIdle = true)
            }
            is CapsuleEvent.TimerStarted -> {
                upsertActivityLocked(event.activity, now, promoteIfHigherOrIdle = true)
            }
            is CapsuleEvent.TimerUpdated -> {
                upsertActivityLocked(event.activity, now, promoteIfHigherOrIdle = false)
            }
            is CapsuleEvent.TimerStopped -> {
                val id = "timer:${event.timerId}"
                activitiesById.remove(id)
                activitiesById.remove(event.timerId)
                if (pinnedActivityId == id || pinnedActivityId == event.timerId) {
                    pinnedActivityId = null
                }
                recomputeAndPublishLocked()
                scheduleNextExpirationLocked()
            }
            is CapsuleEvent.BatteryUpdated -> {
                upsertActivityLocked(event.activity, now, promoteIfHigherOrIdle = false)
            }
            is CapsuleEvent.CallStateChanged -> {
                val call = event.activity
                if (call == null) {
                    val callIds = activitiesById.values
                        .map { it.activity }
                        .filterIsInstance<CapsuleActivity.CallActivity>()
                        .map { it.id }
                    callIds.forEach {
                        activitiesById.remove(it)
                        if (pinnedActivityId == it) pinnedActivityId = null
                    }
                    recomputeAndPublishLocked()
                    scheduleNextExpirationLocked()
                } else {
                    upsertActivityLocked(call, now, promoteIfHigherOrIdle = true)
                }
            }
            is CapsuleEvent.CapsuleModeRequested -> {
                currentDisplayMode = event.requestedMode
                if (event.requestedMode == CapsuleDisplayMode.EXPANDED ||
                    event.requestedMode == CapsuleDisplayMode.MINIMIZED
                ) {
                    autoCollapseTimerJob?.cancel()
                }
                recomputeAndPublishLocked()
            }
            is CapsuleEvent.GestureTriggered -> {
                val action = currentPreferences.gestureMappings[event.gestureType] ?: GestureAction.NONE
                applyGestureActionLocked(action)
            }
            is CapsuleEvent.DeviceProfileUpdated -> Unit
        }
    }

    private fun applyGestureActionLocked(action: GestureAction) {
        when (action) {
            GestureAction.EXPAND_OR_COLLAPSE -> {
                currentDisplayMode = if (currentDisplayMode == CapsuleDisplayMode.EXPANDED) {
                    CapsuleDisplayMode.COMPACT
                } else {
                    CapsuleDisplayMode.EXPANDED
                }
                autoCollapseTimerJob?.cancel()
                recomputeAndPublishLocked()
            }
            GestureAction.MINIMIZE_CAPSULE -> {
                currentDisplayMode = CapsuleDisplayMode.MINIMIZED
                autoCollapseTimerJob?.cancel()
                recomputeAndPublishLocked()
            }
            GestureAction.CYCLE_NEXT_ACTIVITY -> {
                val ordered = orderedActivitiesLocked()
                if (ordered.size > 1) {
                    val currentId = resolveActiveActivityLocked(ordered)?.id
                    val currentIdx = ordered.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
                    pinnedActivityId = ordered[(currentIdx + 1) % ordered.size].id
                    recomputeAndPublishLocked()
                }
            }
            GestureAction.CYCLE_PREVIOUS_ACTIVITY -> {
                val ordered = orderedActivitiesLocked()
                if (ordered.size > 1) {
                    val currentId = resolveActiveActivityLocked(ordered)?.id
                    val currentIdx = ordered.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
                    val prevIdx = if (currentIdx - 1 < 0) ordered.lastIndex else currentIdx - 1
                    pinnedActivityId = ordered[prevIdx].id
                    recomputeAndPublishLocked()
                }
            }
            GestureAction.DISMISS_CURRENT_ACTIVITY -> {
                val ordered = orderedActivitiesLocked()
                val current = resolveActiveActivityLocked(ordered) ?: return
                activitiesById.remove(current.id)
                if (pinnedActivityId == current.id) pinnedActivityId = null
                if (activitiesById.isEmpty() && !currentPreferences.behavior.alwaysVisibleWhenIdle) {
                    currentDisplayMode = CapsuleDisplayMode.HIDDEN
                    autoCollapseTimerJob?.cancel()
                }
                recomputeAndPublishLocked()
                scheduleNextExpirationLocked()
            }
            GestureAction.OPEN_QUICK_ACTIONS -> {
                currentDisplayMode = CapsuleDisplayMode.EXPANDED
                autoCollapseTimerJob?.cancel()
                recomputeAndPublishLocked()
            }
            else -> Unit
        }
    }

    private fun isNotificationAllowedLocked(activity: CapsuleActivity.NotificationActivity): Boolean {
        val filter = currentPreferences.notifications
        if (!filter.enabled) return false
        if (activity.packageName in filter.blockedPackages) return false
        if (filter.allowedPackages.isNotEmpty() && activity.packageName !in filter.allowedPackages) {
            return false
        }
        return true
    }

    private fun hasPersistentActivityLocked(): Boolean {
        return activitiesById.values.any { entry ->
            val act = entry.activity
            act.isPersistent || (act is CapsuleActivity.MediaActivity && act.isPlaying)
        }
    }

    private fun scheduleAutoCollapseTimerLocked(delayMs: Long, targetModeOnCollapse: CapsuleDisplayMode) {
        autoCollapseTimerJob?.cancel()
        autoCollapseTimerJob = scope.launch(dispatchers.default) {
            delay(delayMs)
            synchronized(lock) {
                if (currentDisplayMode == CapsuleDisplayMode.TEMPORARY_NOTIFICATION ||
                    currentDisplayMode == CapsuleDisplayMode.COMPACT
                ) {
                    currentDisplayMode = targetModeOnCollapse
                    recomputeAndPublishLocked()
                }
            }
        }
    }

    private fun upsertActivityLocked(
        activity: CapsuleActivity,
        nowMs: Long,
        promoteIfHigherOrIdle: Boolean,
        preferTemporaryBanner: Boolean = false
    ) {
        if (activity.category in currentPreferences.behavior.excludedCategories) {
            return
        }

        val currentOrdered = orderedActivitiesLocked()
        val previousActive = resolveActiveActivityLocked(currentOrdered)

        val expiresAt = activity.ttlMs?.let { ttl -> nowMs + ttl }
        activitiesById[activity.id] = ManagedActivity(
            activity = activity,
            updatedAtMs = nowMs,
            expiresAtMs = expiresAt
        )

        val newPriorityRank = priorityRankLocked(activity.category)
        val previousPriorityRank = previousActive?.let { priorityRankLocked(it.category) } ?: Int.MAX_VALUE

        val isUserExpanding = currentDisplayMode == CapsuleDisplayMode.EXPANDED
        val hasHigherPriority = newPriorityRank < previousPriorityRank
        val shouldPromote = promoteIfHigherOrIdle && (
            previousActive == null ||
                (!isUserExpanding && hasHigherPriority)
            )

        if (shouldPromote) {
            pinnedActivityId = activity.id
        }

        if (currentPreferences.capsuleEnabled && !isUserExpanding) {
            if (preferTemporaryBanner) {
                currentDisplayMode = CapsuleDisplayMode.TEMPORARY_NOTIFICATION
                val targetCollapseMode = if (hasPersistentActivityLocked()) {
                    CapsuleDisplayMode.MINIMIZED
                } else if (currentPreferences.behavior.alwaysVisibleWhenIdle) {
                    CapsuleDisplayMode.COMPACT
                } else {
                    CapsuleDisplayMode.HIDDEN
                }
                val durationMs = currentPreferences.behavior.notificationDisplayDurationMs.coerceAtLeast(3_000L)
                scheduleAutoCollapseTimerLocked(durationMs, targetCollapseMode)
            } else if (shouldPromote) {
                if (activity is CapsuleActivity.MediaActivity) {
                    currentDisplayMode = CapsuleDisplayMode.COMPACT
                    scheduleAutoCollapseTimerLocked(5_000L, CapsuleDisplayMode.MINIMIZED)
                } else {
                    currentDisplayMode = CapsuleDisplayMode.COMPACT
                }
            }
        }

        recomputeAndPublishLocked()
        scheduleNextExpirationLocked()
    }

    private fun priorityRankLocked(category: ActivityCategory): Int {
        val index = currentPreferences.behavior.priorityOrder.indexOf(category)
        return if (index >= 0) index else Int.MAX_VALUE
    }

    private fun orderedActivitiesLocked(): List<CapsuleActivity> {
        return activitiesById.values
            .sortedWith(
                compareBy<ManagedActivity> { priorityRankLocked(it.activity.category) }
                    .thenByDescending { it.updatedAtMs }
            )
            .map { it.activity }
    }

    private fun resolveActiveActivityLocked(ordered: List<CapsuleActivity>): CapsuleActivity? {
        if (ordered.isEmpty()) return null
        val pinned = pinnedActivityId?.let { id -> ordered.firstOrNull { it.id == id } }
        return pinned ?: ordered.first()
    }

    private fun recomputeAndPublishLocked() {
        val ordered = orderedActivitiesLocked()
        val active = resolveActiveActivityLocked(ordered)
        if (active == null) {
            pinnedActivityId = null
        }

        val resolvedMode = when {
            !currentPreferences.capsuleEnabled -> CapsuleDisplayMode.HIDDEN
            ordered.isEmpty() -> {
                when (currentDisplayMode) {
                    CapsuleDisplayMode.EXPANDED -> CapsuleDisplayMode.EXPANDED
                    CapsuleDisplayMode.MINIMIZED -> CapsuleDisplayMode.MINIMIZED
                    else -> if (currentPreferences.behavior.alwaysVisibleWhenIdle) {
                        CapsuleDisplayMode.COMPACT
                    } else {
                        currentDisplayMode
                    }
                }
            }
            currentDisplayMode == CapsuleDisplayMode.HIDDEN -> CapsuleDisplayMode.COMPACT
            else -> currentDisplayMode
        }

        val activeIndex = if (active != null) {
            ordered.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
        } else {
            0
        }

        _uiState.update { previous ->
            previous.copy(
                displayMode = resolvedMode,
                activeActivity = active,
                queuedActivities = ordered,
                activeIndex = activeIndex
            )
        }
    }

    private fun scheduleNextExpirationLocked() {
        expirationJob?.cancel()
        val nextDeadline = activitiesById.values.mapNotNull { it.expiresAtMs }.minOrNull()
        if (nextDeadline == null) {
            expirationJob = null
            return
        }

        val delayMs = (nextDeadline - clockMs()).coerceAtLeast(10L)
        expirationJob = scope.launch(dispatchers.default) {
            delay(delayMs)
            pruneExpiredActivities()
        }
    }

    private fun pruneExpiredActivities() {
        synchronized(lock) {
            val now = clockMs()
            val expiredIds = activitiesById.entries
                .filter { (_, entry) -> entry.expiresAtMs != null && entry.expiresAtMs <= now }
                .map { it.key }

            if (expiredIds.isNotEmpty()) {
                expiredIds.forEach { id ->
                    activitiesById.remove(id)
                    if (pinnedActivityId == id) pinnedActivityId = null
                }
                if (activitiesById.isEmpty()) {
                    currentDisplayMode = if (currentPreferences.capsuleEnabled &&
                        currentPreferences.behavior.alwaysVisibleWhenIdle
                    ) {
                        CapsuleDisplayMode.COMPACT
                    } else {
                        CapsuleDisplayMode.HIDDEN
                    }
                    autoCollapseTimerJob?.cancel()
                } else if (currentDisplayMode == CapsuleDisplayMode.TEMPORARY_NOTIFICATION) {
                    val nextTop = orderedActivitiesLocked().firstOrNull()
                    currentDisplayMode = if (nextTop != null) {
                        CapsuleDisplayMode.MINIMIZED
                    } else {
                        CapsuleDisplayMode.HIDDEN
                    }
                }
                recomputeAndPublishLocked()
            }
            scheduleNextExpirationLocked()
        }
    }
}
