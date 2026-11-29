package com.titoodev.nexuscapsule.services.system

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.titoodev.nexuscapsule.domain.events.CapsuleEventBus
import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import com.titoodev.nexuscapsule.domain.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

interface SystemControlManager {
    val isTorchOn: StateFlow<Boolean>
    val currentVolumePercent: StateFlow<Int>
    val currentBrightnessPercent: StateFlow<Int>

    fun start()
    fun stop()
    fun toggleFlashlight()
    fun setFlashlight(enabled: Boolean)
    fun setVolumePercent(percent: Int, streamType: Int = AudioManager.STREAM_MUSIC)
    fun setBrightnessPercent(percent: Int): Boolean
}

class DefaultSystemControlManager(
    context: Context,
    private val eventBus: CapsuleEventBus,
    private val scope: CoroutineScope
) : SystemControlManager {

    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(CameraManager::class.java)
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val downloadManager = appContext.getSystemService(DownloadManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isTorchOn = MutableStateFlow(false)
    override val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _currentVolumePercent = MutableStateFlow(50)
    override val currentVolumePercent: StateFlow<Int> = _currentVolumePercent.asStateFlow()

    private val _currentBrightnessPercent = MutableStateFlow(50)
    override val currentBrightnessPercent: StateFlow<Int> = _currentBrightnessPercent.asStateFlow()

    private var cameraId: String? = null
    private var isStarted = false
    private var downloadPollJob: Job? = null

    // Torch Callback
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(camId: String, enabled: Boolean) {
            if (cameraId == null || camId == cameraId) {
                _isTorchOn.value = enabled
                eventBus.tryEmit(
                    CapsuleEvent.FlashlightChanged(
                        enabled = enabled,
                        strengthLevel = if (enabled) 1 else 0,
                        maxStrengthLevel = 1
                    )
                )
            }
        }
    }

    // Volume Receiver
    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", AudioManager.STREAM_MUSIC)
                val curVol = audioManager.getStreamVolume(streamType)
                val maxVol = audioManager.getStreamMaxVolume(streamType)
                val percent = if (maxVol > 0) ((curVol.toFloat() / maxVol) * 100f).toInt().coerceIn(0, 100) else 0

                if (streamType == AudioManager.STREAM_MUSIC) {
                    _currentVolumePercent.value = percent
                }

                val streamName = when (streamType) {
                    AudioManager.STREAM_MUSIC -> "Multimedia"
                    AudioManager.STREAM_RING -> "Llamada"
                    AudioManager.STREAM_NOTIFICATION -> "Notificaciones"
                    AudioManager.STREAM_ALARM -> "Alarma"
                    else -> "Sistema"
                }

                eventBus.tryEmit(
                    CapsuleEvent.VolumeChanged(
                        streamName = streamName,
                        currentLevel = curVol,
                        maxLevel = maxVol
                    )
                )
            }
        }
    }

    // Brightness ContentObserver
    private val brightnessObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            refreshBrightness()
        }
    }

    override fun start() {
        if (isStarted) return
        isStarted = true

        // Find rear camera with flash
        runCatching {
            cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                val flashAvailable = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
                facing == CameraCharacteristics.LENS_FACING_BACK && flashAvailable
            } ?: cameraManager.cameraIdList.firstOrNull()

            cameraManager.registerTorchCallback(torchCallback, mainHandler)
        }

        // Register Volume Receiver
        runCatching {
            val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
            appContext.registerReceiver(volumeReceiver, filter)
        }

        // Register Brightness Observer
        runCatching {
            val uri = Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS)
            appContext.contentResolver.registerContentObserver(uri, false, brightnessObserver)
            refreshBrightness()
        }

        // Start Download Polling
        startDownloadMonitoring()
    }

    override fun stop() {
        if (!isStarted) return
        isStarted = false

        runCatching { cameraManager.unregisterTorchCallback(torchCallback) }
        runCatching { appContext.unregisterReceiver(volumeReceiver) }
        runCatching { appContext.contentResolver.unregisterContentObserver(brightnessObserver) }
        downloadPollJob?.cancel()
        downloadPollJob = null
    }

    override fun toggleFlashlight() {
        setFlashlight(!_isTorchOn.value)
    }

    override fun setFlashlight(enabled: Boolean) {
        val targetCamId = cameraId ?: return
        runCatching {
            cameraManager.setTorchMode(targetCamId, enabled)
            _isTorchOn.value = enabled
        }
    }

    override fun setVolumePercent(percent: Int, streamType: Int) {
        val clamped = percent.coerceIn(0, 100)
        val maxVol = audioManager.getStreamMaxVolume(streamType)
        if (maxVol > 0) {
            val targetLevel = ((clamped / 100f) * maxVol).toInt().coerceIn(0, maxVol)
            audioManager.setStreamVolume(streamType, targetLevel, 0)
            if (streamType == AudioManager.STREAM_MUSIC) {
                _currentVolumePercent.value = clamped
            }
        }
    }

    override fun setBrightnessPercent(percent: Int): Boolean {
        val clamped = percent.coerceIn(0, 100)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(appContext)) {
            return false
        }
        return runCatching {
            val targetVal = ((clamped / 100f) * 255f).toInt().coerceIn(1, 255)
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                targetVal
            )
            _currentBrightnessPercent.value = clamped
            eventBus.tryEmit(
                CapsuleEvent.BrightnessChanged(
                    brightnessPercent = clamped,
                    isAutoBrightness = false
                )
            )
            true
        }.getOrDefault(false)
    }

    private fun refreshBrightness() {
        runCatching {
            val brightnessVal = Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
            val mode = Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val percent = ((brightnessVal / 255f) * 100f).toInt().coerceIn(0, 100)
            _currentBrightnessPercent.value = percent
            val isAuto = mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            eventBus.tryEmit(
                CapsuleEvent.BrightnessChanged(
                    brightnessPercent = percent,
                    isAutoBrightness = isAuto
                )
            )
        }
    }

    private fun startDownloadMonitoring() {
        downloadPollJob?.cancel()
        downloadPollJob = scope.launch {
            val trackedDownloads = HashMap<Long, Int>()

            while (isStarted) {
                runCatching {
                    val query = DownloadManager.Query().setFilterByStatus(
                        DownloadManager.STATUS_RUNNING or
                            DownloadManager.STATUS_PAUSED or
                            DownloadManager.STATUS_SUCCESSFUL
                    )
                    downloadManager.query(query)?.use { cursor ->
                        val idCol = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                        val titleCol = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
                        val bytesSoFarCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        val totalBytesCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)

                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idCol)
                            val title = cursor.getString(titleCol) ?: "Archivo"
                            val downloaded = cursor.getLong(bytesSoFarCol)
                            val total = cursor.getLong(totalBytesCol)
                            val status = cursor.getInt(statusCol)

                            val percent = if (total > 0L) {
                                ((downloaded.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
                            } else {
                                0
                            }

                            val downloadStatus = when (status) {
                                DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.COMPLETED
                                DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED
                                DownloadManager.STATUS_FAILED -> DownloadStatus.FAILED
                                else -> DownloadStatus.RUNNING
                            }

                            val activity = CapsuleActivity.DownloadActivity(
                                id = "dl:$id",
                                timestampMs = System.currentTimeMillis(),
                                packageName = null,
                                downloadKey = id.toString(),
                                appName = "Descargas",
                                fileName = title,
                                progressPercent = percent,
                                bytesDownloaded = downloaded,
                                totalBytes = total,
                                speedBytesPerSec = null,
                                status = downloadStatus
                            )

                            val lastPercent = trackedDownloads[id]
                            if (lastPercent == null) {
                                trackedDownloads[id] = percent
                                eventBus.tryEmit(CapsuleEvent.DownloadStarted(activity))
                            } else if (downloadStatus == DownloadStatus.COMPLETED) {
                                trackedDownloads.remove(id)
                                eventBus.tryEmit(CapsuleEvent.DownloadCompleted(activity))
                            } else if (percent != lastPercent) {
                                trackedDownloads[id] = percent
                                eventBus.tryEmit(CapsuleEvent.DownloadProgress(activity))
                            }
                        }
                    }
                }
                delay(2_000L)
            }
        }
    }
}
