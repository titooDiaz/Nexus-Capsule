package com.titoodev.nexuscapsule.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.core.permissions.AppPermission
import com.titoodev.nexuscapsule.core.permissions.PermissionKind
import com.titoodev.nexuscapsule.core.permissions.PermissionStatus
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.components.NexusStatusBadge
import com.titoodev.nexuscapsule.ui.state.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onRefreshPermissions: () -> Unit,
    buildSettingsIntent: (AppPermission) -> Intent?
) {
    val context = LocalContext.current

    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Permisos y seguridad") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NexusSectionCard(
                    title = "Transparencia y procesamiento local",
                    icon = Icons.Rounded.Lock
                ) {
                    Text(
                        text = "Nexus Capsule nunca transmite notificaciones ni datos fuera de tu Pixel. Puedes conceder o revocar cada permiso progresivamente según el módulo que desees usar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(uiState.permissions, key = { it.permission.name }) { summary ->
                val permission = summary.permission
                val statusLabel = when (summary.status) {
                    PermissionStatus.GRANTED -> "Concedido"
                    PermissionStatus.DENIED -> if (permission.isOptional) "Opcional • Pendiente" else "Requerido"
                    PermissionStatus.NOT_REQUIRED -> "No requerido en esta API"
                }
                val badgeBg = when (summary.status) {
                    PermissionStatus.GRANTED, PermissionStatus.NOT_REQUIRED -> MaterialTheme.colorScheme.primaryContainer
                    PermissionStatus.DENIED -> if (permission.isOptional) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                }
                val badgeFg = when (summary.status) {
                    PermissionStatus.GRANTED, PermissionStatus.NOT_REQUIRED -> MaterialTheme.colorScheme.onPrimaryContainer
                    PermissionStatus.DENIED -> if (permission.isOptional) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                }

                NexusSectionCard(
                    title = permission.title,
                    subtitle = if (permission.isOptional) "Permiso opcional" else "Permiso esencial",
                    icon = if (summary.isSatisfied) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                    trailing = {
                        NexusStatusBadge(
                            text = statusLabel,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                    }
                ) {
                    Text(
                        text = permission.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Funciones dependientes: ${permission.dependentFeatures.joinToString(", ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (summary.status != PermissionStatus.NOT_REQUIRED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    when {
                                        permission.kind == PermissionKind.RUNTIME_PERMISSION &&
                                            summary.status == PermissionStatus.DENIED -> {
                                            when (permission) {
                                                AppPermission.POST_NOTIFICATIONS -> {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                        runtimePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                }
                                                AppPermission.READ_CONTACTS -> {
                                                    runtimePermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                                }
                                                else -> Unit
                                            }
                                        }
                                        else -> {
                                            buildSettingsIntent(permission)?.let { intent ->
                                                runCatching { context.startActivity(intent) }
                                            }
                                        }
                                    }
                                }
                            ) {
                                Text(if (summary.status == PermissionStatus.GRANTED) "Abrir ajustes" else "Conceder permiso")
                            }
                        }
                    }
                }
            }
        }
    }
}
