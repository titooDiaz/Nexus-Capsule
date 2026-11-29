package com.titoodev.nexuscapsule

import android.app.Application
import com.titoodev.nexuscapsule.core.di.AppContainer
import com.titoodev.nexuscapsule.core.di.DefaultAppContainer

class NexusCapsuleApp : Application() {
    val appContainer: AppContainer by lazy { DefaultAppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        appContainer.capsuleStateManager.start()
        appContainer.mediaSessionMonitor.start()
        appContainer.systemControlManager.start()
    }
}
