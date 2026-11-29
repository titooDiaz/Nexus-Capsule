package com.titoodev.nexuscapsule.domain.model

enum class DownloadStatus {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED
}

enum class SystemControlType {
    FLASHLIGHT,
    BRIGHTNESS,
    VOLUME
}

sealed interface CapsuleActivity {
    val id: String
    val category: ActivityCategory
    val timestampMs: Long
    val isPersistent: Boolean
    val ttlMs: Long?
    val packageName: String?

    data class CallActivity(
        override val id: String,
        override val timestampMs: Long,
        override val packageName: String?,
        val callerName: String,
        val statusLabel: String,
        val durationSeconds: Long,
        val isOngoing: Boolean,
        val isMuted: Boolean = false
    ) : CapsuleActivity {
        override val category: ActivityCategory = ActivityCategory.CALL
        override val isPersistent: Boolean = isOngoing
        override val ttlMs: Long? = if (isOngoing) null else 4_000L
    }

    data class MediaActivity(
        override val id: String,
        override val timestampMs: Long,
        override val packageName: String,
        val appName: String,
        val title: String,
        val artist: String,
        val album: String = "",
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val lastPositionUpdateElapsedMs: Long = 0L,
        val playbackSpeed: Float = 1f,
        val canSkipNext: Boolean = true,
        val canSkipPrevious: Boolean = true,
        val canSeek: Boolean = true,
        val canControlVolume: Boolean = true,
        val volumePercent: Int = 50,
        val artworkUri: String? = null,
        val artworkKey: String? = null
    ) : CapsuleActivity {
        override val category: ActivityCategory = ActivityCategory.MEDIA
        override val isPersistent: Boolean = true
        override val ttlMs: Long? = if (isPlaying) null else 15_000L

        val progressFraction: Float
            get() = if (durationMs > 0L) {
                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
    }

    data class NotificationActivity(
        override val id: String,
        override val timestampMs: Long,
        override val packageName: String,
        val notificationKey: String,
        val appName: String,
        val title: String,
        val text: String,
        val subText: String = "",
        val isUrgent: Boolean = false,
        val isOngoing: Boolean = false,
        val isMessaging: Boolean = false,
        val hasRemoteInput: Boolean = false,
        val actionCount: Int = 0,
        val isSensitive: Boolean = false,
        override val ttlMs: Long? = 5_000L
    ) : CapsuleActivity {
        override val category: ActivityCategory =
            if (isUrgent) ActivityCategory.URGENT_NOTIFICATION else ActivityCategory.NOTIFICATION
        override val isPersistent: Boolean = isOngoing
    }

    data class DownloadActivity(
        override val id: String,
        override val timestampMs: Long,
        override val packageName: String?,
        val downloadKey: String,
        val appName: String,
        val fileName: String,
        val progressPercent: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long?,
        val status: DownloadStatus
    ) : CapsuleActivity {
        override val category: ActivityCategory = ActivityCategory.DOWNLOAD
        override val isPersistent: Boolean =
            status == DownloadStatus.RUNNING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED
        override val ttlMs: Long? = when (status) {
            DownloadStatus.COMPLETED, DownloadStatus.FAILED -> 5_000L
            else -> null
        }
    }

    data class TimerActivity(
        override val id: String,
        override val timestampMs: Long,
        val label: String,
        val remainingMs: Long,
        val totalMs: Long,
        val isRunning: Boolean,
        val isStopwatch: Boolean
    ) : CapsuleActivity {
        override val category: ActivityCategory = ActivityCategory.TIMER_STOPWATCH
        override val isPersistent: Boolean = isRunning
        override val ttlMs: Long? = if (isRunning) null else 6_000L
        override val packageName: String? = null
    }

    data class SystemControlActivity(
        override val id: String,
        override val timestampMs: Long,
        val controlType: SystemControlType,
        val label: String,
        val percent: Int,
        val isActive: Boolean,
        val currentLevel: Int = 0,
        val maxLevel: Int = 100
    ) : CapsuleActivity {
        override val category: ActivityCategory = ActivityCategory.SYSTEM_CONTROL
        override val isPersistent: Boolean = false
        override val ttlMs: Long = 3_500L
        override val packageName: String? = null
    }

    data class BatteryActivity(
        override val id: String,
        override val timestampMs: Long,
        val levelPercent: Int,
        val isCharging: Boolean,
        val isPowerSaveMode: Boolean,
        val temperatureCelsius: Float? = null
    ) : CapsuleActivity {
        override val category: ActivityCategory = ActivityCategory.BATTERY
        override val isPersistent: Boolean = isCharging
        override val ttlMs: Long? = if (isCharging) 6_000L else 4_000L
        override val packageName: String? = null
    }
}

data class CapsuleUiState(
    val displayMode: CapsuleDisplayMode = CapsuleDisplayMode.HIDDEN,
    val activeActivity: CapsuleActivity? = null,
    val queuedActivities: List<CapsuleActivity> = emptyList(),
    val activeIndex: Int = 0,
    val isOverlayAttached: Boolean = false,
    val isLockedScreen: Boolean = false
) {
    val totalActivities: Int
        get() = queuedActivities.size

    val hasMultipleActivities: Boolean
        get() = queuedActivities.size > 1
}
