package com.titoodev.nexuscapsule.core.overlay

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.services.CapsuleOverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OverlayRuntimeStatus(
    val isServiceRunning: Boolean = false,
    val isOverlayAttached: Boolean = false,
    val currentDisplayMode: CapsuleDisplayMode = CapsuleDisplayMode.HIDDEN,
    val lastErrorMessage: String? = null
)

interface OverlayController {
    val status: StateFlow<OverlayRuntimeStatus>
    fun startOverlay(): Boolean
    fun stopOverlay()
    fun syncWithPreference(enabled: Boolean): Boolean
    fun updateStatus(transform: (OverlayRuntimeStatus) -> OverlayRuntimeStatus)
}

class AndroidOverlayController(
    private val context: Context
) : OverlayController {

    private val appContext = context.applicationContext
    private val _status = MutableStateFlow(OverlayRuntimeStatus())
    override val status: StateFlow<OverlayRuntimeStatus> = _status.asStateFlow()

    override fun startOverlay(): Boolean {
        if (!Settings.canDrawOverlays(appContext)) {
            _status.update {
                it.copy(
                    isServiceRunning = false,
                    isOverlayAttached = false,
                    lastErrorMessage = "Falta permiso de superposición (SYSTEM_ALERT_WINDOW)."
                )
            }
            return false
        }

        return runCatching {
            val intent = Intent(appContext, CapsuleOverlayService::class.java)
            ContextCompat.startForegroundService(appContext, intent)
            _status.update { it.copy(lastErrorMessage = null) }
            true
        }.getOrElse { error ->
            _status.update {
                it.copy(
                    isServiceRunning = false,
                    isOverlayAttached = false,
                    lastErrorMessage = error.localizedMessage ?: "No se pudo iniciar el servicio overlay."
                )
            }
            false
        }
    }

    override fun stopOverlay() {
        runCatching {
            appContext.stopService(Intent(appContext, CapsuleOverlayService::class.java))
        }
        _status.value = OverlayRuntimeStatus(
            isServiceRunning = false,
            isOverlayAttached = false,
            currentDisplayMode = CapsuleDisplayMode.HIDDEN,
            lastErrorMessage = null
        )
    }

    override fun syncWithPreference(enabled: Boolean): Boolean {
        return if (enabled) {
            startOverlay()
        } else {
            stopOverlay()
            true
        }
    }

    override fun updateStatus(transform: (OverlayRuntimeStatus) -> OverlayRuntimeStatus) {
        _status.update(transform)
    }
}
