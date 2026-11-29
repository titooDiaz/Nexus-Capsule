package com.titoodev.nexuscapsule.core.animations

import kotlinx.serialization.Serializable

@Serializable
enum class AnimationPreset(
    val label: String,
    val defaultDampingRatio: Float,
    val defaultStiffness: Float,
    val defaultDurationMs: Int
) {
    EXPRESSIVE_SPRING(
        label = "Material 3 Expressive",
        defaultDampingRatio = 0.72f,
        defaultStiffness = 380f,
        defaultDurationMs = 340
    ),
    PIXEL_FLUID(
        label = "Pixel Fluid",
        defaultDampingRatio = 0.80f,
        defaultStiffness = 440f,
        defaultDurationMs = 280
    ),
    SNAPPY(
        label = "Snappy",
        defaultDampingRatio = 0.88f,
        defaultStiffness = 620f,
        defaultDurationMs = 200
    ),
    GENTLE(
        label = "Gentle",
        defaultDampingRatio = 0.78f,
        defaultStiffness = 260f,
        defaultDurationMs = 420
    ),
    REDUCED_MOTION(
        label = "Reduced Motion",
        defaultDampingRatio = 1.0f,
        defaultStiffness = 900f,
        defaultDurationMs = 120
    )
}

data class ResolvedAnimationConfig(
    val dampingRatio: Float,
    val stiffness: Float,
    val durationMs: Int,
    val enableMediaWaveAnimation: Boolean
)
