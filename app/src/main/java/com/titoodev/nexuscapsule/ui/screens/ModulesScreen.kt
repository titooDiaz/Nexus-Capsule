package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LowPriority
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.domain.model.ActivityCategory
import com.titoodev.nexuscapsule.domain.model.ShortcutItem
import com.titoodev.nexuscapsule.domain.model.ShortcutType
import com.titoodev.nexuscapsule.domain.model.SystemQuickAction
import com.titoodev.nexuscapsule.domain.model.WidgetType
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.components.NexusStatusBadge
import com.titoodev.nexuscapsule.ui.state.MainUiState
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModulesScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onMovePriority: (ActivityCategory, Boolean) -> Unit,
    onToggleWidget: (WidgetType, Boolean) -> Unit,
    onMoveWidget: (WidgetType, Boolean) -> Unit,
    onToggleShortcut: (String, Boolean) -> Unit,
    onAddShortcut: (ShortcutItem) -> Unit,
    onRemoveShortcut: (String) -> Unit
) {
    val prefs = uiState.preferences
    val orderedWidgets = prefs.widgets.sortedBy { it.orderIndex }
    val orderedShortcuts = prefs.shortcuts.sortedBy { it.orderIndex }
    var showAddShortcutDialog by remember { mutableStateOf(false) }

    if (showAddShortcutDialog) {
        AddQuickShortcutDialog(
            onDismiss = { showAddShortcutDialog = false },
            onConfirm = { label, action ->
                onAddShortcut(
                    ShortcutItem(
                        id = "custom_${UUID.randomUUID()}",
                        label = label,
                        type = ShortcutType.SYSTEM_ACTION,
                        systemAction = action
                    )
                )
                showAddShortcutDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Módulos, widgets y accesos") },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Priority Order for Simultaneous Activities
            item {
                NexusSectionCard(
                    title = "Prioridad de actividades simultáneas",
                    subtitle = "Determina qué evento domina la cápsula cuando ocurren varios a la vez",
                    icon = Icons.Rounded.LowPriority
                ) {
                    prefs.behavior.priorityOrder.forEachIndexed { index, category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NexusStatusBadge(
                                text = "#${index + 1}",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                            )
                            IconButton(
                                onClick = { onMovePriority(category, true) },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir prioridad")
                            }
                            IconButton(
                                onClick = { onMovePriority(category, false) },
                                enabled = index < prefs.behavior.priorityOrder.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar prioridad")
                            }
                        }
                    }
                }
            }

            // Widgets Configuration
            item {
                NexusSectionCard(
                    title = "Widgets de la cápsula",
                    subtitle = "Configura los widgets visibles al expandir (integración en vivo en Fase 8)",
                    icon = Icons.Rounded.Widgets
                ) {
                    orderedWidgets.forEachIndexed { index, widget ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = widget.type.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onMoveWidget(widget.type, true) },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir widget")
                            }
                            IconButton(
                                onClick = { onMoveWidget(widget.type, false) },
                                enabled = index < orderedWidgets.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar widget")
                            }
                            Switch(
                                checked = widget.isEnabled,
                                onCheckedChange = { onToggleWidget(widget.type, it) }
                            )
                        }
                    }
                }
            }

            // Shortcuts Configuration
            item {
                NexusSectionCard(
                    title = "Accesos directos configurados",
                    subtitle = "Administra las acciones rápidas disponibles (ejecución del sistema en Fase 7)",
                    icon = Icons.Rounded.Bolt,
                    trailing = {
                        FilledTonalButton(onClick = { showAddShortcutDialog = true }) {
                            Text("Agregar")
                        }
                    }
                ) {
                    orderedShortcuts.forEach { shortcut ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "${shortcut.type.label}${shortcut.systemAction?.let { " • ${it.label}" } ?: ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = shortcut.isEnabled,
                                onCheckedChange = { onToggleShortcut(shortcut.id, it) }
                            )
                            IconButton(onClick = { onRemoveShortcut(shortcut.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar acceso")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddQuickShortcutDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, SystemQuickAction) -> Unit
) {
    var selectedAction by remember { mutableStateOf(SystemQuickAction.DND_TOGGLE) }
    var customLabel by remember(selectedAction) { mutableStateOf(selectedAction.label) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo acceso rápido") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Nombre del acceso") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Acción del sistema",
                    style = MaterialTheme.typography.labelLarge
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SystemQuickAction.entries.take(5).forEach { action ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(action.label, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { selectedAction = action }) {
                                Text(if (selectedAction == action) "Seleccionado" else "Elegir")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val label = customLabel.trim().ifBlank { selectedAction.label }
                    onConfirm(label, selectedAction)
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
