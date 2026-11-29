package com.titoodev.nexuscapsule.domain.model

import com.titoodev.nexuscapsule.core.device.DeviceProfile
import java.util.UUID

sealed interface CapsuleEvent {
    val eventId: String
    val timestampMs: Long

    data class MediaStarted(
        val activity: CapsuleActivity.MediaActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class MediaPaused(
        val packageName: String,
        val positionMs: Long,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class MediaChanged(
        val activity: CapsuleActivity.MediaActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class MediaStopped(
        val packageName: String,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class NotificationReceived(
        val activity: CapsuleActivity.NotificationActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class NotificationRemoved(
        val notificationKey: String,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class DownloadStarted(
        val activity: CapsuleActivity.DownloadActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class DownloadProgress(
        val activity: CapsuleActivity.DownloadActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class DownloadCompleted(
        val activity: CapsuleActivity.DownloadActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class DownloadFailed(
        val activity: CapsuleActivity.DownloadActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class FlashlightChanged(
        val enabled: Boolean,
        val strengthLevel: Int,
        val maxStrengthLevel: Int,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class VolumeChanged(
        val streamName: String,
        val currentLevel: Int,
        val maxLevel: Int,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class BrightnessChanged(
        val brightnessPercent: Int,
        val isAutoBrightness: Boolean,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class TimerStarted(
        val activity: CapsuleActivity.TimerActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class TimerUpdated(
        val activity: CapsuleActivity.TimerActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class TimerStopped(
        val timerId: String,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class BatteryUpdated(
        val activity: CapsuleActivity.BatteryActivity,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class CallStateChanged(
        val activity: CapsuleActivity.CallActivity?,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class GestureTriggered(
        val gestureType: GestureType,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class DeviceProfileUpdated(
        val profile: DeviceProfile,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent

    data class CapsuleModeRequested(
        val requestedMode: CapsuleDisplayMode,
        override val eventId: String = UUID.randomUUID().toString(),
        override val timestampMs: Long = System.currentTimeMillis()
    ) : CapsuleEvent
}
