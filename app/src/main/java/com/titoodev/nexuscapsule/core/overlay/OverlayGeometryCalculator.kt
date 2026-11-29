package com.titoodev.nexuscapsule.core.overlay

import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.domain.model.AppearancePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsuleStyle
import kotlin.math.roundToInt

data class OverlayWindowBounds(
    val xPx: Int,
    val yPx: Int,
    val widthPx: Int,
    val heightPx: Int,
    val capsuleWidthDp: Float,
    val capsuleHeightDp: Float,
    val cornerRadiusDp: Float,
    val shadowInsetPx: Int
)

data class CompactWingsGeometry(
    val clearanceWidthDp: Float,
    val leftWingWidthDp: Float,
    val rightWingWidthDp: Float
)

object OverlayGeometryCalculator {

    fun calculateCompactWings(
        capsuleWidthDp: Float,
        cutoutWidthDp: Float,
        cameraMarginDp: Float
    ): CompactWingsGeometry {
        val safeMargin = cameraMarginDp.coerceAtLeast(6f)
        val clearanceWidthDp = (cutoutWidthDp + 2 * safeMargin).coerceAtLeast(36f)
        val availableWingWidthDp = ((capsuleWidthDp - clearanceWidthDp) / 2f).coerceAtLeast(20f)
        return CompactWingsGeometry(
            clearanceWidthDp = clearanceWidthDp,
            leftWingWidthDp = availableWingWidthDp,
            rightWingWidthDp = availableWingWidthDp
        )
    }

    fun calculateWindowBounds(
        profile: DeviceProfile,
        appearance: AppearancePreferences,
        targetMode: CapsuleDisplayMode
    ): OverlayWindowBounds {
        if (targetMode == CapsuleDisplayMode.HIDDEN) {
            return OverlayWindowBounds(
                xPx = 0,
                yPx = 0,
                widthPx = 0,
                heightPx = 0,
                capsuleWidthDp = 0f,
                capsuleHeightDp = 0f,
                cornerRadiusDp = 0f,
                shadowInsetPx = 0
            )
        }

        val density = profile.density.coerceAtLeast(1f)
        val maxAvailableWidthDp = (profile.screenWidthDp - 16f).coerceAtLeast(120f)

        val capsuleWidthDp = when (targetMode) {
            CapsuleDisplayMode.MINIMIZED -> 64f
            CapsuleDisplayMode.COMPACT -> when (appearance.style) {
                CapsuleStyle.CIRCULAR -> appearance.heightDp.coerceAtLeast(profile.recommendedCompactHeightDp)
                CapsuleStyle.MINIMALIST -> (appearance.widthDp * 0.85f).coerceAtLeast(profile.recommendedMinWidthDp)
                CapsuleStyle.EXTENDED -> (appearance.widthDp * 1.25f)
                CapsuleStyle.INTERACTIVE_BAR -> (appearance.widthDp * 1.4f)
                CapsuleStyle.CLASSIC -> appearance.widthDp.coerceAtLeast(profile.recommendedMinWidthDp)
            }
            CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> (appearance.widthDp * 1.65f).coerceAtLeast(240f)
            CapsuleDisplayMode.EXPANDED -> appearance.expandedWidthDp
            CapsuleDisplayMode.HIDDEN -> 0f
        }.coerceAtMost(maxAvailableWidthDp)

        val capsuleHeightDp = when (targetMode) {
            CapsuleDisplayMode.HIDDEN -> 0f
            CapsuleDisplayMode.MINIMIZED -> 30f
            CapsuleDisplayMode.COMPACT -> appearance.heightDp.coerceAtLeast(profile.recommendedCompactHeightDp)
            CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> (appearance.heightDp + 18f).coerceAtLeast(52f)
            CapsuleDisplayMode.EXPANDED -> appearance.expandedHeightDp.coerceAtMost(profile.screenHeightDp * 0.45f)
        }

        val cornerRadiusDp = when {
            appearance.style == CapsuleStyle.CIRCULAR && targetMode == CapsuleDisplayMode.COMPACT -> capsuleHeightDp / 2f
            targetMode == CapsuleDisplayMode.EXPANDED -> (appearance.cornerRadiusDp + 6f).coerceAtMost(36f)
            else -> appearance.cornerRadiusDp
        }

        val shadowInsetDp = if (appearance.showShadow) {
            (appearance.shadowElevationDp * 0.5f).coerceIn(2f, 10f)
        } else {
            0f
        }
        val shadowInsetPx = (shadowInsetDp * density).roundToInt()

        val capsuleWidthPx = (capsuleWidthDp * density).roundToInt()
        val capsuleHeightPx = (capsuleHeightDp * density).roundToInt()

        val windowWidthPx = (capsuleWidthPx + shadowInsetPx * 2).coerceAtMost(profile.screenWidthPx)
        val windowHeightPx = (capsuleHeightPx + shadowInsetPx * 2).coerceAtMost(profile.screenHeightPx)

        val horizontalOffsetPx = (appearance.horizontalOffsetDp * density).roundToInt()
        val verticalOffsetPx = (appearance.verticalOffsetDp * density).roundToInt()
        val cameraMarginPx = (appearance.cameraMarginDp * density).roundToInt()

        val cutout = profile.cutoutGeometry
        val desiredCenterX = cutout.centerXPx + horizontalOffsetPx
        val rawX = desiredCenterX - windowWidthPx / 2
        val edgeMarginPx = (4f * density).roundToInt()
        val maxX = (profile.screenWidthPx - windowWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val clampedX = rawX.coerceIn(edgeMarginPx, maxX)

        val compactHeightPx = (appearance.heightDp.coerceAtLeast(profile.recommendedCompactHeightDp) * density).roundToInt()
        val anchorTopPx = when (targetMode) {
            CapsuleDisplayMode.COMPACT, CapsuleDisplayMode.MINIMIZED -> {
                (cutout.centerYPx - capsuleHeightPx / 2 + verticalOffsetPx)
            }
            CapsuleDisplayMode.TEMPORARY_NOTIFICATION, CapsuleDisplayMode.EXPANDED -> {
                val baseTop = (cutout.centerYPx - compactHeightPx / 2 - cameraMarginPx / 2).coerceAtLeast(2)
                baseTop + verticalOffsetPx
            }
            CapsuleDisplayMode.HIDDEN -> 0
        }

        val rawY = anchorTopPx - shadowInsetPx
        val maxY = (profile.screenHeightPx - windowHeightPx - edgeMarginPx).coerceAtLeast(0)
        val clampedY = rawY.coerceIn(0, maxY)

        return OverlayWindowBounds(
            xPx = clampedX,
            yPx = clampedY,
            widthPx = windowWidthPx,
            heightPx = windowHeightPx,
            capsuleWidthDp = capsuleWidthDp,
            capsuleHeightDp = capsuleHeightDp,
            cornerRadiusDp = cornerRadiusDp,
            shadowInsetPx = shadowInsetPx
        )
    }
}
