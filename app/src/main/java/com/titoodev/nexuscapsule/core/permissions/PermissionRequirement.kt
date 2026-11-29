package com.titoodev.nexuscapsule.core.permissions

import android.os.Build

enum class PermissionKind {
    SPECIAL_SYSTEM_SETTING,
    RUNTIME_PERMISSION,
    ACCESSIBILITY_SERVICE
}

enum class PermissionStatus {
    GRANTED,
    DENIED,
    NOT_REQUIRED
}

enum class AppPermission(
    val title: String,
    val description: String,
    val kind: PermissionKind,
    val minApiLevel: Int = Build.VERSION_CODES.S,
    val isOptional: Boolean = false,
    val dependentFeatures: List<String>
) {
    SYSTEM_ALERT_WINDOW(
        title = "Display over other apps",
        description = "Allows Nexus Capsule to render the interactive floating capsule around the front camera across apps.",
        kind = PermissionKind.SPECIAL_SYSTEM_SETTING,
        dependentFeatures = listOf("Floating Capsule Overlay", "Lock Screen Capsule", "Quick Actions Panel")
    ),
    NOTIFICATION_LISTENER(
        title = "Notification access",
        description = "Allows reading active notifications, media sessions, download notifications, and inline reply actions locally.",
        kind = PermissionKind.SPECIAL_SYSTEM_SETTING,
        dependentFeatures = listOf("Notification Previews", "Inline Reply (RemoteInput)", "Media Session Detection", "App Download Progress")
    ),
    WRITE_SETTINGS(
        title = "Modify system settings",
        description = "Allows adjusting manual screen brightness directly from the capsule slider.",
        kind = PermissionKind.SPECIAL_SYSTEM_SETTING,
        isOptional = true,
        dependentFeatures = listOf("Manual Brightness Slider")
    ),
    POST_NOTIFICATIONS(
        title = "Post notifications",
        description = "Required on Android 13+ to display the foreground service status notification while the capsule overlay is active.",
        kind = PermissionKind.RUNTIME_PERMISSION,
        minApiLevel = Build.VERSION_CODES.TIRAMISU,
        dependentFeatures = listOf("Persistent Overlay Service Stability")
    ),
    READ_CONTACTS(
        title = "Contacts",
        description = "Allows picking favorite contacts for one-tap call or message shortcuts inside the capsule.",
        kind = PermissionKind.RUNTIME_PERMISSION,
        isOptional = true,
        dependentFeatures = listOf("Contact Quick Shortcuts")
    ),
    ACCESSIBILITY_SERVICE(
        title = "Accessibility service (optional)",
        description = "Only requested if you explicitly enable global system actions such as screen lock or quick settings toggle.",
        kind = PermissionKind.ACCESSIBILITY_SERVICE,
        isOptional = true,
        dependentFeatures = listOf("Optional Global System Actions")
    );

    fun isRequiredOnApi(apiLevel: Int): Boolean = apiLevel >= minApiLevel
}

data class PermissionSummary(
    val permission: AppPermission,
    val status: PermissionStatus
) {
    val isSatisfied: Boolean
        get() = status == PermissionStatus.GRANTED || status == PermissionStatus.NOT_REQUIRED
}
