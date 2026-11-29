package com.titoodev.nexuscapsule.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CapsuleDisplayMode {
    HIDDEN,
    MINIMIZED,
    COMPACT,
    TEMPORARY_NOTIFICATION,
    EXPANDED
}

@Serializable
enum class CapsuleStyle(val label: String) {
    CLASSIC("Classic Pill"),
    MINIMALIST("Minimalist"),
    CIRCULAR("Circular Badge"),
    EXTENDED("Extended Capsule"),
    INTERACTIVE_BAR("Interactive Bar")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class ColorSource(val label: String) {
    DYNAMIC_MATERIAL_YOU("Material You Dynamic"),
    WALLPAPER_ADAPTIVE("Wallpaper Adaptive"),
    CUSTOM("Custom Colors")
}

@Serializable
enum class ActivityCategory(val label: String, val defaultPriorityOrder: Int) {
    CALL("Active Call", 0),
    URGENT_NOTIFICATION("Urgent Notification", 1),
    MEDIA("Media Playback", 2),
    DOWNLOAD("Active Download", 3),
    TIMER_STOPWATCH("Timer & Stopwatch", 4),
    SYSTEM_CONTROL("System Controls", 5),
    NOTIFICATION("Notification", 6),
    BATTERY("Battery Status", 7),
    SHORTCUT_HUB("Quick Shortcuts", 8)
}

@Serializable
enum class GestureType(val label: String) {
    SINGLE_TAP("Single Tap"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down")
}

@Serializable
enum class GestureAction(val label: String) {
    NONE("Do Nothing"),
    EXPAND_OR_COLLAPSE("Expand / Collapse Capsule"),
    OPEN_SOURCE_APP("Open Source App"),
    TOGGLE_PLAY_PAUSE("Play / Pause Media"),
    NEXT_TRACK("Next Track"),
    PREVIOUS_TRACK("Previous Track"),
    CYCLE_NEXT_ACTIVITY("Next Activity"),
    CYCLE_PREVIOUS_ACTIVITY("Previous Activity"),
    DISMISS_CURRENT_ACTIVITY("Dismiss Activity"),
    OPEN_QUICK_ACTIONS("Open Quick Actions"),
    TOGGLE_FLASHLIGHT("Toggle Flashlight"),
    MINIMIZE_CAPSULE("Minimize Capsule")
}

@Serializable
enum class ShortcutType(val label: String) {
    APP("Application"),
    CONTACT("Contact"),
    SYSTEM_ACTION("System Action"),
    SYSTEM_SETTINGS("System Settings"),
    CUSTOM_TOOL("Custom Tool")
}

@Serializable
enum class SystemQuickAction(val label: String) {
    FLASHLIGHT("Flashlight"),
    BRIGHTNESS_PANEL("Brightness"),
    VOLUME_PANEL("Volume"),
    CAMERA("Camera"),
    DND_TOGGLE("Do Not Disturb"),
    WIFI_SETTINGS("Wi-Fi Settings"),
    BLUETOOTH_SETTINGS("Bluetooth Settings"),
    ROTATION_LOCK("Rotation Settings")
}

@Serializable
enum class WidgetType(val label: String) {
    CLOCK("Clock"),
    DATE("Date"),
    STOPWATCH("Stopwatch"),
    TIMER("Timer"),
    BATTERY("Battery"),
    SHORTCUTS("Quick Shortcuts"),
    MEDIA_MINI("Mini Player"),
    DOWNLOAD_MINI("Download Progress")
}
