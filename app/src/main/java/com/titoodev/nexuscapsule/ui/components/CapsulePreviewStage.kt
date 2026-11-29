package com.titoodev.nexuscapsule.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.core.overlay.OverlayGeometryCalculator
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleStyle
import com.titoodev.nexuscapsule.ui.state.PreviewScenario

/**
 * Interactive design preview stage that renders the pure black capsule over a calibrated
 * representation of the active Google Pixel status bar and punch-hole camera cutout.
 */
@Composable
fun CapsulePreviewStage(
    preferences: CapsulePreferences,
    deviceProfile: DeviceProfile?,
    displayMode: CapsuleDisplayMode,
    scenario: PreviewScenario,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animConfig = preferences.animations.resolve()
    val springDpSpec = spring<Dp>(
        dampingRatio = animConfig.dampingRatio,
        stiffness = animConfig.stiffness
    )
    val springFloatSpec = spring<Float>(
        dampingRatio = animConfig.dampingRatio,
        stiffness = animConfig.stiffness
    )

    val appearance = preferences.appearance
    val baseTargetWidth = when (displayMode) {
        CapsuleDisplayMode.HIDDEN -> 0.dp
        CapsuleDisplayMode.MINIMIZED -> 58.dp
        CapsuleDisplayMode.COMPACT -> when (appearance.style) {
            CapsuleStyle.CIRCULAR -> appearance.heightDp.dp
            CapsuleStyle.MINIMALIST -> (appearance.widthDp * 0.85f).dp
            CapsuleStyle.EXTENDED -> (appearance.widthDp * 1.25f).dp
            CapsuleStyle.INTERACTIVE_BAR -> (appearance.widthDp * 1.4f).dp
            CapsuleStyle.CLASSIC -> appearance.widthDp.dp
        }
        CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> (appearance.widthDp * 1.55f).coerceAtMost(310f).dp
        CapsuleDisplayMode.EXPANDED -> appearance.expandedWidthDp.coerceAtMost(348f).dp
    }

    val baseTargetHeight = when (displayMode) {
        CapsuleDisplayMode.HIDDEN -> 0.dp
        CapsuleDisplayMode.MINIMIZED -> 28.dp
        CapsuleDisplayMode.COMPACT -> appearance.heightDp.dp
        CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> (appearance.heightDp + 16f).coerceAtLeast(48f).dp
        CapsuleDisplayMode.EXPANDED -> appearance.expandedHeightDp.coerceAtMost(210f).dp
    }

    val targetCorner = when {
        appearance.style == CapsuleStyle.CIRCULAR && displayMode == CapsuleDisplayMode.COMPACT -> 50.dp
        displayMode == CapsuleDisplayMode.EXPANDED -> (appearance.cornerRadiusDp + 6f).dp
        else -> appearance.cornerRadiusDp.dp
    }

    val animatedWidth by animateDpAsState(
        targetValue = baseTargetWidth,
        animationSpec = springDpSpec,
        label = "capsuleWidth"
    )
    val animatedHeight by animateDpAsState(
        targetValue = baseTargetHeight,
        animationSpec = springDpSpec,
        label = "capsuleHeight"
    )
    val animatedCorner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = springDpSpec,
        label = "capsuleCorner"
    )
    val animatedAlpha by animateFloatAsState(
        targetValue = if (displayMode == CapsuleDisplayMode.HIDDEN) 0f else appearance.alpha,
        animationSpec = springFloatSpec,
        label = "capsuleAlpha"
    )

    // Pure Black container identity for the floating capsule
    val capsuleBg by animateColorAsState(Color(0xFF000000), tween(animConfig.durationMs), label = "bg")
    val capsuleFg by animateColorAsState(Color(0xFFFFFFFF), tween(animConfig.durationMs), label = "fg")
    val capsuleAccentTarget = if (preferences.colors.customAccentArgb != 0xFFFFFFFFL) {
        Color(preferences.colors.customAccentArgb)
    } else {
        Color(0xFFFFFFFF)
    }
    val capsuleAccent by animateColorAsState(capsuleAccentTarget, tween(animConfig.durationMs), label = "accent")

    val stageHeight = if (displayMode == CapsuleDisplayMode.EXPANDED) 264.dp else 132.dp
    val animatedStageHeight by animateDpAsState(stageHeight, springDpSpec, label = "stageHeight")

    val cutoutSizeDp = (deviceProfile?.cutoutGeometry?.heightDp ?: 24f).coerceIn(18f, 30f).dp
    val cutoutTopDp = (deviceProfile?.cutoutGeometry?.topDp ?: 10f).coerceIn(6f, 20f).dp

    val wings = OverlayGeometryCalculator.calculateCompactWings(
        capsuleWidthDp = animatedWidth.value,
        cutoutWidthDp = cutoutSizeDp.value,
        cameraMarginDp = appearance.cameraMarginDp.coerceAtLeast(6f)
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedStageHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )
                )
        ) {
            // Simulated Pixel Status Bar indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "21:04",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "5G",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Capsule Container anchored relative to front camera cutout
            if (animatedWidth > 1.dp && animatedHeight > 1.dp) {
                val topPosition = (cutoutTopDp - appearance.cameraMarginDp.dp * 0.25f + appearance.verticalOffsetDp.dp)
                    .coerceAtLeast(4.dp)
                val shape = RoundedCornerShape(animatedCorner)

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = appearance.horizontalOffsetDp.dp, y = topPosition)
                        .width(animatedWidth)
                        .height(animatedHeight)
                        .alpha(animatedAlpha)
                        .clip(shape)
                        .background(capsuleBg)
                        .clickable { onToggleExpand() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = Pair(displayMode, scenario),
                        transitionSpec = {
                            fadeIn(tween(animConfig.durationMs / 2)) togetherWith
                                fadeOut(tween(animConfig.durationMs / 2))
                        },
                        label = "capsuleContent"
                    ) { (mode, currentScenario) ->
                        when (mode) {
                            CapsuleDisplayMode.HIDDEN -> Unit
                            CapsuleDisplayMode.MINIMIZED -> {
                                PreviewCompactWingsRow(
                                    leftWingWidthDp = wings.leftWingWidthDp,
                                    clearanceWidthDp = wings.clearanceWidthDp,
                                    rightWingWidthDp = wings.rightWingWidthDp,
                                    leftContent = {
                                        Icon(
                                            imageVector = scenarioIcon(currentScenario),
                                            contentDescription = null,
                                            tint = capsuleAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    rightContent = {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(capsuleAccent)
                                        )
                                    }
                                )
                            }
                            CapsuleDisplayMode.COMPACT -> {
                                PreviewCompactWingsRow(
                                    leftWingWidthDp = wings.leftWingWidthDp,
                                    clearanceWidthDp = wings.clearanceWidthDp,
                                    rightWingWidthDp = wings.rightWingWidthDp,
                                    leftContent = {
                                        Icon(
                                            imageVector = scenarioIcon(currentScenario),
                                            contentDescription = null,
                                            tint = capsuleAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    rightContent = {
                                        when (currentScenario) {
                                            PreviewScenario.MEDIA -> {
                                                if (animConfig.enableMediaWaveAnimation) {
                                                    AnimatedAudioBars(color = capsuleAccent)
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Pause,
                                                        contentDescription = null,
                                                        tint = capsuleAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            PreviewScenario.NOTIFICATION -> {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(capsuleAccent)
                                                )
                                            }
                                            PreviewScenario.DOWNLOAD -> {
                                                Text(
                                                    text = "68%",
                                                    color = capsuleFg,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            PreviewScenario.IDLE, PreviewScenario.QUICK_CONTROLS -> {
                                                Text(
                                                    text = "92%",
                                                    color = capsuleFg.copy(alpha = 0.85f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                            CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> {
                                PreviewCompactWingsRow(
                                    leftWingWidthDp = wings.leftWingWidthDp,
                                    clearanceWidthDp = wings.clearanceWidthDp,
                                    rightWingWidthDp = wings.rightWingWidthDp,
                                    leftContent = {
                                        Icon(
                                            imageVector = scenarioIcon(currentScenario),
                                            contentDescription = null,
                                            tint = capsuleAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    rightContent = {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(capsuleAccent)
                                        )
                                    }
                                )
                            }
                            CapsuleDisplayMode.EXPANDED -> {
                                ExpandedCapsuleContent(
                                    scenario = currentScenario,
                                    fgColor = capsuleFg,
                                    accentColor = capsuleAccent,
                                    iconSize = appearance.iconSizeDp.dp
                                )
                            }
                        }
                    }
                }
            }

            // Physical Front Camera Cutout Reference Indicator
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = cutoutTopDp)
                    .size(cutoutSizeDp)
                    .clip(CircleShape)
                    .background(Color(0xFF000000))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
            )

            // Bottom calibration tag
            val deviceLabel = deviceProfile?.pixelModel?.displayName ?: "Pixel Preview"
            Text(
                text = "Toca la cápsula para expandir • $deviceLabel",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun PreviewCompactWingsRow(
    leftWingWidthDp: Float,
    clearanceWidthDp: Float,
    rightWingWidthDp: Float,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.width(leftWingWidthDp.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            leftContent()
        }
        Spacer(modifier = Modifier.width(clearanceWidthDp.dp))
        Box(
            modifier = Modifier.width(rightWingWidthDp.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            rightContent()
        }
    }
}

private fun scenarioIcon(scenario: PreviewScenario): androidx.compose.ui.graphics.vector.ImageVector = when (scenario) {
    PreviewScenario.IDLE -> Icons.Rounded.BatteryChargingFull
    PreviewScenario.MEDIA -> Icons.Rounded.MusicNote
    PreviewScenario.NOTIFICATION -> Icons.Rounded.NotificationsActive
    PreviewScenario.DOWNLOAD -> Icons.Rounded.Download
    PreviewScenario.QUICK_CONTROLS -> Icons.Rounded.FlashlightOn
}

@Composable
private fun ExpandedCapsuleContent(
    scenario: PreviewScenario,
    fgColor: Color,
    accentColor: Color,
    iconSize: Dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (scenario) {
            PreviewScenario.MEDIA, PreviewScenario.IDLE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Midnight City",
                            color = fgColor,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "M83 • Spotify",
                            color = fgColor.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedAudioBars(color = accentColor)
                }
                LinearProgressIndicator(
                    progress = { 0.48f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = fgColor.copy(alpha = 0.16f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SkipPrevious, null, tint = fgColor, modifier = Modifier.size(iconSize + 4.dp))
                    Surface(
                        color = accentColor,
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Pause, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                        }
                    }
                    Icon(Icons.Rounded.SkipNext, null, tint = fgColor, modifier = Modifier.size(iconSize + 4.dp))
                }
            }
            PreviewScenario.DOWNLOAD -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Download, null, tint = accentColor, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Descarga de ejemplo (68%)",
                            color = fgColor,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "34.2 MB / 50.0 MB • 4.2 MB/s",
                            color = fgColor.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { 0.68f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = fgColor.copy(alpha = 0.18f)
                )
            }
            PreviewScenario.NOTIFICATION -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = accentColor, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notificación expandida",
                            color = fgColor,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Detalles y acciones rápidas disponibles al expandir la cápsula.",
                            color = fgColor.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2
                        )
                    }
                }
            }
            PreviewScenario.QUICK_CONTROLS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickActionPill("Linterna", Icons.Rounded.FlashlightOn, accentColor, fgColor)
                    QuickActionPill("Media", Icons.Rounded.PlayArrow, accentColor, fgColor)
                    QuickActionPill("Batería", Icons.Rounded.BatteryChargingFull, accentColor, fgColor)
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    fgColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = accentColor.copy(alpha = 0.2f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accentColor, modifier = Modifier.size(22.dp))
            }
        }
        Text(text = label, color = fgColor, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AnimatedAudioBars(color: Color) {
    val transition = rememberInfiniteTransition(label = "audioBars")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(16.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((14f * fraction).dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
