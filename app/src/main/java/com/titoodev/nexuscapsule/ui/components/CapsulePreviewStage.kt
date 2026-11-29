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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleStyle
import com.titoodev.nexuscapsule.domain.model.ColorSource
import com.titoodev.nexuscapsule.ui.state.PreviewScenario

/**
 * Interactive design preview stage that renders the capsule over a calibrated representation
 * of the active Google Pixel status bar and punch-hole camera cutout using live preferences.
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

    val capsuleBackgroundTarget = when (preferences.colors.colorSource) {
        ColorSource.CUSTOM -> Color(preferences.colors.customBackgroundArgb)
        ColorSource.DYNAMIC_MATERIAL_YOU -> MaterialTheme.colorScheme.inverseSurface
        ColorSource.WALLPAPER_ADAPTIVE -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val capsuleTextTarget = when (preferences.colors.colorSource) {
        ColorSource.CUSTOM -> Color(preferences.colors.customTextArgb)
        ColorSource.DYNAMIC_MATERIAL_YOU -> MaterialTheme.colorScheme.inverseOnSurface
        ColorSource.WALLPAPER_ADAPTIVE -> MaterialTheme.colorScheme.onSurface
    }
    val capsuleAccentTarget = when (preferences.colors.colorSource) {
        ColorSource.CUSTOM -> Color(preferences.colors.customAccentArgb)
        ColorSource.DYNAMIC_MATERIAL_YOU -> MaterialTheme.colorScheme.primary
        ColorSource.WALLPAPER_ADAPTIVE -> MaterialTheme.colorScheme.tertiary
    }

    val capsuleBg by animateColorAsState(capsuleBackgroundTarget, tween(animConfig.durationMs), label = "bg")
    val capsuleFg by animateColorAsState(capsuleTextTarget, tween(animConfig.durationMs), label = "fg")
    val capsuleAccent by animateColorAsState(capsuleAccentTarget, tween(animConfig.durationMs), label = "accent")

    val stageHeight = if (displayMode == CapsuleDisplayMode.EXPANDED) 264.dp else 132.dp
    val animatedStageHeight by animateDpAsState(stageHeight, springDpSpec, label = "stageHeight")

    val cutoutSizeDp = (deviceProfile?.cutoutGeometry?.heightDp ?: 24f).coerceIn(18f, 30f).dp
    val cutoutTopDp = (deviceProfile?.cutoutGeometry?.topDp ?: 10f).coerceIn(6f, 20f).dp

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
                val elevation = if (appearance.showShadow) appearance.shadowElevationDp.dp else 0.dp

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = appearance.horizontalOffsetDp.dp, y = topPosition)
                        .width(animatedWidth)
                        .height(animatedHeight)
                        .alpha(animatedAlpha)
                        .shadow(elevation = elevation, shape = shape, clip = false)
                        .clip(shape)
                        .background(capsuleBg)
                        .then(
                            if (appearance.showBorder) {
                                Modifier.border(
                                    width = appearance.borderWidthDp.dp,
                                    color = capsuleFg.copy(alpha = appearance.borderAlpha),
                                    shape = shape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onToggleExpand() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                MinimizedCapsuleContent(
                                    scenario = currentScenario,
                                    accentColor = capsuleAccent,
                                    iconSize = (appearance.iconSizeDp * 0.8f).dp
                                )
                            }
                            CapsuleDisplayMode.COMPACT -> {
                                CompactCapsuleContent(
                                    scenario = currentScenario,
                                    style = appearance.style,
                                    fgColor = capsuleFg,
                                    accentColor = capsuleAccent,
                                    iconSize = appearance.iconSizeDp.dp,
                                    textSizeSp = appearance.textSizeSp,
                                    animateWaves = animConfig.enableMediaWaveAnimation
                                )
                            }
                            CapsuleDisplayMode.TEMPORARY_NOTIFICATION -> {
                                TemporaryNotificationCapsuleContent(
                                    scenario = currentScenario,
                                    fgColor = capsuleFg,
                                    accentColor = capsuleAccent,
                                    iconSize = appearance.iconSizeDp.dp,
                                    textSizeSp = appearance.textSizeSp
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
                    .background(Color(0xFF06070A))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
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
private fun MinimizedCapsuleContent(
    scenario: PreviewScenario,
    accentColor: Color,
    iconSize: Dp
) {
    val icon = when (scenario) {
        PreviewScenario.IDLE -> Icons.Rounded.BatteryChargingFull
        PreviewScenario.MEDIA -> Icons.Rounded.MusicNote
        PreviewScenario.NOTIFICATION -> Icons.Rounded.NotificationsActive
        PreviewScenario.DOWNLOAD -> Icons.Rounded.Download
        PreviewScenario.QUICK_CONTROLS -> Icons.Rounded.FlashlightOn
    }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun CompactCapsuleContent(
    scenario: PreviewScenario,
    style: CapsuleStyle,
    fgColor: Color,
    accentColor: Color,
    iconSize: Dp,
    textSizeSp: Float,
    animateWaves: Boolean
) {
    if (style == CapsuleStyle.CIRCULAR) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(iconSize)
        )
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (scenario) {
            PreviewScenario.IDLE -> {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = "92%",
                    color = fgColor,
                    fontSize = textSizeSp.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            PreviewScenario.MEDIA -> {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                if (animateWaves) {
                    AnimatedAudioBars(color = accentColor)
                } else {
                    Text(
                        text = "Play",
                        color = fgColor,
                        fontSize = textSizeSp.sp,
                        maxLines = 1
                    )
                }
            }
            PreviewScenario.NOTIFICATION -> {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = "Nuevo",
                    color = fgColor,
                    fontSize = textSizeSp.sp,
                    maxLines = 1
                )
            }
            PreviewScenario.DOWNLOAD -> {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = "68%",
                    color = fgColor,
                    fontSize = textSizeSp.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            PreviewScenario.QUICK_CONTROLS -> {
                Icon(
                    imageVector = Icons.Rounded.FlashlightOn,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = "Panel",
                    color = fgColor,
                    fontSize = textSizeSp.sp
                )
            }
        }
    }
}

@Composable
private fun TemporaryNotificationCapsuleContent(
    scenario: PreviewScenario,
    fgColor: Color,
    accentColor: Color,
    iconSize: Dp,
    textSizeSp: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = accentColor.copy(alpha = 0.2f),
            shape = CircleShape,
            modifier = Modifier.size(iconSize + 8.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when (scenario) {
                        PreviewScenario.DOWNLOAD -> Icons.Rounded.Download
                        PreviewScenario.MEDIA -> Icons.Rounded.MusicNote
                        else -> Icons.Rounded.NotificationsActive
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when (scenario) {
                    PreviewScenario.MEDIA -> "Reproduciendo en Spotify"
                    PreviewScenario.DOWNLOAD -> "Descargando actualización.apk"
                    PreviewScenario.QUICK_CONTROLS -> "Linterna activada"
                    else -> "Mensaje entrante"
                },
                color = fgColor,
                fontSize = textSizeSp.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Vista previa de diseño en Fase 2",
                color = fgColor.copy(alpha = 0.72f),
                fontSize = (textSizeSp - 2f).coerceAtLeast(10f).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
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
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(26.dp)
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
                            text = "M83 • Vista previa multimedia",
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
                            Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(20.dp))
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
                            text = "Las acciones reales y RemoteInput se conectarán en Fase 6.",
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
