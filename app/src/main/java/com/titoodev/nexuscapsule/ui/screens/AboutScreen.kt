package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.BuildConfig
import com.titoodev.nexuscapsule.R
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard
import com.titoodev.nexuscapsule.ui.state.MainUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    uiState: MainUiState,
    onBack: () -> Unit
) {
    val profile = uiState.deviceProfile

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Información de la app") },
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_nexus_logo),
                        contentDescription = "Nexus Capsule Logo",
                        modifier = Modifier.size(80.dp)
                    )
                }
            }

            item {
                NexusSectionCard(
                    title = "Nexus Capsule",
                    subtitle = "Versión ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    icon = Icons.Rounded.Info
                ) {
                    Text(
                        text = "Aplicación nativa Kotlin + Jetpack Compose con arquitectura modular Clean Architecture, Material 3 Expressive y calibración dinámica para Google Pixel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (profile != null) {
                item {
                    NexusSectionCard(
                        title = "Diagnóstico de dispositivo",
                        subtitle = profile.pixelModel.displayName,
                        icon = Icons.Rounded.Smartphone
                    ) {
                        Text(
                            text = buildString {
                                appendLine("Fabricante / Modelo: ${profile.manufacturer} ${profile.modelName}")
                                appendLine("Código de placa: ${profile.deviceCodeName} • Android API ${profile.apiLevel}")
                                appendLine("Resolución real: ${profile.screenWidthPx}×${profile.screenHeightPx} px (${profile.screenWidthDp.roundToInt()}×${profile.screenHeightDp.roundToInt()} dp)")
                                appendLine("Densidad: ${profile.densityDpi} dpi (x${"%.2f".format(profile.density)})")
                                appendLine("Barra de estado: ${profile.statusBarHeightPx} px (${profile.statusBarHeightDp.roundToInt()} dp)")
                                appendLine(
                                    "Recorte cámara: [${profile.cutoutGeometry.boundsLeftPx}, ${profile.cutoutGeometry.boundsTopPx}, " +
                                        "${profile.cutoutGeometry.boundsRightPx}, ${profile.cutoutGeometry.boundsBottomPx}] px " +
                                        if (profile.cutoutGeometry.isEstimatedFallback) "(fallback calibrado)" else "(DisplayCutout real)"
                                )
                                append("Orientación: ${profile.orientation.name} • Pantalla completa: ${profile.isFullscreen}")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                NexusSectionCard(
                    title = "Privacidad y uso de APIs oficiales",
                    icon = Icons.Rounded.Security
                ) {
                    Text(
                        text = "• Sin telemetría ni servidores externos.\n" +
                            "• Sin acceso a bases de datos privadas de otras aplicaciones.\n" +
                            "• Integración exclusiva mediante APIs públicas de Android.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
