package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.core.animations.AnimationPreset
import com.titoodev.nexuscapsule.domain.model.AnimationPreferences
import com.titoodev.nexuscapsule.domain.model.AppearancePreferences
import com.titoodev.nexuscapsule.domain.model.CapsuleStyle
import com.titoodev.nexuscapsule.domain.model.ColorPreferences
import com.titoodev.nexuscapsule.domain.model.ColorSource
import com.titoodev.nexuscapsule.domain.model.ThemeMode
import com.titoodev.nexuscapsule.ui.components.CapsulePreviewStage
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.components.NexusSliderRow
import com.titoodev.nexuscapsule.ui.components.NexusSwitchRow
import com.titoodev.nexuscapsule.ui.state.MainUiState
import kotlin.math.roundToInt

private data class AccentOption(val label: String, val bgArgb: Long, val textArgb: Long, val accentArgb: Long)

private val CustomPalettePresets = listOf(
    AccentOption("Pure Black", 0xFF000000L, 0xFFFFFFFFL, 0xFFFFFFFFL),
    AccentOption("Obsidian Stealth", 0xFF0A0A0AL, 0xFFFFFFFFL, 0xFFA0A0A0L),
    AccentOption("Deep Charcoal", 0xFF141414L, 0xFFFFFFFFL, 0xFFE0E0E0L),
    AccentOption("Graphite Dark", 0xFF1E1E1EL, 0xFFFFFFFFL, 0xFFD4D4D4L),
    AccentOption("High Contrast", 0xFF000000L, 0xFFFFFFFFL, 0xFF242424L)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationScreen(
    uiState: MainUiState,
    contentPadding: PaddingValues,
    onUpdateAppearance: ((AppearancePreferences) -> AppearancePreferences) -> Unit,
    onUpdateColors: ((ColorPreferences) -> ColorPreferences) -> Unit,
    onUpdateAnimations: ((AnimationPreferences) -> AnimationPreferences) -> Unit,
    onTogglePreviewExpand: () -> Unit,
    onResetDefaults: () -> Unit
) {
    val prefs = uiState.preferences
    val appearance = prefs.appearance
    val colors = prefs.colors
    val animations = prefs.animations
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Restaurar valores predeterminados") },
            text = { Text("Se restablecerán dimensiones, colores, animaciones, gestos y prioridades a su configuración inicial.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetDefaults()
                        showResetDialog = false
                    }
                ) {
                    Text("Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Personalización",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Todos los ajustes se guardan automáticamente en DataStore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            CapsulePreviewStage(
                preferences = prefs,
                deviceProfile = uiState.deviceProfile,
                displayMode = uiState.previewMode,
                scenario = uiState.previewScenario,
                onToggleExpand = onTogglePreviewExpand
            )
        }

        // Style Presets
        item {
            NexusSectionCard(
                title = "Estilo de cápsula",
                icon = Icons.Rounded.Style
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CapsuleStyle.entries.forEach { style ->
                        FilterChip(
                            selected = appearance.style == style,
                            onClick = { onUpdateAppearance { it.copy(style = style) } },
                            label = { Text(style.label) }
                        )
                    }
                }
            }
        }

        // Dimensions & Position
        item {
            NexusSectionCard(
                title = "Dimensiones y posición",
                subtitle = "Ajuste fino respecto al agujero de cámara",
                icon = Icons.Rounded.AspectRatio
            ) {
                NexusSliderRow(
                    label = "Ancho compacto",
                    value = appearance.widthDp,
                    valueRange = 100f..260f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(widthDp = value) } }
                )
                NexusSliderRow(
                    label = "Alto compacto",
                    value = appearance.heightDp,
                    valueRange = 28f..60f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(heightDp = value) } }
                )
                NexusSliderRow(
                    label = "Ancho expandido",
                    value = appearance.expandedWidthDp,
                    valueRange = 240f..380f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(expandedWidthDp = value) } }
                )
                NexusSliderRow(
                    label = "Alto expandido",
                    value = appearance.expandedHeightDp,
                    valueRange = 130f..250f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(expandedHeightDp = value) } }
                )
                NexusSliderRow(
                    label = "Radio de esquinas",
                    value = appearance.cornerRadiusDp,
                    valueRange = 8f..42f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(cornerRadiusDp = value) } }
                )
                NexusSliderRow(
                    label = "Posición horizontal",
                    value = appearance.horizontalOffsetDp,
                    valueRange = -48f..48f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(horizontalOffsetDp = value) } }
                )
                NexusSliderRow(
                    label = "Posición vertical",
                    value = appearance.verticalOffsetDp,
                    valueRange = -12f..32f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(verticalOffsetDp = value) } }
                )
                NexusSliderRow(
                    label = "Margen cámara",
                    value = appearance.cameraMarginDp,
                    valueRange = 0f..24f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(cameraMarginDp = value) } }
                )
                NexusSliderRow(
                    label = "Opacidad",
                    value = appearance.alpha,
                    valueRange = 0.55f..1f,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(alpha = value) } }
                )
                NexusSliderRow(
                    label = "Tamaño de iconos",
                    value = appearance.iconSizeDp,
                    valueRange = 14f..28f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(iconSizeDp = value) } }
                )
                NexusSliderRow(
                    label = "Tamaño de texto",
                    value = appearance.textSizeSp,
                    valueRange = 10f..18f,
                    valueFormatter = { "${it.roundToInt()} sp" },
                    onValueChange = { value -> onUpdateAppearance { it.copy(textSizeSp = value) } }
                )
                NexusSwitchRow(
                    title = "Borde sutil",
                    checked = appearance.showBorder,
                    onCheckedChange = { checked -> onUpdateAppearance { it.copy(showBorder = checked) } }
                )
                if (appearance.showBorder) {
                    NexusSliderRow(
                        label = "Grosor de borde",
                        value = appearance.borderWidthDp,
                        valueRange = 0.5f..3f,
                        valueFormatter = { "${"%.1f".format(it)} dp" },
                        onValueChange = { value -> onUpdateAppearance { it.copy(borderWidthDp = value) } }
                    )
                }
                NexusSwitchRow(
                    title = "Sombra y profundidad",
                    checked = appearance.showShadow,
                    onCheckedChange = { checked -> onUpdateAppearance { it.copy(showShadow = checked) } }
                )
            }
        }

        // Colors & Theme
        item {
            NexusSectionCard(
                title = "Colores y tema",
                icon = Icons.Rounded.ColorLens
            ) {
                Text(
                    text = "Modo de tema",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = colors.themeMode == mode,
                            onClick = { onUpdateColors { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Text(
                    text = "Fuente de color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ColorSource.entries.forEach { source ->
                        FilterChip(
                            selected = colors.colorSource == source,
                            onClick = { onUpdateColors { it.copy(colorSource = source) } },
                            label = { Text(source.label) }
                        )
                    }
                }

                if (colors.colorSource == ColorSource.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CustomPalettePresets.forEach { preset ->
                            val selected = colors.customBackgroundArgb == preset.bgArgb &&
                                colors.customAccentArgb == preset.accentArgb
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.bgArgb))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) {
                                            Color(preset.accentArgb)
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateColors {
                                            it.copy(
                                                customBackgroundArgb = preset.bgArgb,
                                                customTextArgb = preset.textArgb,
                                                customAccentArgb = preset.accentArgb
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.accentArgb))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animations
        item {
            NexusSectionCard(
                title = "Animaciones",
                icon = Icons.Rounded.Animation
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimationPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = animations.preset == preset,
                            onClick = { onUpdateAnimations { it.copy(preset = preset) } },
                            label = { Text(preset.label) }
                        )
                    }
                }
                NexusSliderRow(
                    label = "Velocidad de transición",
                    value = animations.speedMultiplier,
                    valueRange = 0.5f..1.8f,
                    valueFormatter = { "${"%.1f".format(it)}×" },
                    onValueChange = { value -> onUpdateAnimations { it.copy(speedMultiplier = value) } }
                )
                NexusSliderRow(
                    label = "Rebote (Spring)",
                    value = animations.bounceFactor,
                    valueRange = 0.6f..1.35f,
                    valueFormatter = { "%.2f".format(it) },
                    onValueChange = { value -> onUpdateAnimations { it.copy(bounceFactor = value) } }
                )
                NexusSwitchRow(
                    title = "Ondas de audio en reproducción",
                    checked = animations.enableMediaWaveAnimation,
                    onCheckedChange = { checked ->
                        onUpdateAnimations { it.copy(enableMediaWaveAnimation = checked) }
                    }
                )
            }
        }

        // Restore Defaults
        item {
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Text(
                    text = "  Restaurar valores predeterminados",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
