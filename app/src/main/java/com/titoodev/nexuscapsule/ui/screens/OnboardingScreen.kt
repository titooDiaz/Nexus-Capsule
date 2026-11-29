package com.titoodev.nexuscapsule.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.titoodev.nexuscapsule.core.device.DeviceProfile
import com.titoodev.nexuscapsule.ui.components.NexusSectionCard

@Composable
fun OnboardingScreen(
    deviceProfile: DeviceProfile?,
    onComplete: () -> Unit
) {
    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 24.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = "Nexus Capsule",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cápsula interactiva alrededor de la cámara frontal, diseñada con precisión para Google Pixel.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                val deviceDesc = if (deviceProfile != null) {
                    "${deviceProfile.pixelModel.displayName} • ${deviceProfile.screenWidthPx}×${deviceProfile.screenHeightPx} px • Recorte (${deviceProfile.cutoutGeometry.widthPx}×${deviceProfile.cutoutGeometry.heightPx} px)"
                } else {
                    "Detección automática mediante WindowMetrics y DisplayCutout en tiempo real."
                }
                OnboardingFeatureCard(
                    icon = Icons.Rounded.Smartphone,
                    title = "Calibración Pixel automática",
                    description = deviceDesc
                )
            }

            item {
                OnboardingFeatureCard(
                    icon = Icons.Rounded.Lock,
                    title = "Privacidad y permisos progresivos",
                    description = "Todo el procesamiento ocurre localmente en tu dispositivo. Solo solicitaremos cada permiso cuando actives su módulo correspondiente."
                )
            }

            item {
                OnboardingFeatureCard(
                    icon = Icons.Rounded.Tune,
                    title = "Control total de diseño y prioridades",
                    description = "Personaliza dimensiones, colores Material You, gestos inteligentes, accesos directos y qué actividades tienen prioridad."
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onComplete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = "Comenzar configuración",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    NexusSectionCard(title = title, icon = icon) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
