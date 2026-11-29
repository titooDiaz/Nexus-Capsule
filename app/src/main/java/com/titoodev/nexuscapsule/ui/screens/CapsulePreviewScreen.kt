package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.ui.components.CapsulePreviewStage
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.state.MainUiState
import com.titoodev.nexuscapsule.ui.state.PreviewScenario
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapsulePreviewScreen(
    uiState: MainUiState,
    contentPadding: PaddingValues,
    onSelectMode: (CapsuleDisplayMode) -> Unit,
    onSelectScenario: (PreviewScenario) -> Unit
) {
    val prefs = uiState.preferences

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Vista previa de la cápsula",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Simula estados y escenarios visuales con tu geometría Pixel real.",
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
                onToggleExpand = {
                    onSelectMode(nextPreviewModeOnTap(uiState.previewMode))
                }
            )
        }

        item {
            NexusSectionCard(
                title = "Estado de visualización",
                subtitle = "Comprueba las transiciones de tamaño y forma",
                icon = Icons.Rounded.Animation
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val modes = listOf(
                        CapsuleDisplayMode.COMPACT to "Compacto",
                        CapsuleDisplayMode.TEMPORARY_NOTIFICATION to "Notificación",
                        CapsuleDisplayMode.EXPANDED to "Expandido",
                        CapsuleDisplayMode.MINIMIZED to "Minimizado",
                        CapsuleDisplayMode.HIDDEN to "Oculto"
                    )
                    modes.forEach { (mode, label) ->
                        FilterChip(
                            selected = uiState.previewMode == mode,
                            onClick = { onSelectMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        item {
            NexusSectionCard(
                title = "Escenario de contenido",
                subtitle = "Evalúa cómo se adapta el contenido dentro de la cápsula",
                icon = Icons.Rounded.Tune
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewScenario.entries.forEach { scenario ->
                        FilterChip(
                            selected = uiState.previewScenario == scenario,
                            onClick = { onSelectScenario(scenario) },
                            label = { Text(scenario.label) }
                        )
                    }
                }
            }
        }

        item {
            val anim = prefs.animations.resolve()
            NexusSectionCard(
                title = "Parámetros aplicados",
                subtitle = "Valores activos en DataStore"
            ) {
                Text(
                    text = "Estilo: ${prefs.appearance.style.label} • " +
                        "Compacta: ${prefs.appearance.widthDp.roundToInt()}×${prefs.appearance.heightDp.roundToInt()} dp • " +
                        "Radio: ${prefs.appearance.cornerRadiusDp.roundToInt()} dp\n" +
                        "Animación: ${prefs.animations.preset.label} " +
                        "(damping=${"%.2f".format(anim.dampingRatio)}, stiffness=${anim.stiffness.roundToInt()})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
