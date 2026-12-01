package com.titoodev.nexuscapsule.domain.model

import com.titoodev.nexuscapsule.core.animations.AnimationPreset
import com.titoodev.nexuscapsule.core.animations.ResolvedAnimationConfig
import kotlinx.serialization.Serializable

@Serializable
data class ShortcutItem(
    val id: String,
    val label: String,
    val type: ShortcutType,
    val targetPackage: String? = null,
    val contactLookupUri: String? = null,
    val systemAction: SystemQuickAction? = null,
    val customActionUri: String? = null,
    val orderIndex: Int = 0,
    val isEnabled: Boolean = true
)

@Serializable
data class WidgetConfig(
    val type: WidgetType,
    val isEnabled: Boolean,
    val orderIndex: Int
)

@Serializable
data class AppearancePreferences(
    val style: CapsuleStyle = CapsuleStyle.CLASSIC,
    val widthDp: Float = 152f,
    val heightDp: Float = 36f,
    val expandedWidthDp: Float = 290f,
    val expandedHeightDp: Float = 100f,
    val cornerRadiusDp: Float = 24f,
    val horizontalOffsetDp: Float = 0f,
    val verticalOffsetDp: Float = 0f,
    val cameraMarginDp: Float = 6f,
    val alpha: Float = 0.96f,
    val showBorder: Boolean = false,
    val borderWidthDp: Float = 0f,
    val borderAlpha: Float = 0.0f,
    val showShadow: Boolean = false,
    val shadowElevationDp: Float = 0f,
    val iconSizeDp: Float = 20f,
    val textSizeSp: Float = 12f
)

@Serializable
data class ColorPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val colorSource: ColorSource = ColorSource.CUSTOM,
    val customBackgroundArgb: Long = 0xFF000000L,
    val customTextArgb: Long = 0xFFFFFFFFL,
    val customAccentArgb: Long = 0xFFFFFFFFL
)

@Serializable
data class AnimationPreferences(
    val preset: AnimationPreset = AnimationPreset.EXPRESSIVE_SPRING,
    val speedMultiplier: Float = 1.0f,
    val bounceFactor: Float = 1.0f,
    val enableMediaWaveAnimation: Boolean = true
) {
    fun resolve(): ResolvedAnimationConfig {
        val clampedSpeed = speedMultiplier.coerceIn(0.4f, 2.0f)
        val clampedBounce = bounceFactor.coerceIn(0.5f, 1.4f)
        val damping = (preset.defaultDampingRatio / clampedBounce).coerceIn(0.45f, 1.0f)
        val stiffness = (preset.defaultStiffness * clampedSpeed).coerceIn(120f, 1200f)
        val durationMs = (preset.defaultDurationMs / clampedSpeed).toInt().coerceIn(80, 900)
        return ResolvedAnimationConfig(
            dampingRatio = damping,
            stiffness = stiffness,
            durationMs = durationMs,
            enableMediaWaveAnimation = enableMediaWaveAnimation
        )
    }
}

@Serializable
data class NotificationFilterPreferences(
    val enabled: Boolean = true,
    val allowedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
    val hideSensitiveContent: Boolean = false,
    val iconsOnlyMode: Boolean = false,
    val filterDuplicateMediaNotifications: Boolean = true,
    val suppressDuringDnd: Boolean = true,
    val autoExpandImportantMessages: Boolean = false
)

@Serializable
data class BehaviorPreferences(
    val alwaysVisibleWhenIdle: Boolean = false,
    val notificationDisplayDurationMs: Long = 5_000L,
    val autoCollapseDelayMs: Long = 8_000L,
    val showOnLockScreen: Boolean = false,
    val hideInLandscape: Boolean = true,
    val hideInFullscreen: Boolean = true,
    val gestureSensitivity: Float = 1.0f,
    val priorityOrder: List<ActivityCategory> = defaultPriorityOrder(),
    val excludedCategories: Set<ActivityCategory> = emptySet()
)

@Serializable
data class CapsulePreferences(
    val capsuleEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val appearance: AppearancePreferences = AppearancePreferences(),
    val colors: ColorPreferences = ColorPreferences(),
    val animations: AnimationPreferences = AnimationPreferences(),
    val notifications: NotificationFilterPreferences = NotificationFilterPreferences(),
    val behavior: BehaviorPreferences = BehaviorPreferences(),
    val gestureMappings: Map<GestureType, GestureAction> = defaultGestureMappings(),
    val shortcuts: List<ShortcutItem> = defaultShortcuts(),
    val widgets: List<WidgetConfig> = defaultWidgets()
)

fun defaultPriorityOrder(): List<ActivityCategory> = listOf(
    ActivityCategory.CALL,
    ActivityCategory.URGENT_NOTIFICATION,
    ActivityCategory.MEDIA,
    ActivityCategory.DOWNLOAD,
    ActivityCategory.TIMER_STOPWATCH,
    ActivityCategory.SYSTEM_CONTROL,
    ActivityCategory.NOTIFICATION,
    ActivityCategory.BATTERY,
    ActivityCategory.SHORTCUT_HUB
)

fun defaultGestureMappings(): Map<GestureType, GestureAction> = mapOf(
    GestureType.SINGLE_TAP to GestureAction.EXPAND_OR_COLLAPSE,
    GestureType.DOUBLE_TAP to GestureAction.OPEN_SOURCE_APP,
    GestureType.LONG_PRESS to GestureAction.OPEN_QUICK_ACTIONS,
    GestureType.SWIPE_LEFT to GestureAction.CYCLE_NEXT_ACTIVITY,
    GestureType.SWIPE_RIGHT to GestureAction.CYCLE_PREVIOUS_ACTIVITY,
    GestureType.SWIPE_UP to GestureAction.MINIMIZE_CAPSULE,
    GestureType.SWIPE_DOWN to GestureAction.EXPAND_OR_COLLAPSE
)

fun defaultShortcuts(): List<ShortcutItem> = listOf(
    ShortcutItem(
        id = "sys_flashlight",
        label = "Flashlight",
        type = ShortcutType.SYSTEM_ACTION,
        systemAction = SystemQuickAction.FLASHLIGHT,
        orderIndex = 0
    ),
    ShortcutItem(
        id = "sys_brightness",
        label = "Brightness",
        type = ShortcutType.SYSTEM_ACTION,
        systemAction = SystemQuickAction.BRIGHTNESS_PANEL,
        orderIndex = 1
    ),
    ShortcutItem(
        id = "sys_volume",
        label = "Volume",
        type = ShortcutType.SYSTEM_ACTION,
        systemAction = SystemQuickAction.VOLUME_PANEL,
        orderIndex = 2
    ),
    ShortcutItem(
        id = "sys_camera",
        label = "Camera",
        type = ShortcutType.SYSTEM_ACTION,
        systemAction = SystemQuickAction.CAMERA,
        orderIndex = 3
    )
)

fun defaultWidgets(): List<WidgetConfig> = listOf(
    WidgetConfig(type = WidgetType.CLOCK, isEnabled = true, orderIndex = 0),
    WidgetConfig(type = WidgetType.BATTERY, isEnabled = true, orderIndex = 1),
    WidgetConfig(type = WidgetType.MEDIA_MINI, isEnabled = true, orderIndex = 2),
    WidgetConfig(type = WidgetType.TIMER, isEnabled = false, orderIndex = 3),
    WidgetConfig(type = WidgetType.STOPWATCH, isEnabled = false, orderIndex = 4),
    WidgetConfig(type = WidgetType.DATE, isEnabled = false, orderIndex = 5),
    WidgetConfig(type = WidgetType.DOWNLOAD_MINI, isEnabled = true, orderIndex = 6),
    WidgetConfig(type = WidgetType.SHORTCUTS, isEnabled = true, orderIndex = 7)
)
