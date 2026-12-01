package com.titoodev.nexuscapsule.core.device

enum class DisplayOrientation {
    PORTRAIT,
    LANDSCAPE_LEFT,
    LANDSCAPE_RIGHT,
    REVERSE_PORTRAIT;

    val isLandscape: Boolean
        get() = this == LANDSCAPE_LEFT || this == LANDSCAPE_RIGHT
}

data class CameraCutoutGeometry(
    val boundsLeftPx: Int,
    val boundsTopPx: Int,
    val boundsRightPx: Int,
    val boundsBottomPx: Int,
    val density: Float,
    val screenWidthPx: Int,
    val isEstimatedFallback: Boolean
) {
    val widthPx: Int
        get() = (boundsRightPx - boundsLeftPx).coerceAtLeast(0)

    val heightPx: Int
        get() = (boundsBottomPx - boundsTopPx).coerceAtLeast(0)

    val centerXPx: Int
        get() = boundsLeftPx + widthPx / 2

    val centerYPx: Int
        get() = boundsTopPx + heightPx / 2

    val widthDp: Float
        get() = widthPx / density.coerceAtLeast(0.5f)

    val heightDp: Float
        get() = heightPx / density.coerceAtLeast(0.5f)

    val topDp: Float
        get() = boundsTopPx / density.coerceAtLeast(0.5f)

    val centerXDp: Float
        get() = centerXPx / density.coerceAtLeast(0.5f)

    val centerYDp: Float
        get() = centerYPx / density.coerceAtLeast(0.5f)

    val isCenteredHorizontally: Boolean
        get() {
            if (screenWidthPx <= 0) return true
            val screenCenter = screenWidthPx / 2f
            val tolerancePx = 24f * density.coerceAtLeast(1f)
            return kotlin.math.abs(centerXPx - screenCenter) <= tolerancePx
        }
}

data class DeviceProfile(
    val pixelModel: PixelDeviceModel,
    val manufacturer: String,
    val modelName: String,
    val deviceCodeName: String,
    val apiLevel: Int,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val density: Float,
    val densityDpi: Int,
    val statusBarHeightPx: Int,
    val safeTopInsetPx: Int,
    val cutoutGeometry: CameraCutoutGeometry,
    val orientation: DisplayOrientation,
    val isFullscreen: Boolean
) {
    val screenWidthDp: Float
        get() = screenWidthPx / density.coerceAtLeast(0.5f)

    val screenHeightDp: Float
        get() = screenHeightPx / density.coerceAtLeast(0.5f)

    val statusBarHeightDp: Float
        get() = statusBarHeightPx / density.coerceAtLeast(0.5f)

    val safeTopInsetDp: Float
        get() = safeTopInsetPx / density.coerceAtLeast(0.5f)

    val recommendedMinWidthDp: Float
        get() = (cutoutGeometry.widthDp + pixelModel.recommendedHorizontalPaddingDp * 2f)
            .coerceAtLeast(96f)

    val recommendedCompactHeightDp: Float
        get() = (cutoutGeometry.heightDp + pixelModel.recommendedVerticalPaddingDp * 2f)
            .coerceAtLeast(32f)

    val recommendedTopYOffsetPx: Int
        get() {
            val cutoutTop = cutoutGeometry.boundsTopPx
            val verticalPaddingPx = (pixelModel.recommendedVerticalPaddingDp * density).toInt()
            return (cutoutTop - verticalPaddingPx).coerceAtLeast(0)
        }

    companion object {
        fun genericFallback(): DeviceProfile = AndroidDeviceProfileDetector.buildProfile(
            manufacturer = "Google",
            modelName = "Pixel",
            deviceCodeName = "generic",
            apiLevel = 35,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 2.75f,
            densityDpi = 440,
            statusBarHeightPx = 110,
            safeTopInsetPx = 110,
            cutoutLeftPx = 474,
            cutoutTopPx = 30,
            cutoutRightPx = 606,
            cutoutBottomPx = 96,
            orientation = DisplayOrientation.PORTRAIT,
            isFullscreen = false
        )
    }
}
