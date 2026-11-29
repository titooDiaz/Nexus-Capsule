package com.titoodev.nexuscapsule.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface NexusRoute : NavKey {
    @Serializable
    data object Onboarding : NexusRoute

    @Serializable
    data object Dashboard : NexusRoute

    @Serializable
    data object CapsulePreview : NexusRoute

    @Serializable
    data object Customization : NexusRoute

    @Serializable
    data object Settings : NexusRoute

    @Serializable
    data object Permissions : NexusRoute

    @Serializable
    data object Gestures : NexusRoute

    @Serializable
    data object Modules : NexusRoute

    @Serializable
    data object About : NexusRoute
}

enum class TopLevelDestination(
    val route: NexusRoute,
    val label: String
) {
    DASHBOARD(NexusRoute.Dashboard, "Inicio"),
    PREVIEW(NexusRoute.CapsulePreview, "Vista previa"),
    CUSTOMIZE(NexusRoute.Customization, "Estilo"),
    SETTINGS(NexusRoute.Settings, "Ajustes")
}
