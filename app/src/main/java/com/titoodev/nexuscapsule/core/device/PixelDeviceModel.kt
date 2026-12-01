package com.titoodev.nexuscapsule.core.device

/**
 * Hardware baseline profiles for prioritized Google Pixel devices and generic fallback.
 *
 * These baselines NEVER override real runtime [android.view.WindowMetrics] or
 * [android.view.DisplayCutout] measurements; they provide calibrated camera ring
 * fallback estimates and ergonomic padding tuning per Pixel generation.
 */
enum class PixelDeviceModel(
    val displayName: String,
    val codeNames: Set<String>,
    val modelTokens: Set<String>,
    val nominalWidthPx: Int,
    val nominalHeightPx: Int,
    val nominalDensityDpi: Int,
    val fallbackCutoutWidthDp: Float,
    val fallbackCutoutHeightDp: Float,
    val fallbackCutoutTopMarginDp: Float,
    val recommendedHorizontalPaddingDp: Float,
    val recommendedVerticalPaddingDp: Float
) {
    PIXEL_7_PRO(
        displayName = "Google Pixel 7 Pro",
        codeNames = setOf("cheetah"),
        modelTokens = setOf("pixel 7 pro"),
        nominalWidthPx = 1440,
        nominalHeightPx = 3120,
        nominalDensityDpi = 512,
        fallbackCutoutWidthDp = 24f,
        fallbackCutoutHeightDp = 24f,
        fallbackCutoutTopMarginDp = 10f,
        recommendedHorizontalPaddingDp = 12f,
        recommendedVerticalPaddingDp = 3.5f
    ),
    PIXEL_9_PRO_XL(
        displayName = "Google Pixel 9 Pro XL",
        codeNames = setOf("komodo"),
        modelTokens = setOf("pixel 9 pro xl"),
        nominalWidthPx = 1344,
        nominalHeightPx = 2992,
        nominalDensityDpi = 486,
        fallbackCutoutWidthDp = 26f,
        fallbackCutoutHeightDp = 26f,
        fallbackCutoutTopMarginDp = 12f,
        recommendedHorizontalPaddingDp = 14f,
        recommendedVerticalPaddingDp = 3.5f
    ),
    PIXEL_10_PRO(
        displayName = "Google Pixel 10 Pro",
        codeNames = setOf("blazer", "mustang"),
        modelTokens = setOf("pixel 10 pro"),
        nominalWidthPx = 1280,
        nominalHeightPx = 2856,
        nominalDensityDpi = 495,
        fallbackCutoutWidthDp = 25f,
        fallbackCutoutHeightDp = 25f,
        fallbackCutoutTopMarginDp = 11f,
        recommendedHorizontalPaddingDp = 13f,
        recommendedVerticalPaddingDp = 3.5f
    ),
    OTHER_PIXEL(
        displayName = "Google Pixel",
        codeNames = emptySet(),
        modelTokens = setOf("pixel"),
        nominalWidthPx = 1080,
        nominalHeightPx = 2400,
        nominalDensityDpi = 420,
        fallbackCutoutWidthDp = 24f,
        fallbackCutoutHeightDp = 24f,
        fallbackCutoutTopMarginDp = 10f,
        recommendedHorizontalPaddingDp = 12f,
        recommendedVerticalPaddingDp = 3.5f
    ),
    GENERIC_ANDROID(
        displayName = "Generic Android Device",
        codeNames = emptySet(),
        modelTokens = emptySet(),
        nominalWidthPx = 1080,
        nominalHeightPx = 2400,
        nominalDensityDpi = 420,
        fallbackCutoutWidthDp = 24f,
        fallbackCutoutHeightDp = 24f,
        fallbackCutoutTopMarginDp = 10f,
        recommendedHorizontalPaddingDp = 12f,
        recommendedVerticalPaddingDp = 3.5f
    );

    companion object {
        fun fromBuild(
            manufacturer: String,
            model: String,
            device: String
        ): PixelDeviceModel {
            val normalizedManufacturer = manufacturer.trim().lowercase()
            val normalizedModel = model.trim().lowercase()
            val normalizedDevice = device.trim().lowercase()

            val specificModels = listOf(PIXEL_10_PRO, PIXEL_9_PRO_XL, PIXEL_7_PRO)
            for (candidate in specificModels) {
                if (normalizedDevice in candidate.codeNames ||
                    candidate.modelTokens.any { token -> normalizedModel.contains(token) }
                ) {
                    return candidate
                }
            }

            if (normalizedManufacturer == "google" || normalizedModel.contains("pixel")) {
                return OTHER_PIXEL
            }

            return GENERIC_ANDROID
        }
    }
}
