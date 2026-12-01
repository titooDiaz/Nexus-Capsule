package com.titoodev.nexuscapsule.services

import android.app.Notification
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.titoodev.nexuscapsule.NexusCapsuleApp
import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
import com.titoodev.nexuscapsule.domain.model.CapsuleEvent

class NexusNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        val app = application as? NexusCapsuleApp ?: return
        app.appContainer.mediaSessionMonitor.onNotificationListenerStateChanged(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        val app = application as? NexusCapsuleApp ?: return
        app.appContainer.mediaSessionMonitor.onNotificationListenerStateChanged(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return

        // Skip internal Nexus Capsule notifications
        if (pkg == packageName) return

        val app = application as? NexusCapsuleApp ?: return
        val notification = sbn.notification ?: return
        val extras: Bundle = notification.extras ?: Bundle.EMPTY
        val category = notification.category

        // Check if this is a redundant media playback notification when MediaSession is active
        val isMediaNotification = category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)

        if (isMediaNotification) {
            val activeMediaPkg = app.appContainer.capsuleStateManager.uiState.value.activeActivity
                ?.takeIf { it is CapsuleActivity.MediaActivity }
                ?.packageName
            if (activeMediaPkg == pkg) {
                // Redundant media notification already managed by active MediaSession! Skip to prevent duplicate overlay.
                return
            }
        }

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: ""

        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            ?: ""

        if (title.isBlank() && text.isBlank()) return

        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val appName = resolveAppLabel(pkg)

        val isUrgent = notification.priority >= Notification.PRIORITY_HIGH ||
            category == Notification.CATEGORY_CALL ||
            category == Notification.CATEGORY_ALARM ||
            category == Notification.CATEGORY_EVENT

        val isMessaging = category == Notification.CATEGORY_MESSAGE ||
            category == Notification.CATEGORY_SOCIAL ||
            category == Notification.CATEGORY_EMAIL

        val hasRemoteInput = notification.actions?.any { action ->
            action.remoteInputs != null && action.remoteInputs.isNotEmpty()
        } ?: false

        val activity = CapsuleActivity.NotificationActivity(
            id = "notif:${sbn.key}",
            timestampMs = sbn.postTime,
            packageName = pkg,
            notificationKey = sbn.key,
            appName = appName,
            title = title,
            text = text,
            subText = subText,
            isUrgent = isUrgent,
            isOngoing = sbn.isOngoing,
            isMessaging = isMessaging,
            hasRemoteInput = hasRemoteInput,
            actionCount = notification.actions?.size ?: 0
        )

        app.appContainer.capsuleEventBus.tryEmit(CapsuleEvent.NotificationReceived(activity))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val app = application as? NexusCapsuleApp ?: return
        app.appContainer.capsuleEventBus.tryEmit(CapsuleEvent.NotificationRemoved(sbn.key))
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val pm = packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        }.getOrElse { packageName.substringAfterLast('.') }
    }
}
