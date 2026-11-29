package com.titoodev.nexuscapsule.data.media

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import com.titoodev.nexuscapsule.domain.events.CapsuleEventBus
import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import com.titoodev.nexuscapsule.services.NexusNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaMonitorStatus(
    val hasNotificationAccess: Boolean = false,
    val activePackageCount: Int = 0,
    val activePlayerName: String? = null
)

interface MediaSessionMonitor {
    val status: StateFlow<MediaMonitorStatus>
    fun start()
    fun stop()
    fun onNotificationListenerStateChanged(connected: Boolean)
    fun refreshSessions()
    fun togglePlayPause(packageName: String? = null)
    fun skipToNext(packageName: String? = null)
    fun skipToPrevious(packageName: String? = null)
    fun seekTo(positionMs: Long, packageName: String? = null)
    fun setVolumePercent(percent: Int, packageName: String? = null)
}

class AndroidMediaSessionMonitor(
    context: Context,
    private val eventBus: CapsuleEventBus
) : MediaSessionMonitor {

    private val appContext = context.applicationContext
    private val mediaSessionManager = appContext.getSystemService(MediaSessionManager::class.java)
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listenerComponent = ComponentName(appContext, NexusNotificationListenerService::class.java)

    private val _status = MutableStateFlow(MediaMonitorStatus())
    override val status: StateFlow<MediaMonitorStatus> = _status.asStateFlow()

    private val lock = Any()
    private val trackedControllers = LinkedHashMap<String, TrackedSession>()
    private var isStarted = false
    private var isSessionListenerRegistered = false

    private data class TrackedSession(
        val controller: MediaController,
        val callback: MediaController.Callback,
        var lastTrackSignature: String = "",
        var wasPlaying: Boolean = false
    )

    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncControllers(controllers.orEmpty())
    }

    override fun start() {
        synchronized(lock) {
            if (isStarted) return
            isStarted = true
        }
        refreshSessions()
    }

    override fun stop() {
        synchronized(lock) {
            isStarted = false
            unregisterSessionsListenerLocked()
            clearTrackedControllersLocked()
        }
        _status.value = MediaMonitorStatus(hasNotificationAccess = hasNotificationListenerAccess())
    }

    override fun onNotificationListenerStateChanged(connected: Boolean) {
        if (!connected) {
            synchronized(lock) {
                unregisterSessionsListenerLocked()
                clearTrackedControllersLocked()
            }
            _status.value = MediaMonitorStatus(hasNotificationAccess = false)
        } else {
            refreshSessions()
        }
    }

    override fun refreshSessions() {
        val hasAccess = hasNotificationListenerAccess()
        if (!hasAccess) {
            synchronized(lock) {
                unregisterSessionsListenerLocked()
                clearTrackedControllersLocked()
            }
            _status.value = MediaMonitorStatus(hasNotificationAccess = false)
            return
        }

        runCatching {
            synchronized(lock) {
                if (!isSessionListenerRegistered) {
                    mediaSessionManager.addOnActiveSessionsChangedListener(
                        activeSessionsListener,
                        listenerComponent,
                        mainHandler
                    )
                    isSessionListenerRegistered = true
                }
            }
            val active = mediaSessionManager.getActiveSessions(listenerComponent)
            syncControllers(active)
        }.onFailure {
            _status.value = MediaMonitorStatus(hasNotificationAccess = false)
        }
    }

    override fun togglePlayPause(packageName: String?) {
        val controller = findTargetController(packageName) ?: return
        val state = controller.playbackState?.state
        val controls = controller.transportControls
        if (isPlaybackActiveState(state)) {
            controls.pause()
        } else {
            controls.play()
        }
    }

    override fun skipToNext(packageName: String?) {
        findTargetController(packageName)?.transportControls?.skipToNext()
    }

    override fun skipToPrevious(packageName: String?) {
        findTargetController(packageName)?.transportControls?.skipToPrevious()
    }

    override fun seekTo(positionMs: Long, packageName: String?) {
        val controller = findTargetController(packageName) ?: return
        controller.transportControls.seekTo(positionMs.coerceAtLeast(0L))
        publishSessionUpdate(controller)
    }

    override fun setVolumePercent(percent: Int, packageName: String?) {
        val clamped = percent.coerceIn(0, 100)
        val controller = findTargetController(packageName)
        val playbackInfo = controller?.playbackInfo
        if (controller != null &&
            playbackInfo != null &&
            playbackInfo.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE &&
            playbackInfo.volumeControl == android.media.VolumeProvider.VOLUME_CONTROL_ABSOLUTE &&
            playbackInfo.maxVolume > 0
        ) {
            val targetVol = ((clamped / 100f) * playbackInfo.maxVolume).toInt()
                .coerceIn(0, playbackInfo.maxVolume)
            controller.setVolumeTo(targetVol, 0)
        } else {
            val maxMusicVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maxMusicVol > 0) {
                val targetVol = ((clamped / 100f) * maxMusicVol).toInt().coerceIn(0, maxMusicVol)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            }
        }
        controller?.let { publishSessionUpdate(it) }
    }

    private fun hasNotificationListenerAccess(): Boolean {
        return appContext.packageName in NotificationManagerCompat.getEnabledListenerPackages(appContext)
    }

    private fun syncControllers(controllers: List<MediaController>) {
        val externalControllers = controllers.filter { it.packageName != appContext.packageName }
        val activePackages = externalControllers.map { it.packageName }.toSet()

        synchronized(lock) {
            val removedPackages = trackedControllers.keys.filter { it !in activePackages }
            removedPackages.forEach { pkg ->
                trackedControllers.remove(pkg)?.let { session ->
                    runCatching { session.controller.unregisterCallback(session.callback) }
                }
                eventBus.tryEmit(CapsuleEvent.MediaStopped(pkg))
            }

            externalControllers.forEach { controller ->
                val pkg = controller.packageName
                if (!trackedControllers.containsKey(pkg)) {
                    val callback = object : MediaController.Callback() {
                        override fun onPlaybackStateChanged(state: PlaybackState?) {
                            publishSessionUpdate(controller)
                        }

                        override fun onMetadataChanged(metadata: MediaMetadata?) {
                            publishSessionUpdate(controller)
                        }

                        override fun onAudioInfoChanged(info: MediaController.PlaybackInfo) {
                            publishSessionUpdate(controller)
                        }

                        override fun onSessionDestroyed() {
                            synchronized(lock) {
                                trackedControllers.remove(pkg)
                            }
                            eventBus.tryEmit(CapsuleEvent.MediaStopped(pkg))
                            updateMonitorStatusLocked()
                        }
                    }
                    trackedControllers[pkg] = TrackedSession(controller, callback)
                    controller.registerCallback(callback, mainHandler)
                }
                publishSessionUpdate(controller)
            }

            updateMonitorStatusLocked()
        }
    }

    private fun publishSessionUpdate(controller: MediaController) {
        val pkg = controller.packageName
        val playbackState = controller.playbackState
        val currentMetadata = controller.metadata
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE

        if (stateCode == PlaybackState.STATE_STOPPED || stateCode == PlaybackState.STATE_NONE) {
            if (currentMetadata == null) {
                eventBus.tryEmit(CapsuleEvent.MediaStopped(pkg))
                return
            }
        }

        if (currentMetadata == null) return

        val title = currentMetadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: currentMetadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return

        val artist = currentMetadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: currentMetadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: currentMetadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: resolveAppLabel(pkg)

        val album = currentMetadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val durationMs = currentMetadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val rawPosition = playbackState?.position?.coerceAtLeast(0L) ?: 0L
        val lastUpdateElapsed = playbackState?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime()
        val speed = playbackState?.playbackSpeed ?: 1f
        val isPlaying = isPlaybackActiveState(stateCode)

        val actions = playbackState?.actions ?: 0L
        val canSkipNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L
        val canSkipPrev = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L
        val canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L && durationMs > 0L

        val artworkKey = extractAndCacheArtworkKey(pkg, title, artist, currentMetadata)
        val artworkUri = currentMetadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: currentMetadata.getString(MediaMetadata.METADATA_KEY_ART_URI)

        val (canControlVolume, volumePercent) = resolveVolumeState(controller)

        val activity = CapsuleActivity.MediaActivity(
            id = "media:$pkg",
            timestampMs = System.currentTimeMillis(),
            packageName = pkg,
            appName = resolveAppLabel(pkg),
            title = title,
            artist = artist,
            album = album,
            isPlaying = isPlaying,
            positionMs = rawPosition,
            durationMs = durationMs,
            lastPositionUpdateElapsedMs = lastUpdateElapsed,
            playbackSpeed = speed,
            canSkipNext = canSkipNext,
            canSkipPrevious = canSkipPrev,
            canSeek = canSeek,
            canControlVolume = canControlVolume,
            volumePercent = volumePercent,
            artworkUri = artworkUri,
            artworkKey = artworkKey
        )

        val signature = "$title|$artist|$album"
        synchronized(lock) {
            val tracked = trackedControllers[pkg]
            val startedNow = isPlaying && tracked?.wasPlaying == false
            val trackChanged = tracked != null && tracked.lastTrackSignature != signature
            if (tracked != null) {
                tracked.lastTrackSignature = signature
                tracked.wasPlaying = isPlaying
            }

            when {
                startedNow -> eventBus.tryEmit(CapsuleEvent.MediaStarted(activity))
                !isPlaying -> {
                    eventBus.tryEmit(CapsuleEvent.MediaChanged(activity))
                    eventBus.tryEmit(CapsuleEvent.MediaPaused(pkg, rawPosition))
                }
                trackChanged -> eventBus.tryEmit(CapsuleEvent.MediaChanged(activity))
                else -> eventBus.tryEmit(CapsuleEvent.MediaChanged(activity))
            }
        }
    }

    private fun extractAndCacheArtworkKey(
        pkg: String,
        title: String,
        artist: String,
        metadata: MediaMetadata
    ): String? {
        val bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: return null
        val key = "$pkg:$title:$artist"
        return MediaArtworkStore.put(key, bitmap)
    }

    private fun resolveVolumeState(controller: MediaController): Pair<Boolean, Int> {
        val info = controller.playbackInfo
        if (info.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE) {
            val controllable = info.volumeControl != android.media.VolumeProvider.VOLUME_CONTROL_FIXED
            val pct = if (info.maxVolume > 0) {
                ((info.currentVolume.toFloat() / info.maxVolume) * 100f).toInt().coerceIn(0, 100)
            } else {
                50
            }
            return controllable to pct
        }

        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val pct = if (maxVol > 0) ((curVol.toFloat() / maxVol) * 100f).toInt().coerceIn(0, 100) else 50
        return true to pct
    }

    private fun findTargetController(packageName: String?): MediaController? {
        synchronized(lock) {
            if (!packageName.isNullOrBlank()) {
                trackedControllers[packageName]?.let { return it.controller }
            }
            return trackedControllers.values
                .firstOrNull { isPlaybackActiveState(it.controller.playbackState?.state) }
                ?.controller
                ?: trackedControllers.values.firstOrNull()?.controller
        }
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val pm = appContext.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        }.getOrElse { packageName.substringAfterLast('.') }
    }

    private fun unregisterSessionsListenerLocked() {
        if (isSessionListenerRegistered) {
            runCatching {
                mediaSessionManager.removeOnActiveSessionsChangedListener(activeSessionsListener)
            }
            isSessionListenerRegistered = false
        }
    }

    private fun clearTrackedControllersLocked() {
        trackedControllers.values.forEach { session ->
            runCatching { session.controller.unregisterCallback(session.callback) }
        }
        trackedControllers.clear()
    }

    private fun updateMonitorStatusLocked() {
        val activeSession = trackedControllers.values
            .firstOrNull { isPlaybackActiveState(it.controller.playbackState?.state) }
            ?: trackedControllers.values.firstOrNull()
        _status.value = MediaMonitorStatus(
            hasNotificationAccess = true,
            activePackageCount = trackedControllers.size,
            activePlayerName = activeSession?.controller?.packageName?.let(::resolveAppLabel)
        )
    }

    companion object {
        fun isPlaybackActiveState(state: Int?): Boolean {
            return state == PlaybackState.STATE_PLAYING ||
                state == PlaybackState.STATE_BUFFERING
        }

        fun computeInterpolatedPositionMs(
            basePositionMs: Long,
            durationMs: Long,
            isPlaying: Boolean,
            playbackSpeed: Float,
            lastUpdateElapsedMs: Long,
            nowElapsedMs: Long
        ): Long {
            val clampedBase = basePositionMs.coerceAtLeast(0L)
            if (!isPlaying || lastUpdateElapsedMs <= 0L) {
                return if (durationMs > 0L) clampedBase.coerceAtMost(durationMs) else clampedBase
            }
            val elapsedDelta = (nowElapsedMs - lastUpdateElapsedMs).coerceAtLeast(0L)
            val interpolated = clampedBase + (elapsedDelta * playbackSpeed).toLong()
            return if (durationMs > 0L) interpolated.coerceIn(0L, durationMs) else interpolated
        }

        fun formatDurationMs(ms: Long): String {
            val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                "%d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }
    }
}
