package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.domain.model.CapsuleDisplayMode
import com.titoodev.nexuscapsule.ui.components.CapsulePreviewStage
import com.titoodev.nexuscapsule.ui.components.NexusNavigationRow
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.components.NexusStatusBadge
import com.titoodev.nexuscapsule.ui.navigation.NexusRoute
import com.titoodev.nexuscapsule.ui.state.MainUiState
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    contentPadding: PaddingValues,
    onToggleCapsule: (Boolean) -> Unit,
    onTriggerOverlayTest: () -> Unit,
    onDismissOverlayRationale: () -> Unit,
    onConfirmOverlayPermission: () -> Unit,
    onTogglePreviewExpand: () -> Unit,
    onNavigate: (NexusRoute) -> Unit
) {
    val prefs = uiState.preferences
    val profile = uiState.deviceProfile
    val overlay = uiState.overlayStatus

    if (uiState.showOverlayPermissionRationale) {
        AlertDialog(
            onDismissRequest = onDismissOverlayRationale,
            title = { Text("Permiso de superposición necesario") },
            text = {
                Text(
                    "Para dibujar la cápsula interactiva alrededor de la cámara frontal sobre otras aplicaciones, concede el permiso «Mostrar sobre otras aplicaciones» en Ajustes."
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmOverlayPermission) {
                    Text("Abrir ajustes")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissOverlayRationale) {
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
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Nexus Capsule",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = profile?.pixelModel?.displayName ?: "Detectando dispositivo...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Main Activation Card
        item {
            val statusText = when {
                !prefs.capsuleEnabled -> "Desactivada"
                !uiState.overlayPermissionGranted -> "Falta permiso de superposición"
                overlay.isServiceRunning && overlay.isOverlayAttached -> "Overlay activo sobre aplicaciones"
                overlay.isServiceRunning -> "Servicio iniciado"
                else -> "Habilitada • Iniciando servicio..."
            }
            val badgeContainer = when {
                !prefs.capsuleEnabled -> MaterialTheme.colorScheme.surfaceContainerHigh
                !uiState.overlayPermissionGranted -> MaterialTheme.colorScheme.errorContainer
                overlay.isServiceRunning -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.secondaryContainer
            }
            val badgeContent = when {
                !prefs.capsuleEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                !uiState.overlayPermissionGranted -> MaterialTheme.colorScheme.onErrorContainer
                overlay.isServiceRunning -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSecondaryContainer
            }

            NexusSectionCard(
                title = "Estado de la cápsula",
                subtitle = statusText,
                icon = Icons.Rounded.Visibility,
                trailing = {
                    Switch(
                        checked = prefs.capsuleEnabled,
                        onCheckedChange = onToggleCapsule
                    )
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexusStatusBadge(
                        text = if (overlay.isServiceRunning) {
                            val count = uiState.capsuleEngineState.totalActivities
                            "Servicio activo • $count act."
                        } else if (prefs.capsuleEnabled) {
                            "Pendiente"
                        } else {
                            "En pausa"
                        },
                        containerColor = badgeContainer,
                        contentColor = badgeContent
                    )
                    if (!uiState.overlayPermissionGranted) {
                        FilledTonalButton(onClick = { onNavigate(NexusRoute.Permissions) }) {
                            Text("Conceder")
                        }
                    } else {
                        FilledTonalButton(onClick = onTriggerOverlayTest) {
                            Text("Probar flotante")
                        }
                    }
                }
                if (!overlay.lastErrorMessage.isNullOrBlank()) {
                    Text(
                        text = overlay.lastErrorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Live Interactive Design Preview
        item {
            NexusSectionCard(
                title = "Vista previa en tiempo real",
                subtitle = "Refleja tus dimensiones, colores y animaciones actuales",
                trailing = {
                    FilledTonalButton(onClick = { onNavigate(NexusRoute.CapsulePreview) }) {
                        Text("Ampliar")
                    }
                }
            ) {
                CapsulePreviewStage(
                    preferences = prefs,
                    deviceProfile = profile,
                    displayMode = uiState.previewMode,
                    scenario = uiState.previewScenario,
                    onToggleExpand = onTogglePreviewExpand
                )
            }
        }

        // Device Geometry Summary
        if (profile != null) {
            item {
                NexusSectionCard(
                    title = "Geometría detectada",
                    subtitle = "${profile.modelName} (${profile.deviceCodeName})",
                    icon = Icons.Rounded.Smartphone
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricColumn("Pantalla", "${profile.screenWidthPx}×${profile.screenHeightPx}")
                        MetricColumn("Densidad", "${profile.densityDpi} dpi")
                        MetricColumn(
                            "Cámara",
                            "${profile.cutoutGeometry.widthDp.roundToInt()}×${profile.cutoutGeometry.heightDp.roundToInt()} dp"
                        )
                        MetricColumn(
                            "Origen",
                            if (profile.cutoutGeometry.isEstimatedFallback) "Estimado" else "Cutout real"
                        )
                    }
                }
            }
        }

        // Functional Navigation Modules
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NexusNavigationRow(
                    title = "Permisos del sistema",
                    subtitle = "Gestiona superposición, notificaciones, brillo y accesos",
                    icon = Icons.Rounded.Security,
                    badgeText = "${uiState.grantedPermissionsCount}/${uiState.permissions.size}",
                    badgeContainerColor = if (uiState.essentialPermissionsGranted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    badgeContentColor = if (uiState.essentialPermissionsGranted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    onClick = { onNavigate(NexusRoute.Permissions) }
                )

                NexusNavigationRow(
                    title = "Personalización visual",
                    subtitle = "Estilo ${prefs.appearance.style.label} • ${prefs.animations.preset.label}",
                    icon = Icons.Rounded.ColorLens,
                    onClick = { onNavigate(NexusRoute.Customization) }
                )

                NexusNavigationRow(
                    title = "Gestos inteligentes",
                    subtitle = "Configura toques y deslizamientos sobre la cápsula",
                    icon = Icons.Rounded.Gesture,
                    onClick = { onNavigate(NexusRoute.Gestures) }
                )

                NexusNavigationRow(
                    title = "Módulos, widgets y accesos",
                    subtitle = "Prioridades, widgets activos y accesos directos",
                    icon = Icons.Rounded.Apps,
                    badgeText = "${prefs.widgets.count { it.isEnabled }} widgets",
                    onClick = { onNavigate(NexusRoute.Modules) }
                )

                NexusNavigationRow(
                    title = "Información de la aplicación",
                    subtitle = "Versión, diagnóstico del Pixel y privacidad local",
                    icon = Icons.Rounded.Info,
                    onClick = { onNavigate(NexusRoute.About) }
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun nextPreviewModeOnTap(current: CapsuleDisplayMode): CapsuleDisplayMode {
    return if (current == CapsuleDisplayMode.EXPANDED) {
        CapsuleDisplayMode.COMPACT
    } else {
        CapsuleDisplayMode.EXPANDED
    }
}
