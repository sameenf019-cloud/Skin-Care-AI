package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SageGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = SageGreenSoft,
    onPrimaryContainer = SageGreenDeep,
    secondary = BlushPinkAccent,
    onSecondary = Color.White,
    secondaryContainer = BlushPinkSoft,
    onSecondaryContainer = BlushPinkDeep,
    tertiary = WarmSandTertiary,
    onTertiary = Color.White,
    tertiaryContainer = WarmSandSoft,
    onTertiaryContainer = InkPrimary,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = WarmWhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftCreamContainer,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = WarmWhiteSurface,
    surfaceContainerLow = CreamBackground,
    surfaceContainer = SoftCreamContainer,
    surfaceContainerHigh = SageGreenMist,
    outline = SubtleBeigeBorder,
    outlineVariant = SubtleBeigeBorder,
    error = AlertRose,
    onError = Color.White,
    errorContainer = AlertRoseSoft,
    onErrorContainer = AlertRose
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSagePrimary,
    onPrimary = SageGreenDeep,
    primaryContainer = SageGreenDeep,
    onPrimaryContainer = SageGreenSoft,
    secondary = DarkBlushPink,
    onSecondary = BlushPinkDeep,
    secondaryContainer = BlushPinkDeep,
    onSecondaryContainer = BlushPinkSoft,
    tertiary = WarmSandSoft,
    onTertiary = InkPrimary,
    background = DarkForestBackground,
    onBackground = DarkInkPrimary,
    surface = DarkForestSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkForestContainer,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkForestBackground,
    surfaceContainerLow = DarkForestSurface,
    surfaceContainer = DarkForestContainer,
    outline = Color(0xFF3A443D),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val SkinCareShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SkinCareAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SkinCareShapes,
        content = content
    )
}
