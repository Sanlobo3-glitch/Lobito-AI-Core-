package com.lobito.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = LobitoColors.Primary,
    onPrimary = LobitoColors.OnPrimary,
    primaryContainer = LobitoColors.PrimaryLight,
    onPrimaryContainer = LobitoColors.SurfaceDeep,
    secondary = LobitoColors.Cortex,
    onSecondary = LobitoColors.OnPrimary,
    secondaryContainer = LobitoColors.CortexGlow,
    tertiary = LobitoColors.Gold,
    background = LobitoColors.Bg,
    onBackground = LobitoColors.TextPrimary,
    surface = LobitoColors.Surface,
    onSurface = LobitoColors.TextPrimary,
    surfaceVariant = LobitoColors.Surface2,
    onSurfaceVariant = LobitoColors.TextSecondary,
    outline = LobitoColors.TextDim,
    error = LobitoColors.Error
)

private val DarkColors = darkColorScheme(
    primary = LobitoColors.PrimaryLight,
    onPrimary = LobitoColors.SurfaceDeep,
    primaryContainer = LobitoColors.PrimaryDark,
    onPrimaryContainer = LobitoColors.TextOnDark,
    secondary = LobitoColors.CortexGlow,
    onSecondary = LobitoColors.SurfaceDeep,
    secondaryContainer = LobitoColors.CortexDark,
    onSecondaryContainer = LobitoColors.TextOnDark,
    tertiary = LobitoColors.Gold,
    background = LobitoColors.SurfaceDeep,
    onBackground = LobitoColors.TextOnDark,
    surface = LobitoColors.SurfaceDeep,
    onSurface = LobitoColors.TextOnDark,
    surfaceVariant = LobitoColors.Incognito,
    onSurfaceVariant = LobitoColors.TextDim,
    outline = LobitoColors.TextSecondary,
    error = LobitoColors.Error
)

private val LobitoTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Thin, fontSize = 57.sp, lineHeight = 64.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp)
)

private val LobitoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LobitoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = LobitoTypography,
        shapes = LobitoShapes,
        content = content
    )
}
