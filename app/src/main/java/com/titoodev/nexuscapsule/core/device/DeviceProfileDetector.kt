package com.titoodev.nexuscapsule.core.device

import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.view.Surface
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowMetrics
import kotlin.math.roundToInt

/**
 * Resolves the active [DeviceProfile] using real Android [WindowMetrics] and [WindowInsets]
 * as the primary source of truth, calibrated with [PixelDeviceModel] fallback geometry.
 */
interface DeviceProfileDetector {
    fun detectCurrentProfile(context: Context): DeviceProfile

    fun detectFromWindowMetrics(
        windowMetrics: WindowMetrics,
        configuration: Configuration,
        rotation: Int
    ): DeviceProfile
}

class AndroidDeviceProfileDetector : DeviceProfileDetector {

    override fun detectCurrentProfile(context: Context): DeviceProfile {
        val windowManager = context.getSystemService(WindowManager::class.java)
        val windowMetrics = windowManager.currentWindowMetrics
        val configuration = context.resources.configuration
        @Suppress("DEPRECATION")
        val rotation = runCatching { context.display.rotation }.getOrElse {
            windowManager.defaultDisplay.rotation
        }
        return detectFromWindowMetrics(
            windowMetrics = windowMetrics,
            configuration = configuration,
            rotation = rotation
        )
    }

    override fun detectFromWindowMetrics(
        windowMetrics: WindowMetrics,
        configuration: Configuration,
        rotation: Int
    ): DeviceProfile {
        val bounds = windowMetrics.bounds
        val insets = windowMetrics.windowInsets

        val statusBarInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
        val visibleStatusBarInsets = insets.getInsets(WindowInsets.Type.statusBars())
        val cutout = insets.displayCutout

        val topCutoutRect: Rect? = cutout?.boundingRectTop?.takeIf { !it.isEmpty }
            ?: cutout?.boundingRects?.firstOrNull { !it.isEmpty }

        val density = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            windowMetrics.density.takeIf { it > 0f }
                ?: (configuration.densityDpi / 160f)
        } else {
            configuration.densityDpi / 160f
        }

        val isFullscreen = visibleStatusBarInsets.top == 0 && statusBarInsets.top > 0

        return buildProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            modelName = Build.MODEL.orEmpty(),
            deviceCodeName = Build.DEVICE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            screenWidthPx = bounds.width(),
            screenHeightPx = bounds.height(),
            density = density,
            densityDpi = configuration.densityDpi,
            statusBarHeightPx = statusBarInsets.top,
            safeTopInsetPx = cutout?.safeInsetTop ?: statusBarInsets.top,
            cutoutLeftPx = topCutoutRect?.left,
            cutoutTopPx = topCutoutRect?.top,
            cutoutRightPx = topCutoutRect?.right,
            cutoutBottomPx = topCutoutRect?.bottom,
            orientation = mapRotationToOrientation(rotation, configuration.orientation),
            isFullscreen = isFullscreen
        )
    }

    companion object {
        fun mapRotationToOrientation(
            rotation: Int,
            configOrientation: Int
        ): DisplayOrientation {
            return when (rotation) {
                Surface.ROTATION_90 -> DisplayOrientation.LANDSCAPE_LEFT
                Surface.ROTATION_180 -> DisplayOrientation.REVERSE_PORTRAIT
                Surface.ROTATION_270 -> DisplayOrientation.LANDSCAPE_RIGHT
                Surface.ROTATION_0 -> DisplayOrientation.PORTRAIT
                else -> if (configOrientation == Configuration.ORIENTATION_LANDSCAPE) {
                    DisplayOrientation.LANDSCAPE_LEFT
                } else {
                    DisplayOrientation.PORTRAIT
                }
            }
        }

        /**
         * Pure, unit-testable profile builder combining hardware model detection and
         * live display metrics / cutout bounds.
         */
        fun buildProfile(
            manufacturer: String,
            modelName: String,
            deviceCodeName: String,
            apiLevel: Int,
            screenWidthPx: Int,
            screenHeightPx: Int,
            density: Float,
            densityDpi: Int,
            statusBarHeightPx: Int,
            safeTopInsetPx: Int,
            cutoutLeftPx: Int?,
            cutoutTopPx: Int?,
            cutoutRightPx: Int?,
            cutoutBottomPx: Int?,
            orientation: DisplayOrientation,
            isFullscreen: Boolean
        ): DeviceProfile {
            val safeDensity = density.coerceAtLeast(1f)
            val pixelModel = PixelDeviceModel.fromBuild(
                manufacturer = manufacturer,
                model = modelName,
                device = deviceCodeName
            )

            val hasRealCutout = cutoutLeftPx != null &&
                cutoutTopPx != null &&
                cutoutRightPx != null &&
                cutoutBottomPx != null &&
                cutoutRightPx > cutoutLeftPx &&
                cutoutBottomPx > cutoutTopPx

            val geometry = if (hasRealCutout) {
                CameraCutoutGeometry(
                    boundsLeftPx = cutoutLeftPx!!,
                    boundsTopPx = cutoutTopPx!!,
                    boundsRightPx = cutoutRightPx!!,
                    boundsBottomPx = cutoutBottomPx!!,
                    density = safeDensity,
                    screenWidthPx = screenWidthPx,
                    isEstimatedFallback = false
                )
            } else {
                val estWidthPx = (pixelModel.fallbackCutoutWidthDp * safeDensity).roundToInt()
                val estHeightPx = (pixelModel.fallbackCutoutHeightDp * safeDensity).roundToInt()
                val estTopPx = (pixelModel.fallbackCutoutTopMarginDp * safeDensity).roundToInt()
                val estLeftPx = ((screenWidthPx - estWidthPx) / 2f).roundToInt().coerceAtLeast(0)
                CameraCutoutGeometry(
                    boundsLeftPx = estLeftPx,
                    boundsTopPx = estTopPx,
                    boundsRightPx = estLeftPx + estWidthPx,
                    boundsBottomPx = estTopPx + estHeightPx,
                    density = safeDensity,
                    screenWidthPx = screenWidthPx,
                    isEstimatedFallback = true
                )
            }

            val resolvedStatusBarPx = if (statusBarHeightPx > 0) {
                statusBarHeightPx
            } else {
                (geometry.boundsBottomPx + (pixelModel.recommendedVerticalPaddingDp * safeDensity).roundToInt())
            }

            return DeviceProfile(
                pixelModel = pixelModel,
                manufacturer = manufacturer,
                modelName = modelName,
                deviceCodeName = deviceCodeName,
                apiLevel = apiLevel,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                density = safeDensity,
                densityDpi = densityDpi,
                statusBarHeightPx = resolvedStatusBarPx,
                safeTopInsetPx = safeTopInsetPx.coerceAtLeast(resolvedStatusBarPx),
                cutoutGeometry = geometry,
                orientation = orientation,
                isFullscreen = isFullscreen
            )
        }
    }
}
