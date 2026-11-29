package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.domain.model.BehaviorPreferences
import com.titoodev.nexuscapsule.domain.model.GestureAction
import com.titoodev.nexuscapsule.domain.model.GestureType
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.components.NexusSliderRow
import com.titoodev.nexuscapsule.ui.state.MainUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GesturesScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSetGestureMapping: (GestureType, GestureAction) -> Unit,
    onUpdateBehavior: ((BehaviorPreferences) -> BehaviorPreferences) -> Unit
) {
    val mappings = uiState.preferences.gestureMappings
    val sensitivity = uiState.preferences.behavior.gestureSensitivity

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestos inteligentes") },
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
                    title = "Sensibilidad de detección",
                    subtitle = "Evita conflictos con la navegación gestual superior de Android",
                    icon = Icons.Rounded.Gesture
                ) {
                    NexusSliderRow(
                        label = "Sensibilidad",
                        value = sensitivity,
                        valueRange = 0.6f..1.5f,
                        valueFormatter = { "${(it * 100).roundToInt()}%" },
                        onValueChange = { value ->
                            onUpdateBehavior { it.copy(gestureSensitivity = value) }
                        }
                    )
                }
            }

            items(GestureType.entries, key = { it.name }) { gesture ->
                val currentAction = mappings[gesture] ?: GestureAction.NONE
                var expanded by remember(gesture) { mutableStateOf(false) }

                NexusSectionCard(
                    title = gesture.label,
                    icon = Icons.Rounded.TouchApp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Acción asignada",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = currentAction.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box {
                            FilledTonalButton(onClick = { expanded = true }) {
                                Text("Cambiar")
                            }
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                GestureAction.entries.forEach { action ->
                                    DropdownMenuItem(
                                        text = { Text(action.label) },
                                        onClick = {
                                            onSetGestureMapping(gesture, action)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
