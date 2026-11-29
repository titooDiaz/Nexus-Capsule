package com.titoodev.nexuscapsule.core.overlay

import com.titoodev.nexuscapsule.core.device.AndroidDeviceProfileDetector
import com.titoodev.nexuscapsule.core.device.DisplayOrientation
import com.titoodev.nexuscapsule.domain.model.AppearancePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayGeometryCalculatorTest {

    private fun pixelProfile(
        modelName: String,
        codeName: String,
        widthPx: Int,
        heightPx: Int,
        cutoutLeft: Int,
        cutoutTop: Int,
        cutoutRight: Int,
        cutoutBottom: Int,
        orientation: DisplayOrientation = DisplayOrientation.PORTRAIT
    ) = AndroidDeviceProfileDetector.buildProfile(
        manufacturer = "Google",
        modelName = modelName,
        deviceCodeName = codeName,
        apiLevel = 36,
        screenWidthPx = widthPx,
        screenHeightPx = heightPx,
        density = 3.0f,
        densityDpi = 480,
        statusBarHeightPx = 132,
        safeTopInsetPx = 132,
        cutoutLeftPx = cutoutLeft,
        cutoutTopPx = cutoutTop,
        cutoutRightPx = cutoutRight,
        cutoutBottomPx = cutoutBottom,
        orientation = orientation,
        isFullscreen = false
    )

    @Test
    fun `centers compact capsule horizontally over camera cutout across Pixel models`() {
        val profiles = listOf(
            pixelProfile("Pixel 7 Pro", "cheetah", 1440, 3120, 684, 30, 756, 102),
            pixelProfile("Pixel 9 Pro XL", "komodo", 1344, 2992, 632, 36, 712, 116),
            pixelProfile("Pixel 10 Pro", "blazer", 1280, 2856, 602, 32, 678, 108)
        )

        val appearance = AppearancePreferences(widthDp = 156f, heightDp = 36f)
        profiles.forEach { profile ->
            val bounds = OverlayGeometryCalculator.calculateWindowBounds(
                profile = profile,
                appearance = appearance,
                targetMode = CapsuleDisplayMode.COMPACT
            )
            val windowCenterX = bounds.xPx + bounds.widthPx / 2
            val diff = kotlin.math.abs(windowCenterX - profile.cutoutGeometry.centerXPx)
            assertTrue("Expected centered overlay on ${profile.modelName}, diff=$diff", diff <= 2)
            assertTrue(bounds.yPx >= 0)
            assertTrue(bounds.xPx + bounds.widthPx <= profile.screenWidthPx)
        }
    }

    @Test
    fun `expanded capsule clamps safely within screen bounds and grows downward`() {
        val profile = pixelProfile("Pixel 10 Pro", "blazer", 1280, 2856, 602, 32, 678, 108)
        val appearance = AppearancePreferences(expandedWidthDp = 360f, expandedHeightDp = 190f)

        val compact = OverlayGeometryCalculator.calculateWindowBounds(
            profile,
            appearance,
            CapsuleDisplayMode.COMPACT
        )
        val expanded = OverlayGeometryCalculator.calculateWindowBounds(
            profile,
            appearance,
            CapsuleDisplayMode.EXPANDED
        )

        assertTrue(expanded.widthPx > compact.widthPx)
        assertTrue(expanded.heightPx > compact.heightPx)
        assertTrue(expanded.xPx >= 0)
        assertTrue(expanded.xPx + expanded.widthPx <= profile.screenWidthPx)
        assertTrue(expanded.yPx <= compact.yPx + 4)
    }

    @Test
    fun `hidden mode collapses window bounds to zero`() {
        val profile = pixelProfile("Pixel 7 Pro", "cheetah", 1440, 3120, 684, 30, 756, 102)
        val hidden = OverlayGeometryCalculator.calculateWindowBounds(
            profile,
            AppearancePreferences(),
            CapsuleDisplayMode.HIDDEN
        )

        assertEquals(0, hidden.widthPx)
        assertEquals(0, hidden.heightPx)
    }
}
