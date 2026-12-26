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

private val LightColors = lightColorScheme(
    primary = DairyEmerald,
    onPrimary = Color.White,
    primaryContainer = DairyEmeraldContainer,
    onPrimaryContainer = OnDairyEmeraldContainer,
    secondary = DairySaffron,
    onSecondary = Color.White,
    secondaryContainer = DairySaffronContainer,
    onSecondaryContainer = OnDairySaffronContainer,
    tertiary = MorningSky,
    onTertiary = Color.White,
    tertiaryContainer = MorningSkyContainer,
    onTertiaryContainer = OnMorningSkyContainer,
    background = CreamCanvas,
    onBackground = InkPrimary,
    surface = CreamSurface,
    onSurface = InkPrimary,
    surfaceVariant = CreamSurfaceLow,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamSurfaceLow,
    surfaceContainer = Color(0xFFF6F2EA),
    surfaceContainerHigh = CreamSurfaceHigh,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = DueRed,
    onError = Color.White,
    errorContainer = DueRedContainer,
    onErrorContainer = OnDueRedContainer,
)

private val DarkColors = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = Color(0xFF00391F),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkOnEmeraldContainer,
    secondary = DarkSaffron,
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = DarkSaffronContainer,
    onSecondaryContainer = DarkOnSaffronContainer,
    tertiary = DarkMorningSky,
    onTertiary = Color(0xFF00344E),
    tertiaryContainer = DarkMorningSkyContainer,
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceLow,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = Color(0xFF0C120E),
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkDueRed,
    onError = Color(0xFF450A0A),
    errorContainer = DarkDueRedContainer,
    onErrorContainer = Color(0xFFFECACA),
)

val MilkLedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MilkLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MilkLedgerTypography,
        shapes = MilkLedgerShapes,
        content = content,
    )
}
