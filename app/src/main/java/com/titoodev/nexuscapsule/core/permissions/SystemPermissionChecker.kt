package com.titoodev.nexuscapsule.core.permissions

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

interface PermissionChecker {
    fun checkStatus(permission: AppPermission): PermissionStatus
    fun checkAll(): List<PermissionSummary>
    fun buildSettingsIntent(permission: AppPermission): Intent?
}

class AndroidPermissionChecker(
    private val context: Context
) : PermissionChecker {

    override fun checkStatus(permission: AppPermission): PermissionStatus {
        if (!permission.isRequiredOnApi(Build.VERSION.SDK_INT)) {
            return PermissionStatus.NOT_REQUIRED
        }
        return when (permission) {
            AppPermission.SYSTEM_ALERT_WINDOW -> {
                if (Settings.canDrawOverlays(context)) PermissionStatus.GRANTED else PermissionStatus.DENIED
            }
            AppPermission.NOTIFICATION_LISTENER -> {
                val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
                if (context.packageName in enabledPackages) PermissionStatus.GRANTED else PermissionStatus.DENIED
            }
            AppPermission.WRITE_SETTINGS -> {
                if (Settings.System.canWrite(context)) PermissionStatus.GRANTED else PermissionStatus.DENIED
            }
            AppPermission.POST_NOTIFICATIONS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED
                } else {
                    PermissionStatus.NOT_REQUIRED
                }
            }
            AppPermission.READ_CONTACTS -> {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED
            }
            AppPermission.ACCESSIBILITY_SERVICE -> {
                val accessibilityManager = context.getSystemService(AccessibilityManager::class.java)
                val enabledServices = accessibilityManager?.getEnabledAccessibilityServiceList(
                    AccessibilityServiceInfo.FEEDBACK_ALL_MASK
                ).orEmpty()
                val enabled = enabledServices.any {
                    it.resolveInfo?.serviceInfo?.packageName == context.packageName
                }
                if (enabled) PermissionStatus.GRANTED else PermissionStatus.DENIED
            }
        }
    }

    override fun checkAll(): List<PermissionSummary> {
        return AppPermission.entries.map { permission ->
            PermissionSummary(
                permission = permission,
                status = checkStatus(permission)
            )
        }
    }

    override fun buildSettingsIntent(permission: AppPermission): Intent? {
        val packageUri = Uri.fromParts("package", context.packageName, null)
        return when (permission) {
            AppPermission.SYSTEM_ALERT_WINDOW -> Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                packageUri
            )
            AppPermission.NOTIFICATION_LISTENER -> Intent(
                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            )
            AppPermission.WRITE_SETTINGS -> Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                packageUri
            )
            AppPermission.POST_NOTIFICATIONS -> Intent(
                Settings.ACTION_APP_NOTIFICATION_SETTINGS
            ).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            AppPermission.READ_CONTACTS -> Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                packageUri
            )
            AppPermission.ACCESSIBILITY_SERVICE -> Intent(
                Settings.ACTION_ACCESSIBILITY_SETTINGS
            )
        }
    }
}
