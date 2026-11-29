package com.titoodev.nexuscapsule.services

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil3.compose.AsyncImage
import com.titoodev.nexuscapsule.MainActivity
import com.titoodev.nexuscapsule.NexusCapsuleApp
import com.titoodev.nexuscapsule.R
import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.core.di.AppContainer
import com.titoodev.nexuscapsule.core.overlay.OverlayGeometryCalculator
import com.titoodev.nexuscapsule.core.overlay.OverlayWindowBounds
import com.titoodev.nexuscapsule.data.media.AndroidMediaSessionMonitor
import com.titoodev.nexuscapsule.data.media.MediaArtworkStore
import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleUiState
import com.titoodev.nexuscapsule.domain.model.GestureType
import com.titoodev.nexuscapsule.ui.theme.NexusCapsuleTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class CapsuleOverlayService : LifecycleService(), SavedStateRegistryOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var appContainer: AppContainer
    private lateinit var windowManager: WindowManager
    private lateinit var displayManager: DisplayManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var batteryManager: BatteryManager

    private var overlayView: ComposeView? = null
    private var windowLayoutParams: WindowManager.LayoutParams? = null
    private var isWindowAttached = false

    private val preferencesFlow = MutableStateFlow(CapsulePreferences())
    private val deviceProfileFlow = MutableStateFlow<DeviceProfile?>(null)
    private val screenInteractiveFlow = MutableStateFlow(true)
    private val isLockedFlow = MutableStateFlow(false)
    private val batterySnapshotFlow = MutableStateFlow(BatterySnapshot(percent = 100, isCharging = false))

    private var windowShrinkJob: Job? = null
    private var autoCollapseJob: Job? = null
    private var currentWindowMode: CapsuleDisplayMode = CapsuleDisplayMode.HIDDEN

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            refreshDeviceProfile()
        }
    }

    private val systemStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractiveFlow.value = false
                    isLockedFlow.value = keyguardManager.isKeyguardLocked
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenInteractiveFlow.value = true
                    isLockedFlow.value = keyguardManager.isKeyguardLocked
                    refreshBatterySnapshot()
                }
                Intent.ACTION_USER_PRESENT -> {
                    screenInteractiveFlow.value = true
                    isLockedFlow.value = false
                    refreshBatterySnapshot()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)

        appContainer = (application as NexusCapsuleApp).appContainer
        appContainer.capsuleStateManager.start()
        appContainer.mediaSessionMonitor.start()

        windowManager = getSystemService(WindowManager::class.java)
        displayManager = getSystemService(DisplayManager::class.java)
        keyguardManager = getSystemService(KeyguardManager::class.java)
        batteryManager = getSystemService(BatteryManager::class.java)

        createNotificationChannel()
        isLockedFlow.value = keyguardManager.isKeyguardLocked
        refreshBatterySnapshot()
        refreshDeviceProfile()

        displayManager.registerDisplayListener(displayListener, null)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(systemStateReceiver, filter)

        observePreferencesAndEngineState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        if (intent?.action == ACTION_PAUSE_OVERLAY) {
            lifecycleScope.launch {
                appContainer.preferencesRepository.setCapsuleEnabled(false)
                stopSelf()
            }
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            appContainer.overlayController.updateStatus {
                it.copy(
                    isServiceRunning = false,
                    isOverlayAttached = false,
                    lastErrorMessage = "Permiso SYSTEM_ALERT_WINDOW requerido."
                )
            }
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildForegroundNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)

        ensureOverlayAttached()
        appContainer.mediaSessionMonitor.refreshSessions()

        if (intent?.action == ACTION_PREVIEW_ON_SCREEN) {
            appContainer.capsuleStateManager.requestDisplayMode(CapsuleDisplayMode.EXPANDED)
            scheduleAutoCollapse()
        }

        appContainer.overlayController.updateStatus {
            it.copy(
                isServiceRunning = true,
                isOverlayAttached = isWindowAttached,
                lastErrorMessage = null
            )
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshDeviceProfile()
    }

    override fun onDestroy() {
        windowShrinkJob?.cancel()
        autoCollapseJob?.cancel()
        runCatching { displayManager.unregisterDisplayListener(displayListener) }
        runCatching { unregisterReceiver(systemStateReceiver) }
        detachOverlay()
        appContainer.overlayController.updateStatus {
            it.copy(
                isServiceRunning = false,
                isOverlayAttached = false,
                currentDisplayMode = CapsuleDisplayMode.HIDDEN
            )
        }
        super.onDestroy()
    }

    private fun observePreferencesAndEngineState() {
        lifecycleScope.launch {
            val initial = appContainer.preferencesRepository.preferences.first()
            preferencesFlow.value = initial
            if (!initial.capsuleEnabled) {
                stopSelf()
                return@launch
            }
            appContainer.preferencesRepository.preferences.collect { prefs ->
                preferencesFlow.value = prefs
                if (!prefs.capsuleEnabled) {
                    stopSelf()
                }
            }
        }

        lifecycleScope.launch {
            combine(
                preferencesFlow,
                deviceProfileFlow,
                appContainer.capsuleStateManager.uiState,
                screenInteractiveFlow,
                isLockedFlow
            ) { prefs, profile, engineState, isInteractive, isLocked ->
                val resolvedMode = resolveEffectiveDisplayMode(
                    prefs = prefs,
                    profile = profile,
                    engineMode = engineState.displayMode,
                    isInteractive = isInteractive,
                    isLocked = isLocked
                )
                Triple(prefs, profile, resolvedMode)
            }.collect { (prefs, profile, effectiveMode) ->
                if (profile != null && isWindowAttached) {
                    syncWindowBoundsForMode(
                        profile = profile,
                        prefs = prefs,
                        targetMode = effectiveMode
                    )
                }
                if (effectiveMode == CapsuleDisplayMode.EXPANDED) {
                    scheduleAutoCollapse()
                }
                appContainer.overlayController.updateStatus {
                    it.copy(currentDisplayMode = effectiveMode)
                }
            }
        }
    }

    private fun resolveEffectiveDisplayMode(
        prefs: CapsulePreferences,
        profile: DeviceProfile?,
        engineMode: CapsuleDisplayMode,
        isInteractive: Boolean,
        isLocked: Boolean
    ): CapsuleDisplayMode {
        if (!prefs.capsuleEnabled || !isInteractive) return CapsuleDisplayMode.HIDDEN
        if (isLocked && !prefs.behavior.showOnLockScreen) return CapsuleDisplayMode.HIDDEN
        if (profile != null) {
            if (profile.orientation.isLandscape && prefs.behavior.hideInLandscape) {
                return CapsuleDisplayMode.HIDDEN
            }
            if (profile.isFullscreen && prefs.behavior.hideInFullscreen) {
                return CapsuleDisplayMode.HIDDEN
            }
        }
        return engineMode
    }

    private fun ensureOverlayAttached() {
        if (isWindowAttached) return
        val profile = deviceProfileFlow.value ?: appContainer.deviceProfileDetector.detectCurrentProfile(this)
            .also { deviceProfileFlow.value = it }
        val prefs = preferencesFlow.value
        val engineState = appContainer.capsuleStateManager.uiState.value
        val initialMode = resolveEffectiveDisplayMode(
            prefs = prefs,
            profile = profile,
            engineMode = engineState.displayMode,
            isInteractive = screenInteractiveFlow.value,
            isLocked = isLockedFlow.value
        )

        val initialBounds = OverlayGeometryCalculator.calculateWindowBounds(
            profile = profile,
            appearance = prefs.appearance,
            targetMode = initialMode
        )

        val params = createLayoutParams(initialBounds)
        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@CapsuleOverlayService)
            setViewTreeSavedStateRegistryOwner(this@CapsuleOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setOnApplyWindowInsetsListener { view, insets ->
                refreshDeviceProfile()
                view.onApplyWindowInsets(insets)
            }
            setContent {
                val livePrefs by preferencesFlow.collectAsStateWithLifecycle()
                val liveProfile by deviceProfileFlow.collectAsStateWithLifecycle()
                val liveEngineState by appContainer.capsuleStateManager.uiState.collectAsStateWithLifecycle()
                val liveInteractive by screenInteractiveFlow.collectAsStateWithLifecycle()
                val liveLocked by isLockedFlow.collectAsStateWithLifecycle()
                val battery by batterySnapshotFlow.collectAsStateWithLifecycle()

                val effectiveMode = resolveEffectiveDisplayMode(
                    prefs = livePrefs,
                    profile = liveProfile,
                    engineMode = liveEngineState.displayMode,
                    isInteractive = liveInteractive,
                    isLocked = liveLocked
                )

                NexusCapsuleTheme(
                    themeMode = livePrefs.colors.themeMode,
                    colorSource = livePrefs.colors.colorSource,
                    customAccentArgb = livePrefs.colors.customAccentArgb
                ) {
                    FloatingCapsuleOverlayContent(
                        preferences = livePrefs,
                        deviceProfile = liveProfile,
                        engineState = liveEngineState,
                        displayMode = effectiveMode,
                        battery = battery,
                        onGesture = { gestureType ->
                            appContainer.capsuleEventBus.tryEmit(CapsuleEvent.GestureTriggered(gestureType))
                        },
                        onToggleExpand = {
                            val next = if (effectiveMode == CapsuleDisplayMode.EXPANDED) {
                                CapsuleDisplayMode.COMPACT
                            } else {
                                CapsuleDisplayMode.EXPANDED
                            }
                            appContainer.capsuleStateManager.requestDisplayMode(next)
                            if (next == CapsuleDisplayMode.EXPANDED) {
                                scheduleAutoCollapse()
                            } else {
                                autoCollapseJob?.cancel()
                            }
                        },
                        onSelectPrevious = {
                            appContainer.capsuleStateManager.selectPreviousActivity()
                            scheduleAutoCollapse()
                        },
                        onSelectNext = {
                            appContainer.capsuleStateManager.selectNextActivity()
                            scheduleAutoCollapse()
                        },
                        onDismissCurrent = { activityId ->
                            appContainer.capsuleStateManager.dismissActivity(activityId)
                        },
                        onMediaPlayPause = { pkg ->
                            appContainer.mediaSessionMonitor.togglePlayPause(pkg)
                            scheduleAutoCollapse()
                        },
                        onMediaNext = { pkg ->
                            appContainer.mediaSessionMonitor.skipToNext(pkg)
                            scheduleAutoCollapse()
                        },
                        onMediaPrevious = { pkg ->
                            appContainer.mediaSessionMonitor.skipToPrevious(pkg)
                            scheduleAutoCollapse()
                        },
                        onMediaSeek = { pkg, posMs ->
                            appContainer.mediaSessionMonitor.seekTo(posMs, pkg)
                            scheduleAutoCollapse()
                        },
                        onMediaVolumeChange = { pkg, percent ->
                            appContainer.mediaSessionMonitor.setVolumePercent(percent, pkg)
                            scheduleAutoCollapse()
                        },
                        onOpenSourceApp = { pkg ->
                            val launch = packageManager.getLaunchIntentForPackage(pkg)
                                ?: Intent(this@CapsuleOverlayService, MainActivity::class.java)
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            runCatching { startActivity(launch) }
                            appContainer.capsuleStateManager.requestDisplayMode(CapsuleDisplayMode.COMPACT)
                        },
                        onMinimize = {
                            autoCollapseJob?.cancel()
                            appContainer.capsuleStateManager.requestDisplayMode(CapsuleDisplayMode.MINIMIZED)
                        },
                        onOpenApp = {
                            val launchIntent = Intent(this@CapsuleOverlayService, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            startActivity(launchIntent)
                            val fallbackMode = if (liveEngineState.activeActivity != null ||
                                livePrefs.behavior.alwaysVisibleWhenIdle
                            ) {
                                CapsuleDisplayMode.COMPACT
                            } else {
                                CapsuleDisplayMode.HIDDEN
                            }
                            appContainer.capsuleStateManager.requestDisplayMode(fallbackMode)
                        }
                    )
                }
            }
        }

        runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
            windowLayoutParams = params
            isWindowAttached = true
            currentWindowMode = initialMode
            if (initialMode == CapsuleDisplayMode.HIDDEN) {
                composeView.visibility = View.GONE
            }
        }.onFailure { error ->
            appContainer.overlayController.updateStatus {
                it.copy(
                    isOverlayAttached = false,
                    lastErrorMessage = error.localizedMessage ?: "Error al adjuntar ventana overlay."
                )
            }
        }
    }

    private fun detachOverlay() {
        val view = overlayView ?: return
        if (isWindowAttached) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
        overlayView = null
        windowLayoutParams = null
        isWindowAttached = false
    }

    private fun createLayoutParams(bounds: OverlayWindowBounds): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            bounds.widthPx.coerceAtLeast(1),
            bounds.heightPx.coerceAtLeast(1),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = bounds.xPx
            y = bounds.yPx
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    private fun syncWindowBoundsForMode(
        profile: DeviceProfile,
        prefs: CapsulePreferences,
        targetMode: CapsuleDisplayMode
    ) {
        val view = overlayView ?: return
        val params = windowLayoutParams ?: return
        val targetBounds = OverlayGeometryCalculator.calculateWindowBounds(
            profile = profile,
            appearance = prefs.appearance,
            targetMode = targetMode
        )

        windowShrinkJob?.cancel()

        val previousRank = modeSizeRank(currentWindowMode)
        val targetRank = modeSizeRank(targetMode)

        if (targetMode == CapsuleDisplayMode.HIDDEN) {
            val animDelay = prefs.animations.resolve().durationMs.toLong()
            windowShrinkJob = lifecycleScope.launch {
                delay(animDelay)
                applyLayoutBounds(view, params, targetBounds, visible = false)
                currentWindowMode = CapsuleDisplayMode.HIDDEN
            }
            return
        }

        if (view.visibility != View.VISIBLE) {
            view.visibility = View.VISIBLE
        }

        if (targetRank >= previousRank) {
            applyLayoutBounds(view, params, targetBounds, visible = true)
            currentWindowMode = targetMode
        } else {
            val animDelay = prefs.animations.resolve().durationMs.toLong() + 30L
            windowShrinkJob = lifecycleScope.launch {
                delay(animDelay)
                applyLayoutBounds(view, params, targetBounds, visible = true)
                currentWindowMode = targetMode
            }
        }
    }

    private fun applyLayoutBounds(
        view: ComposeView,
        params: WindowManager.LayoutParams,
        bounds: OverlayWindowBounds,
        visible: Boolean
    ) {
        if (!isWindowAttached) return
        if (!visible) {
            view.visibility = View.GONE
            params.width = 0
            params.height = 0
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            view.visibility = View.VISIBLE
            params.width = bounds.widthPx.coerceAtLeast(1)
            params.height = bounds.heightPx.coerceAtLeast(1)
            params.x = bounds.xPx
            params.y = bounds.yPx
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        }
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun modeSizeRank(mode: CapsuleDisplayMode): Int = when (mode) {
        CapsuleDisplayMode.HIDDEN -> 0
        CapsuleDisplayMode.MINIMIZED -> 1
        CapsuleDisplayMode.COMPACT -> 2
        CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> 3
        CapsuleDisplayMode.EXPANDED -> 4
    }

    private fun scheduleAutoCollapse() {
        autoCollapseJob?.cancel()
        val collapseDelayMs = preferencesFlow.value.behavior.autoCollapseDelayMs.coerceAtLeast(3_000L)
        autoCollapseJob = lifecycleScope.launch {
            delay(collapseDelayMs)
            val engineState = appContainer.capsuleStateManager.uiState.value
            if (engineState.displayMode == CapsuleDisplayMode.EXPANDED) {
                val target = if (engineState.activeActivity != null ||
                    preferencesFlow.value.behavior.alwaysVisibleWhenIdle
                ) {
                    CapsuleDisplayMode.COMPACT
                } else {
                    CapsuleDisplayMode.HIDDEN
                }
                appContainer.capsuleStateManager.requestDisplayMode(target)
            }
        }
    }

    private fun refreshDeviceProfile() {
        val profile = appContainer.deviceProfileDetector.detectCurrentProfile(this)
        deviceProfileFlow.value = profile
    }

    private fun refreshBatterySnapshot() {
        val level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 } ?: 100
        val charging = batteryManager.isCharging
        batterySnapshotFlow.value = BatterySnapshot(percent = level, isCharging = charging)
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Nexus Capsule Overlay",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantiene activa la cápsula flotante sobre otras aplicaciones"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, CapsuleOverlayService::class.java).apply { action = ACTION_PAUSE_OVERLAY },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Nexus Capsule activa")
            .setContentText("Superposición calibrada alrededor de la cámara frontal")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Pausar", pauseIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "nexus_capsule_overlay_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_PAUSE_OVERLAY = "com.titoodev.nexuscapsule.action.PAUSE_OVERLAY"
        const val ACTION_PREVIEW_ON_SCREEN = "com.titoodev.nexuscapsule.action.PREVIEW_ON_SCREEN"
    }
}

data class BatterySnapshot(
    val percent: Int,
    val isCharging: Boolean
)

@Composable
private fun FloatingCapsuleOverlayContent(
    preferences: CapsulePreferences,
    deviceProfile: DeviceProfile?,
    engineState: CapsuleUiState,
    displayMode: CapsuleDisplayMode,
    battery: BatterySnapshot,
    onGesture: (GestureType) -> Unit,
    onToggleExpand: () -> Unit,
    onSelectPrevious: () -> Unit,
    onSelectNext: () -> Unit,
    onDismissCurrent: (String) -> Unit,
    onMediaPlayPause: (String) -> Unit,
    onMediaNext: (String) -> Unit,
    onMediaPrevious: (String) -> Unit,
    onMediaSeek: (String, Long) -> Unit,
    onMediaVolumeChange: (String, Int) -> Unit,
    onOpenSourceApp: (String) -> Unit,
    onMinimize: () -> Unit,
    onOpenApp: () -> Unit
) {
    if (displayMode == CapsuleDisplayMode.HIDDEN) return

    val appearance = preferences.appearance
    val animConfig = preferences.animations.resolve()
    val springDp = spring<Dp>(
        dampingRatio = animConfig.dampingRatio,
        stiffness = animConfig.stiffness
    )
    val springFloat = spring<Float>(
        dampingRatio = animConfig.dampingRatio,
        stiffness = animConfig.stiffness
    )

    val bounds = remember(deviceProfile, appearance, displayMode) {
        deviceProfile?.let {
            OverlayGeometryCalculator.calculateWindowBounds(it, appearance, displayMode)
        }
    }

    val targetWidth = (bounds?.capsuleWidthDp ?: appearance.widthDp).dp
    val targetHeight = (bounds?.capsuleHeightDp ?: appearance.heightDp).dp
    val targetCorner = (bounds?.cornerRadiusDp ?: appearance.cornerRadiusDp).dp

    val animatedWidth by animateDpAsState(targetWidth, springDp, label = "overlayW")
    val animatedHeight by animateDpAsState(targetHeight, springDp, label = "overlayH")
    val animatedCorner by animateDpAsState(targetCorner, springDp, label = "overlayCorner")
    val animatedAlpha by animateFloatAsState(appearance.alpha, springFloat, label = "overlayAlpha")

    // The floating capsule container MUST ALWAYS be Pure Black (#000000) for camera integration
    val bgTarget = Color(0xFF000000)
    val fgTarget = Color(0xFFFFFFFF)
    val accentTarget = if (preferences.colors.customAccentArgb != 0xFFFFFFFFL) {
        Color(preferences.colors.customAccentArgb)
    } else {
        Color(0xFFFFFFFF)
    }

    val bgColor by animateColorAsState(bgTarget, tween(animConfig.durationMs), label = "overlayBg")
    val fgColor by animateColorAsState(fgTarget, tween(animConfig.durationMs), label = "overlayFg")
    val accentColor by animateColorAsState(accentTarget, tween(animConfig.durationMs), label = "overlayAccent")

    val shape = RoundedCornerShape(animatedCorner)
    val timeText = remember(displayMode, battery.percent, engineState.activeActivity?.id) {
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    val activeActivity = engineState.activeActivity

    val cutoutWidthDp = deviceProfile?.cutoutGeometry?.widthDp ?: 26f
    val cameraMarginDp = appearance.cameraMarginDp.coerceAtLeast(6f)
    val wings = remember(targetWidth, cutoutWidthDp, cameraMarginDp) {
        OverlayGeometryCalculator.calculateCompactWings(
            capsuleWidthDp = targetWidth.value,
            cutoutWidthDp = cutoutWidthDp,
            cameraMarginDp = cameraMarginDp
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(animatedWidth)
                .height(animatedHeight)
                .alpha(animatedAlpha)
                .clip(shape)
                .background(bgColor)
                .pointerInput(displayMode) {
                    detectTapGestures(
                        onTap = { onToggleExpand() },
                        onDoubleTap = { onGesture(GestureType.DOUBLE_TAP) },
                        onLongPress = { onGesture(GestureType.LONG_PRESS) }
                    )
                }
                .pointerInput(displayMode) {
                    var totalX = 0f
                    var totalY = 0f
                    detectDragGestures(
                        onDragStart = { totalX = 0f; totalY = 0f },
                        onDragEnd = {
                            val threshold = 28f * preferences.behavior.gestureSensitivity
                            if (kotlin.math.abs(totalX) > kotlin.math.abs(totalY)) {
                                if (totalX > threshold) onGesture(GestureType.SWIPE_RIGHT)
                                else if (totalX < -threshold) onGesture(GestureType.SWIPE_LEFT)
                            } else {
                                if (totalY > threshold) onGesture(GestureType.SWIPE_DOWN)
                                else if (totalY < -threshold) onGesture(GestureType.SWIPE_UP)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalX += dragAmount.x
                            totalY += dragAmount.y
                        }
                    )
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = Pair(displayMode, activeActivity),
                transitionSpec = {
                    fadeIn(tween(animConfig.durationMs / 2)) togetherWith
                        fadeOut(tween(animConfig.durationMs / 2))
                },
                label = "overlayContent"
            ) { (mode, activity) ->
                when (mode) {
                    CapsuleDisplayMode.HIDDEN -> Unit
                    CapsuleDisplayMode.MINIMIZED -> {
                        CompactCutoutClearanceRow(
                            leftWingWidthDp = wings.leftWingWidthDp,
                            clearanceWidthDp = wings.clearanceWidthDp,
                            rightWingWidthDp = wings.rightWingWidthDp,
                            leftContent = {
                                if (activity is CapsuleActivity.MediaActivity) {
                                    MediaArtworkThumb(
                                        activity = activity,
                                        accentColor = accentColor,
                                        size = 20.dp,
                                        cornerRadius = 5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = activityIcon(activity),
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            rightContent = {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        )
                    }
                    CapsuleDisplayMode.COMPACT,
                    CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> {
                        if (activity is CapsuleActivity.MediaActivity) {
                            // Section 3 strict compliance: Artwork on Left wing, Play/Pause icon on Right wing, Center is pure black camera clearance
                            CompactCutoutClearanceRow(
                                leftWingWidthDp = wings.leftWingWidthDp,
                                clearanceWidthDp = wings.clearanceWidthDp,
                                rightWingWidthDp = wings.rightWingWidthDp,
                                leftContent = {
                                    MediaArtworkThumb(
                                        activity = activity,
                                        accentColor = accentColor,
                                        size = (appearance.iconSizeDp * 1.1f).coerceIn(20f, 26f).dp,
                                        cornerRadius = 6.dp
                                    )
                                },
                                rightContent = {
                                    if (animConfig.enableMediaWaveAnimation && activity.isPlaying) {
                                        OverlayAudioWaveIndicator(color = accentColor)
                                    } else {
                                        Icon(
                                            imageVector = if (activity.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            )
                        } else if (activity != null) {
                            CompactCutoutClearanceRow(
                                leftWingWidthDp = wings.leftWingWidthDp,
                                clearanceWidthDp = wings.clearanceWidthDp,
                                rightWingWidthDp = wings.rightWingWidthDp,
                                leftContent = {
                                    Icon(
                                        imageVector = activityIcon(activity),
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                rightContent = {
                                    CompactActivityRightTrailing(
                                        activity = activity,
                                        accentColor = accentColor,
                                        showIndexBadge = engineState.hasMultipleActivities,
                                        badgeText = "${engineState.activeIndex + 1}/${engineState.totalActivities}"
                                    )
                                }
                            )
                        } else {
                            // Idle State
                            CompactCutoutClearanceRow(
                                leftWingWidthDp = wings.leftWingWidthDp,
                                clearanceWidthDp = wings.clearanceWidthDp,
                                rightWingWidthDp = wings.rightWingWidthDp,
                                leftContent = {
                                    Text(
                                        text = timeText,
                                        color = fgColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                },
                                rightContent = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (battery.isCharging) {
                                                Icons.Rounded.BatteryChargingFull
                                            } else {
                                                Icons.Rounded.BatteryStd
                                            },
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${battery.percent}%",
                                            color = fgColor.copy(alpha = 0.85f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            )
                        }
                    }
                    CapsuleDisplayMode.EXPANDED -> {
                        if (activity is CapsuleActivity.MediaActivity) {
                            ExpandedMediaCard(
                                activity = activity,
                                engineState = engineState,
                                fgColor = fgColor,
                                accentColor = accentColor,
                                animateWaves = animConfig.enableMediaWaveAnimation && activity.isPlaying,
                                onPlayPause = { onMediaPlayPause(activity.packageName) },
                                onNext = { onMediaNext(activity.packageName) },
                                onPrevious = { onMediaPrevious(activity.packageName) },
                                onSeek = { pos -> onMediaSeek(activity.packageName, pos) },
                                onVolumeChange = { pct -> onMediaVolumeChange(activity.packageName, pct) },
                                onOpenSourceApp = { onOpenSourceApp(activity.packageName) },
                                onSelectPrevious = onSelectPrevious,
                                onSelectNext = onSelectNext,
                                onMinimize = onMinimize,
                                onDismissCurrent = onDismissCurrent
                            )
                        } else {
                            ExpandedActivityCard(
                                activity = activity,
                                engineState = engineState,
                                deviceProfile = deviceProfile,
                                timeText = timeText,
                                battery = battery,
                                fgColor = fgColor,
                                accentColor = accentColor,
                                onSelectPrevious = onSelectPrevious,
                                onSelectNext = onSelectNext,
                                onDismissCurrent = onDismissCurrent,
                                onMinimize = onMinimize,
                                onOpenApp = onOpenApp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Three-part compact layout preventing UI content from being cut off by the hardware camera punch hole.
 */
@Composable
private fun CompactCutoutClearanceRow(
    leftWingWidthDp: Float,
    clearanceWidthDp: Float,
    rightWingWidthDp: Float,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.width(leftWingWidthDp.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            leftContent()
        }

        // Pure Black Cutout Clearance Area (Camera hole sits directly above this space)
        Spacer(modifier = Modifier.width(clearanceWidthDp.dp))

        Box(
            modifier = Modifier.width(rightWingWidthDp.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            rightContent()
        }
    }
}

@Composable
private fun CompactActivityRightTrailing(
    activity: CapsuleActivity,
    accentColor: Color,
    showIndexBadge: Boolean,
    badgeText: String
) {
    if (showIndexBadge) {
        Text(
            text = badgeText,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    } else {
        when (activity) {
            is CapsuleActivity.CallActivity -> {
                Text(
                    text = "${activity.durationSeconds}s",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            is CapsuleActivity.DownloadActivity -> {
                Text(
                    text = "${activity.progressPercent}%",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            is CapsuleActivity.TimerActivity -> {
                val sec = (activity.remainingMs / 1000).coerceAtLeast(0)
                Text(
                    text = "${sec}s",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            is CapsuleActivity.NotificationActivity -> {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            is CapsuleActivity.SystemControlActivity -> {
                Text(
                    text = "${activity.percent}%",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            is CapsuleActivity.BatteryActivity -> {
                Text(
                    text = "${activity.levelPercent}%",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun ExpandedMediaCard(
    activity: CapsuleActivity.MediaActivity,
    engineState: CapsuleUiState,
    fgColor: Color,
    accentColor: Color,
    animateWaves: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenSourceApp: () -> Unit,
    onSelectPrevious: () -> Unit,
    onSelectNext: () -> Unit,
    onMinimize: () -> Unit,
    onDismissCurrent: (String) -> Unit
) {
    var livePositionMs by remember(activity.id, activity.positionMs, activity.isPlaying) {
        mutableLongStateOf(activity.positionMs)
    }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableStateOf(activity.progressFraction) }

    LaunchedEffect(activity.id, activity.positionMs, activity.isPlaying, activity.lastPositionUpdateElapsedMs) {
        if (!activity.isPlaying) {
            livePositionMs = activity.positionMs
            return@LaunchedEffect
        }
        while (true) {
            livePositionMs = AndroidMediaSessionMonitor.computeInterpolatedPositionMs(
                basePositionMs = activity.positionMs,
                durationMs = activity.durationMs,
                isPlaying = activity.isPlaying,
                playbackSpeed = activity.playbackSpeed,
                lastUpdateElapsedMs = activity.lastPositionUpdateElapsedMs,
                nowElapsedMs = SystemClock.elapsedRealtime()
            )
            delay(1_000L)
        }
    }

    val currentProgress = if (isScrubbing) {
        scrubFraction
    } else if (activity.durationMs > 0L) {
        (livePositionMs.toFloat() / activity.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 14.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Row: Artwork + Song/Artist Info + Minimize & Close controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenSourceApp() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MediaArtworkThumb(
                    activity = activity,
                    accentColor = accentColor,
                    size = 42.dp,
                    cornerRadius = 10.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activity.title,
                        color = fgColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activity.artist} • ${activity.appName}",
                        color = fgColor.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (animateWaves) {
                    OverlayAudioWaveIndicator(color = accentColor)
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = "Minimizar",
                        tint = fgColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onDismissCurrent(activity.id) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Descartar",
                        tint = fgColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Progress Bar & Duration Labels
        Column(modifier = Modifier.fillMaxWidth()) {
            if (activity.durationMs > 0L) {
                Slider(
                    value = currentProgress,
                    onValueChange = { fraction ->
                        if (activity.canSeek) {
                            isScrubbing = true
                            scrubFraction = fraction
                        }
                    },
                    onValueChangeFinished = {
                        if (activity.canSeek) {
                            val targetMs = (scrubFraction * activity.durationMs).toLong()
                            onSeek(targetMs)
                            livePositionMs = targetMs
                            isScrubbing = false
                        }
                    },
                    enabled = activity.canSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = fgColor.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val displayedMs = if (isScrubbing) {
                        (scrubFraction * activity.durationMs).toLong()
                    } else {
                        livePositionMs
                    }
                    Text(
                        text = AndroidMediaSessionMonitor.formatDurationMs(displayedMs),
                        color = fgColor.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = AndroidMediaSessionMonitor.formatDurationMs(activity.durationMs),
                        color = fgColor.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // Playback Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (engineState.hasMultipleActivities) {
                IconButton(onClick = onSelectPrevious, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Anterior actividad",
                        tint = fgColor.copy(alpha = 0.8f)
                    )
                }
            } else if (activity.canControlVolume) {
                IconButton(
                    onClick = { onVolumeChange((activity.volumePercent - 10).coerceAtLeast(0)) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = "Bajar volumen",
                        tint = fgColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = activity.canSkipPrevious,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        contentDescription = "Canción anterior",
                        tint = if (activity.canSkipPrevious) fgColor else fgColor.copy(alpha = 0.35f)
                    )
                }
                Surface(
                    color = accentColor,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onPlayPause() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (activity.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (activity.isPlaying) "Pausar" else "Reproducir",
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    enabled = activity.canSkipNext,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente canción",
                        tint = if (activity.canSkipNext) fgColor else fgColor.copy(alpha = 0.35f)
                    )
                }
            }

            if (engineState.hasMultipleActivities) {
                IconButton(onClick = onSelectNext, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Siguiente actividad",
                        tint = fgColor.copy(alpha = 0.8f)
                    )
                }
            } else if (activity.canControlVolume) {
                IconButton(
                    onClick = { onVolumeChange((activity.volumePercent + 10).coerceAtMost(100)) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Subir volumen",
                        tint = fgColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaArtworkThumb(
    activity: CapsuleActivity.MediaActivity,
    accentColor: Color,
    size: Dp,
    cornerRadius: Dp = 8.dp
) {
    val cachedBitmap = remember(activity.artworkKey) {
        MediaArtworkStore.get(activity.artworkKey)
    }
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        color = accentColor.copy(alpha = 0.22f),
        shape = shape,
        modifier = Modifier.size(size)
    ) {
        when {
            cachedBitmap != null -> {
                Image(
                    bitmap = cachedBitmap.asImageBitmap(),
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !activity.artworkUri.isNullOrBlank() -> {
                AsyncImage(
                    model = activity.artworkUri,
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(size * 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayAudioWaveIndicator(color: Color) {
    val transition = rememberInfiniteTransition(label = "overlayWaves")
    val b1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(300), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp)
    ) {
        listOf(b1, b2, b3).forEach { level ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((13f * level).dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ExpandedActivityCard(
    activity: CapsuleActivity?,
    engineState: CapsuleUiState,
    deviceProfile: DeviceProfile?,
    timeText: String,
    battery: BatterySnapshot,
    fgColor: Color,
    accentColor: Color,
    onSelectPrevious: () -> Unit,
    onSelectNext: () -> Unit,
    onDismissCurrent: (String) -> Unit,
    onMinimize: () -> Unit,
    onOpenApp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 14.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = accentColor.copy(alpha = 0.2f),
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = activityIcon(activity),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = activity?.let(::activityPrimaryTitle) ?: "Nexus Capsule",
                        color = fgColor,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activity?.let(::activitySecondarySubtitle)
                            ?: "${deviceProfile?.pixelModel?.displayName ?: "Pixel"} • $timeText",
                        color = fgColor.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (activity != null) {
                IconButton(
                    onClick = { onDismissCurrent(activity.id) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Descartar",
                        tint = fgColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Surface(
                    color = accentColor.copy(alpha = 0.18f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "${battery.percent}%",
                        color = accentColor,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (activity is CapsuleActivity.DownloadActivity) {
            LinearProgressIndicator(
                progress = { (activity.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = fgColor.copy(alpha = 0.16f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (engineState.hasMultipleActivities) {
                IconButton(onClick = onSelectPrevious, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Anterior actividad",
                        tint = fgColor
                    )
                }
                Text(
                    text = "${engineState.activeIndex + 1}/${engineState.totalActivities}",
                    color = accentColor,
                    style = MaterialTheme.typography.labelLarge
                )
                IconButton(onClick = onSelectNext, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Siguiente actividad",
                        tint = fgColor
                    )
                }
            }
            FilledTonalButton(
                onClick = onMinimize,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    Icons.Rounded.CloseFullscreen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Minimizar", maxLines = 1)
            }
            FilledTonalButton(
                onClick = onOpenApp,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("App", maxLines = 1)
            }
        }
    }
}

private fun activityIcon(activity: CapsuleActivity?): ImageVector = when (activity) {
    is CapsuleActivity.CallActivity -> Icons.Rounded.Call
    is CapsuleActivity.MediaActivity -> Icons.Rounded.MusicNote
    is CapsuleActivity.NotificationActivity -> Icons.Rounded.NotificationsActive
    is CapsuleActivity.DownloadActivity -> Icons.Rounded.Download
    is CapsuleActivity.TimerActivity -> Icons.Rounded.Timer
    is CapsuleActivity.SystemControlActivity -> Icons.Rounded.Tune
    is CapsuleActivity.BatteryActivity -> if (activity.isCharging) {
        Icons.Rounded.BatteryChargingFull
    } else {
        Icons.Rounded.BatteryStd
    }
    null -> Icons.Rounded.AutoAwesome
}

private fun activityPrimaryTitle(activity: CapsuleActivity): String = when (activity) {
    is CapsuleActivity.CallActivity -> activity.callerName
    is CapsuleActivity.MediaActivity -> activity.title
    is CapsuleActivity.NotificationActivity -> activity.title.ifBlank { activity.appName }
    is CapsuleActivity.DownloadActivity -> activity.fileName
    is CapsuleActivity.TimerActivity -> activity.label
    is CapsuleActivity.SystemControlActivity -> activity.label
    is CapsuleActivity.BatteryActivity -> "${activity.levelPercent}%"
}

private fun activitySecondarySubtitle(activity: CapsuleActivity): String = when (activity) {
    is CapsuleActivity.CallActivity -> activity.statusLabel
    is CapsuleActivity.MediaActivity -> "${activity.artist} • ${activity.appName}"
    is CapsuleActivity.NotificationActivity -> activity.text.ifBlank { activity.appName }
    is CapsuleActivity.DownloadActivity -> "${activity.progressPercent}% • ${activity.appName}"
    is CapsuleActivity.TimerActivity -> "${activity.remainingMs / 1000}s restantes"
    is CapsuleActivity.SystemControlActivity -> "${activity.percent}%"
    is CapsuleActivity.BatteryActivity -> if (activity.isCharging) "Cargando" else "Batería"
}
