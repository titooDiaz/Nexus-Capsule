package com.titoodev.nexuscapsule.core.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProfileDetectorTest {

    @Test
    fun `detects Pixel 7 Pro, Pixel 9 Pro XL, and Pixel 10 Pro accurately`() {
        assertEquals(
            PixelDeviceModel.PIXEL_7_PRO,
            PixelDeviceModel.fromBuild("Google", "Pixel 7 Pro", "cheetah")
        )
        assertEquals(
            PixelDeviceModel.PIXEL_9_PRO_XL,
            PixelDeviceModel.fromBuild("Google", "Pixel 9 Pro XL", "komodo")
        )
        assertEquals(
            PixelDeviceModel.PIXEL_10_PRO,
            PixelDeviceModel.fromBuild("Google", "Pixel 10 Pro", "blazer")
        )
        assertEquals(
            PixelDeviceModel.OTHER_PIXEL,
            PixelDeviceModel.fromBuild("Google", "Pixel 8a", "akita")
        )
        assertEquals(
            PixelDeviceModel.GENERIC_ANDROID,
            PixelDeviceModel.fromBuild("Samsung", "SM-S928B", "e3q")
        )
    }

    @Test
    fun `uses real display cutout bounds when available`() {
        val profile = AndroidDeviceProfileDetector.buildProfile(
            manufacturer = "Google",
            modelName = "Pixel 9 Pro XL",
            deviceCodeName = "komodo",
            apiLevel = 35,
            screenWidthPx = 1344,
            screenHeightPx = 2992,
            density = 3.0f,
            densityDpi = 480,
            statusBarHeightPx = 144,
            safeTopInsetPx = 144,
            cutoutLeftPx = 632,
            cutoutTopPx = 36,
            cutoutRightPx = 712,
            cutoutBottomPx = 116,
            orientation = DisplayOrientation.PORTRAIT,
            isFullscreen = false
        )

        assertEquals(PixelDeviceModel.PIXEL_9_PRO_XL, profile.pixelModel)
        assertFalse(profile.cutoutGeometry.isEstimatedFallback)
        assertEquals(672, profile.cutoutGeometry.centerXPx)
        assertEquals(76, profile.cutoutGeometry.centerYPx)
        assertTrue(profile.cutoutGeometry.isCenteredHorizontally)
        assertFalse(profile.orientation.isLandscape)
        assertEquals(448f, profile.screenWidthDp, 0.01f)
    }

    @Test
    fun `falls back to calibrated hardware cutout geometry when cutout is missing`() {
        val profile = AndroidDeviceProfileDetector.buildProfile(
            manufacturer = "Google",
            modelName = "Pixel 10 Pro",
            deviceCodeName = "blazer",
            apiLevel = 36,
            screenWidthPx = 1280,
            screenHeightPx = 2856,
            density = 3.0f,
            densityDpi = 480,
            statusBarHeightPx = 0,
            safeTopInsetPx = 0,
            cutoutLeftPx = null,
            cutoutTopPx = null,
            cutoutRightPx = null,
            cutoutBottomPx = null,
            orientation = DisplayOrientation.PORTRAIT,
            isFullscreen = true
        )

        assertEquals(PixelDeviceModel.PIXEL_10_PRO, profile.pixelModel)
        assertTrue(profile.cutoutGeometry.isEstimatedFallback)
        assertTrue(profile.cutoutGeometry.isCenteredHorizontally)
        assertTrue(profile.isFullscreen)
        assertTrue(profile.recommendedMinWidthDp >= 96f)
        assertTrue(profile.recommendedCompactHeightDp >= 32f)
    }
}
