package com.titoodev.nexuscapsule.core.overlay

import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.domain.model.AppearancePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleActivity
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
        val safeMargin = cameraMarginDp.coerceAtLeast(3f)
        val clearanceWidthDp = (cutoutWidthDp + 2 * safeMargin).coerceAtLeast(30f)
        val availableWingWidthDp = ((capsuleWidthDp - clearanceWidthDp) / 2f).coerceAtLeast(14f)
        return CompactWingsGeometry(
            clearanceWidthDp = clearanceWidthDp,
            leftWingWidthDp = availableWingWidthDp,
            rightWingWidthDp = availableWingWidthDp
        )
    }

    fun calculateTargetDimensions(
        appearance: AppearancePreferences,
        targetMode: CapsuleDisplayMode,
        activeActivity: CapsuleActivity?,
        profile: DeviceProfile
    ): Pair<Float, Float> {
        val maxAvailableWidthDp = (profile.screenWidthDp - 16f).coerceAtLeast(120f)

        if (targetMode == CapsuleDisplayMode.HIDDEN) {
            return 0f to 0f
        }

        // Uniform compact height directly respecting appearance.heightDp (default 36dp)
        val uniformCompactHeightDp = appearance.heightDp.coerceAtLeast(profile.recommendedCompactHeightDp)

        if (targetMode == CapsuleDisplayMode.MINIMIZED) {
            // Ultra-compact minimized mode: very small, discrete width (~96dp - 104dp)
            val minWidth = (profile.cutoutGeometry.widthDp + appearance.cameraMarginDp * 2f + 32f)
                .coerceIn(88f, 110f)
            return minWidth to uniformCompactHeightDp
        }

        if (targetMode == CapsuleDisplayMode.COMPACT) {
            val compactWidth = when (appearance.style) {
                CapsuleStyle.CIRCULAR -> uniformCompactHeightDp
                CapsuleStyle.MINIMALIST -> (appearance.widthDp * 0.82f).coerceAtLeast(profile.recommendedMinWidthDp)
                CapsuleStyle.EXTENDED -> (appearance.widthDp * 1.08f)
                CapsuleStyle.INTERACTIVE_BAR -> (appearance.widthDp * 1.15f)
                CapsuleStyle.CLASSIC -> appearance.widthDp.coerceAtLeast(profile.recommendedMinWidthDp)
            }.coerceAtMost(maxAvailableWidthDp)
            return compactWidth to uniformCompactHeightDp
        }

        if (targetMode == CapsuleDisplayMode.TEMPORARY_NOTIFICATION) {
            val notifWidth = (appearance.widthDp * 1.02f)
                .coerceIn(profile.recommendedMinWidthDp, maxAvailableWidthDp)
            return notifWidth to uniformCompactHeightDp
        }

        // Expanded Mode: Less wide (~248dp - 260dp) & ultra-sleek height (~76dp for media, ~58dp for notifications)
        val scaleX = (appearance.expandedWidthDp / 290f).coerceIn(0.85f, 1.10f)
        val scaleY = (appearance.expandedHeightDp / 100f).coerceIn(0.85f, 1.10f)

        val (baseW, baseH) = when (activeActivity) {
            is CapsuleActivity.MediaActivity -> 252f to 76f
            is CapsuleActivity.NotificationActivity -> {
                val len = activeActivity.text.length
                val h = if (len > 50) 64f else 54f
                248f to h
            }
            is CapsuleActivity.DownloadActivity -> 248f to 56f
            is CapsuleActivity.TimerActivity -> 240f to 58f
            is CapsuleActivity.CallActivity -> 248f to 60f
            is CapsuleActivity.BatteryActivity -> 236f to 52f
            is CapsuleActivity.SystemControlActivity -> 240f to 54f
            null -> 248f to 58f
        }

        val adaptiveWidth = (baseW * scaleX).coerceAtMost(maxAvailableWidthDp)
        val adaptiveHeight = (baseH * scaleY).coerceAtMost(profile.screenHeightDp * 0.35f)

        return adaptiveWidth to adaptiveHeight
    }

    fun calculateWindowBounds(
        profile: DeviceProfile,
        appearance: AppearancePreferences,
        targetMode: CapsuleDisplayMode,
        activeActivity: CapsuleActivity? = null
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
        val (capsuleWidthDp, capsuleHeightDp) = calculateTargetDimensions(
            appearance = appearance,
            targetMode = targetMode,
            activeActivity = activeActivity,
            profile = profile
        )

        val cornerRadiusDp = when {
            appearance.style == CapsuleStyle.CIRCULAR && targetMode == CapsuleDisplayMode.COMPACT -> capsuleHeightDp / 2f
            targetMode == CapsuleDisplayMode.EXPANDED -> (appearance.cornerRadiusDp + 2f).coerceAtMost(22f)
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
            CapsuleDisplayMode.COMPACT, CapsuleDisplayMode.MINIMIZED, CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> {
                (cutout.centerYPx - capsuleHeightPx / 2 + verticalOffsetPx).coerceAtLeast(0)
            }
            CapsuleDisplayMode.EXPANDED -> {
                val baseTop = (cutout.centerYPx - compactHeightPx / 2 - cameraMarginPx / 2).coerceAtLeast(0)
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
