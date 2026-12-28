package com.lobito.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = LobitoColors.Primary,
    onPrimary = LobitoColors.OnPrimary,
    primaryContainer = LobitoColors.PrimaryLight,
    secondary = LobitoColors.Cortex,
    onSecondary = LobitoColors.OnPrimary,
    background = LobitoColors.Bg,
    onBackground = LobitoColors.TextPrimary,
    surface = LobitoColors.Surface,
    onSurface = LobitoColors.TextPrimary,
    surfaceVariant = LobitoColors.Surface2,
    onSurfaceVariant = LobitoColors.TextSecondary,
    error = LobitoColors.Error
)

private val DarkColors = darkColorScheme(
    primary = LobitoColors.PrimaryLight,
    onPrimary = LobitoColors.SurfaceDeep,
    secondary = LobitoColors.CortexGlow,
    onSecondary = LobitoColors.SurfaceDeep,
    background = LobitoColors.SurfaceDeep,
    onBackground = LobitoColors.TextOnDark,
    surface = LobitoColors.SurfaceDeep,
    onSurface = LobitoColors.TextOnDark,
    surfaceVariant = LobitoColors.Incognito,
    onSurfaceVariant = LobitoColors.TextDim,
    error = LobitoColors.Error
)

@Composable
fun LobitoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
