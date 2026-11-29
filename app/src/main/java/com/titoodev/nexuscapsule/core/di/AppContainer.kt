package com.titoodev.nexuscapsule.core.di

import android.content.Context
import com.titoodev.nexuscapsule.core.coroutines.DefaultDispatcherProvider
import com.titoodev.nexuscapsule.core.coroutines.DispatcherProvider
import com.titoodev.nexuscapsule.core.device.AndroidDeviceProfileDetector
import com.titoodev.nexuscapsule.core.device.DeviceProfileDetector
import com.titoodev.nexuscapsule.core.overlay.AndroidOverlayController
import com.titoodev.nexuscapsule.core.overlay.OverlayController
import com.titoodev.nexuscapsule.core.permissions.AndroidPermissionChecker
import com.titoodev.nexuscapsule.core.permissions.PermissionChecker
import com.titoodev.nexuscapsule.data.media.AndroidMediaSessionMonitor
import com.titoodev.nexuscapsule.data.media.MediaSessionMonitor
import com.titoodev.nexuscapsule.data.preferences.DataStorePreferencesRepository
import com.titoodev.nexuscapsule.data.preferences.nexusCapsuleDataStore
import com.titoodev.nexuscapsule.domain.events.CapsuleEventBus
import com.titoodev.nexuscapsule.domain.events.DefaultCapsuleEventBus
import com.titoodev.nexuscapsule.domain.repository.PreferencesRepository
import com.titoodev.nexuscapsule.domain.state.CapsuleStateManager
import com.titoodev.nexuscapsule.services.system.DefaultSystemControlManager
import com.titoodev.nexuscapsule.services.system.SystemControlManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

interface AppContainer {
    val dispatcherProvider: DispatcherProvider
    val applicationScope: CoroutineScope
    val preferencesRepository: PreferencesRepository
    val capsuleEventBus: CapsuleEventBus
    val deviceProfileDetector: DeviceProfileDetector
    val permissionChecker: PermissionChecker
    val overlayController: OverlayController
    val capsuleStateManager: CapsuleStateManager
    val mediaSessionMonitor: MediaSessionMonitor
    val systemControlManager: SystemControlManager
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider()

    override val applicationScope: CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatcherProvider.default)

    override val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(dataStore = appContext.nexusCapsuleDataStore)
    }

    override val capsuleEventBus: CapsuleEventBus by lazy {
        DefaultCapsuleEventBus()
    }

    override val deviceProfileDetector: DeviceProfileDetector by lazy {
        AndroidDeviceProfileDetector()
    }

    override val permissionChecker: PermissionChecker by lazy {
        AndroidPermissionChecker(appContext)
    }

    override val overlayController: OverlayController by lazy {
        AndroidOverlayController(appContext)
    }

    override val capsuleStateManager: CapsuleStateManager by lazy {
        CapsuleStateManager(
            eventBus = capsuleEventBus,
            preferencesRepository = preferencesRepository,
            scope = applicationScope,
            dispatchers = dispatcherProvider
        )
    }

    override val mediaSessionMonitor: MediaSessionMonitor by lazy {
        AndroidMediaSessionMonitor(
            context = appContext,
            eventBus = capsuleEventBus
        )
    }

    override val systemControlManager: SystemControlManager by lazy {
        DefaultSystemControlManager(
            context = appContext,
            eventBus = capsuleEventBus,
            scope = applicationScope
        )
    }
}
