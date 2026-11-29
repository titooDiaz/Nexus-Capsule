package com.titoodev.nexuscapsule.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.titoodev.nexuscapsule.ui.screens.AboutScreen
import com.titoodev.nexuscapsule.ui.screens.CapsulePreviewScreen
import com.titoodev.nexuscapsule.ui.screens.CustomizationScreen
import com.titoodev.nexuscapsule.ui.screens.DashboardScreen
import com.titoodev.nexuscapsule.ui.screens.GesturesScreen
import com.titoodev.nexuscapsule.ui.screens.ModulesScreen
import com.titoodev.nexuscapsule.ui.screens.OnboardingScreen
import com.titoodev.nexuscapsule.ui.screens.PermissionsScreen
import com.titoodev.nexuscapsule.ui.screens.SettingsScreen
import com.titoodev.nexuscapsule.ui.screens.nextPreviewModeOnTap
import com.titoodev.nexuscapsule.ui.state.MainUiState
import com.titoodev.nexuscapsule.ui.state.MainUiViewModel

@Composable
fun NexusCapsuleRoot(
    uiState: MainUiState,
    viewModel: MainUiViewModel
) {
    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val startRoute: NexusRoute = if (uiState.preferences.onboardingCompleted) {
        NexusRoute.Dashboard
    } else {
        NexusRoute.Onboarding
    }

    val backStack: NavBackStack<NavKey> = rememberNavBackStack(startRoute)
    val currentRoute = backStack.lastOrNull()
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    fun navigateIfResumed(action: () -> Unit) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            action()
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = currentRoute == destination.route
                        val icon = when (destination) {
                            TopLevelDestination.DASHBOARD -> Icons.Rounded.Home
                            TopLevelDestination.PREVIEW -> Icons.Rounded.Visibility
                            TopLevelDestination.CUSTOMIZE -> Icons.Rounded.ColorLens
                            TopLevelDestination.SETTINGS -> Icons.Rounded.Settings
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navigateTopLevel(backStack, destination.route)
                                }
                            },
                            icon = { Icon(icon, contentDescription = destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeLastOrNull()
                }
            },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            popTransitionSpec = { fadeIn() togetherWith fadeOut() },
            entryProvider = entryProvider {
                entry<NexusRoute.Onboarding> {
                    OnboardingScreen(
                        deviceProfile = uiState.deviceProfile,
                        onComplete = {
                            viewModel.completeOnboarding()
                            backStack.clear()
                            backStack.add(NexusRoute.Dashboard)
                        }
                    )
                }

                entry<NexusRoute.Dashboard> {
                    DashboardScreen(
                        uiState = uiState,
                        contentPadding = innerPadding,
                        onToggleCapsule = viewModel::setCapsuleEnabled,
                        onTriggerOverlayTest = viewModel::triggerFloatingOverlayTest,
                        onDismissOverlayRationale = viewModel::dismissOverlayPermissionRationale,
                        onConfirmOverlayPermission = {
                            viewModel.requestOverlayPermissionSettings()?.let { intent ->
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        onTogglePreviewExpand = {
                            viewModel.setPreviewMode(nextPreviewModeOnTap(uiState.previewMode))
                        },
                        onNavigate = { route ->
                            navigateIfResumed {
                                navigateFromDashboard(backStack, route)
                            }
                        }
                    )
                }

                entry<NexusRoute.CapsulePreview> {
                    CapsulePreviewScreen(
                        uiState = uiState,
                        contentPadding = innerPadding,
                        onSelectMode = viewModel::setPreviewMode,
                        onSelectScenario = viewModel::setPreviewScenario
                    )
                }

                entry<NexusRoute.Customization> {
                    CustomizationScreen(
                        uiState = uiState,
                        contentPadding = innerPadding,
                        onUpdateAppearance = viewModel::updateAppearance,
                        onUpdateColors = viewModel::updateColors,
                        onUpdateAnimations = viewModel::updateAnimations,
                        onTogglePreviewExpand = {
                            viewModel.setPreviewMode(nextPreviewModeOnTap(uiState.previewMode))
                        },
                        onResetDefaults = viewModel::resetPreferences
                    )
                }

                entry<NexusRoute.Settings> {
                    SettingsScreen(
                        uiState = uiState,
                        contentPadding = innerPadding,
                        onUpdateBehavior = viewModel::updateBehavior,
                        onUpdateNotificationFilters = viewModel::updateNotificationFilters,
                        onNavigate = { route ->
                            navigateIfResumed {
                                backStack.add(route)
                            }
                        }
                    )
                }

                entry<NexusRoute.Permissions> {
                    PermissionsScreen(
                        uiState = uiState,
                        onBack = { backStack.removeLastOrNull() },
                        onRefreshPermissions = viewModel::refreshPermissions,
                        buildSettingsIntent = viewModel::buildSettingsIntent
                    )
                }

                entry<NexusRoute.Gestures> {
                    GesturesScreen(
                        uiState = uiState,
                        onBack = { backStack.removeLastOrNull() },
                        onSetGestureMapping = viewModel::setGestureMapping,
                        onUpdateBehavior = viewModel::updateBehavior
                    )
                }

                entry<NexusRoute.Modules> {
                    ModulesScreen(
                        uiState = uiState,
                        onBack = { backStack.removeLastOrNull() },
                        onMovePriority = viewModel::movePriority,
                        onToggleWidget = viewModel::toggleWidget,
                        onMoveWidget = viewModel::moveWidget,
                        onToggleShortcut = viewModel::toggleShortcut,
                        onAddShortcut = viewModel::addShortcut,
                        onRemoveShortcut = viewModel::removeShortcut
                    )
                }

                entry<NexusRoute.About> {
                    AboutScreen(
                        uiState = uiState,
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
            }
        )
    }
}

private fun navigateTopLevel(backStack: NavBackStack<NavKey>, destination: NexusRoute) {
    backStack.clear()
    backStack.add(destination)
}

private fun navigateFromDashboard(backStack: NavBackStack<NavKey>, route: NexusRoute) {
    val isTopLevel = TopLevelDestination.entries.any { it.route == route }
    if (isTopLevel) {
        navigateTopLevel(backStack, route)
    } else {
        backStack.add(route)
    }
}
