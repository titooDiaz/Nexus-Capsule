package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.domain.model.BehaviorPreferences
import com.titoodev.nexuscapsule.domain.model.NotificationFilterPreferences
import com.titoodev.nexuscapsule.ui.components.NexusNavigationRow
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.components.NexusSliderRow
import com.titoodev.nexuscapsule.ui.components.NexusSwitchRow
import com.titoodev.nexuscapsule.ui.navigation.NexusRoute
import com.titoodev.nexuscapsule.ui.state.MainUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    contentPadding: PaddingValues,
    onUpdateBehavior: ((BehaviorPreferences) -> BehaviorPreferences) -> Unit,
    onUpdateNotificationFilters: ((NotificationFilterPreferences) -> NotificationFilterPreferences) -> Unit,
    onNavigate: (NexusRoute) -> Unit
) {
    val behavior = uiState.preferences.behavior
    val notifications = uiState.preferences.notifications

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
                    text = "Configuración",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Comportamiento, privacidad de notificaciones y gestión del sistema.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            NexusSectionCard(
                title = "Comportamiento de la cápsula",
                icon = Icons.Rounded.Tune
            ) {
                NexusSwitchRow(
                    title = "Visibilidad permanente en reposo",
                    subtitle = "Mantiene una cápsula mínima aunque no haya actividades activas",
                    checked = behavior.alwaysVisibleWhenIdle,
                    onCheckedChange = { checked ->
                        onUpdateBehavior { it.copy(alwaysVisibleWhenIdle = checked) }
                    }
                )
                NexusSwitchRow(
                    title = "Mostrar en pantalla de bloqueo",
                    subtitle = "Sujeto a restricciones de ventana segura del sistema",
                    checked = behavior.showOnLockScreen,
                    onCheckedChange = { checked ->
                        onUpdateBehavior { it.copy(showOnLockScreen = checked) }
                    }
                )
                NexusSwitchRow(
                    title = "Ocultar en orientación horizontal",
                    subtitle = "Evita interferir con vídeos o juegos en apaisado",
                    checked = behavior.hideInLandscape,
                    onCheckedChange = { checked ->
                        onUpdateBehavior { it.copy(hideInLandscape = checked) }
                    }
                )
                NexusSwitchRow(
                    title = "Ocultar en pantalla completa",
                    subtitle = "Respeta barras ocultas en modo inmersivo",
                    checked = behavior.hideInFullscreen,
                    onCheckedChange = { checked ->
                        onUpdateBehavior { it.copy(hideInFullscreen = checked) }
                    }
                )
                NexusSliderRow(
                    label = "Duración de notificaciones",
                    value = behavior.notificationDisplayDurationMs / 1000f,
                    valueRange = 2f..15f,
                    valueFormatter = { "${it.roundToInt()} s" },
                    onValueChange = { sec ->
                        onUpdateBehavior { it.copy(notificationDisplayDurationMs = sec.roundToInt() * 1000L) }
                    }
                )
                NexusSliderRow(
                    label = "Cierre automático tras expandir",
                    value = behavior.autoCollapseDelayMs / 1000f,
                    valueRange = 3f..20f,
                    valueFormatter = { "${it.roundToInt()} s" },
                    onValueChange = { sec ->
                        onUpdateBehavior { it.copy(autoCollapseDelayMs = sec.roundToInt() * 1000L) }
                    }
                )
            }
        }

        item {
            NexusSectionCard(
                title = "Privacidad en notificaciones",
                icon = Icons.Rounded.Notifications
            ) {
                NexusSwitchRow(
                    title = "Activar alertas en la cápsula",
                    checked = notifications.enabled,
                    onCheckedChange = { checked ->
                        onUpdateNotificationFilters { it.copy(enabled = checked) }
                    }
                )
                NexusSwitchRow(
                    title = "Ocultar contenido sensible",
                    subtitle = "Muestra solo la app y el título genérico",
                    checked = notifications.hideSensitiveContent,
                    onCheckedChange = { checked ->
                        onUpdateNotificationFilters { it.copy(hideSensitiveContent = checked) }
                    }
                )
                NexusSwitchRow(
                    title = "Modo solo iconos",
                    subtitle = "Oculta texto descriptivo en la vista compacta",
                    checked = notifications.iconsOnlyMode,
                    onCheckedChange = { checked ->
                        onUpdateNotificationFilters { it.copy(iconsOnlyMode = checked) }
                    }
                )
                NexusSwitchRow(
                    title = "Filtrar notificaciones multimedia duplicadas",
                    subtitle = "Evita duplicar alertas cuando la reproducción ya está activa en MediaSession",
                    checked = notifications.filterDuplicateMediaNotifications,
                    onCheckedChange = { checked ->
                        onUpdateNotificationFilters { it.copy(filterDuplicateMediaNotifications = checked) }
                    }
                )
                NexusSwitchRow(
                    title = "Silenciar en No molestar",
                    subtitle = "Respeta el estado DND de Android",
                    checked = notifications.suppressDuringDnd,
                    onCheckedChange = { checked ->
                        onUpdateNotificationFilters { it.copy(suppressDuringDnd = checked) }
                    }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NexusNavigationRow(
                    title = "Permisos",
                    subtitle = "${uiState.grantedPermissionsCount} de ${uiState.permissions.size} verificados",
                    icon = Icons.Rounded.Security,
                    onClick = { onNavigate(NexusRoute.Permissions) }
                )
                NexusNavigationRow(
                    title = "Gestos inteligentes",
                    subtitle = "Personaliza los 7 gestos y su sensibilidad",
                    icon = Icons.Rounded.Gesture,
                    onClick = { onNavigate(NexusRoute.Gestures) }
                )
                NexusNavigationRow(
                    title = "Prioridades, widgets y accesos",
                    subtitle = "Orden de actividades simultáneas y módulos activos",
                    icon = Icons.Rounded.Apps,
                    onClick = { onNavigate(NexusRoute.Modules) }
                )
                NexusNavigationRow(
                    title = "Información y diagnóstico Pixel",
                    subtitle = "Versión, hardware detectado y arquitectura local",
                    icon = Icons.Rounded.Info,
                    onClick = { onNavigate(NexusRoute.About) }
                )
            }
        }
    }
}
