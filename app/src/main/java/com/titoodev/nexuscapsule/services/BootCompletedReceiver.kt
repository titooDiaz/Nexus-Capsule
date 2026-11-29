package com.titoodev.nexuscapsule.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.titoodev.nexuscapsule.NexusCapsuleApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val app = context.applicationContext as? NexusCapsuleApp ?: return
        val pendingResult = goAsync()
        app.appContainer.applicationScope.launch {
            try {
                val prefs = app.appContainer.preferencesRepository.preferences.first()
                if (prefs.capsuleEnabled && Settings.canDrawOverlays(context)) {
                    app.appContainer.overlayController.startOverlay()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
