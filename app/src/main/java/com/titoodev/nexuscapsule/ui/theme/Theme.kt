package com.titoodev.nexuscapsule.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.titoodev.nexuscapsule.domain.model.ColorSource
import com.titoodev.nexuscapsule.domain.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = TextPrimaryWhite,
    onPrimary = PureBlack,
    primaryContainer = DarkSurfaceContainerHigh,
    onPrimaryContainer = TextPrimaryWhite,
    secondary = TextSecondaryGray,
    onSecondary = PureBlack,
    secondaryContainer = DarkSurfaceContainer,
    onSecondaryContainer = TextSecondaryGray,
    tertiary = AccentGrayLight,
    onTertiary = PureBlack,
    tertiaryContainer = DarkBorderDivider,
    onTertiaryContainer = TextPrimaryWhite,
    background = PureBlack,
    surface = PureBlack,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceContainer,
    inverseSurface = PureBlack,
    inverseOnSurface = TextPrimaryWhite,
    outline = DarkBorderDivider,
    outlineVariant = DarkBorderDivider
)

private val LightColorScheme = lightColorScheme(
    primary = NexusTextPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = NexusSurfaceContainerHighLight,
    onPrimaryContainer = NexusTextPrimaryLight,
    secondary = NexusTextSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = NexusSurfaceContainerLight,
    onSecondaryContainer = NexusTextPrimaryLight,
    tertiary = NexusTextPrimaryLight,
    onTertiary = Color.White,
    tertiaryContainer = NexusSurfaceContainerHighLight,
    onTertiaryContainer = NexusTextPrimaryLight,
    background = NexusBackgroundLight,
    surface = NexusSurfaceLight,
    surfaceContainer = NexusSurfaceContainerLight,
    surfaceContainerHigh = NexusSurfaceContainerHighLight,
    inverseSurface = PureBlack,
    inverseOnSurface = TextPrimaryWhite,
    outline = Color(0xFFD1D5DB),
    outlineVariant = Color(0xFFE5E7EB)
)

@Composable
fun NexusCapsuleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorSource: ColorSource = ColorSource.CUSTOM,
    customAccentArgb: Long? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val baseScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val finalScheme = if (customAccentArgb != null && colorSource == ColorSource.CUSTOM) {
        baseScheme.copy(primary = Color(customAccentArgb))
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = finalScheme,
        typography = Typography,
        shapes = NexusShapes,
        content = content
    )
}
