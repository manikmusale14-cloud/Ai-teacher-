package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = Color.White,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = OnSaffronContainer,
    secondary = PeacockTeal,
    onSecondary = Color.White,
    secondaryContainer = PeacockContainer,
    onSecondaryContainer = OnPeacockContainer,
    tertiary = TurmericGold,
    onTertiary = Color.White,
    tertiaryContainer = TurmericContainer,
    onTertiaryContainer = OnTurmericContainer,
    background = WarmCreamBg,
    onBackground = InkDark,
    surface = WarmSurface,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = WarmOutline,
    error = ErrorCoral,
    onError = Color.White,
    errorContainer = ErrorCoralBg,
    onErrorContainer = ErrorCoral
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8F4A),
    onPrimary = Color(0xFF4A1800),
    primaryContainer = Color(0xFF712800),
    onPrimaryContainer = SaffronContainer,
    secondary = Color(0xFF5DC7CE),
    onSecondary = Color(0xFF00363A),
    secondaryContainer = Color(0xFF004F55),
    onSecondaryContainer = PeacockContainer,
    tertiary = Color(0xFFFFCA4D),
    onTertiary = Color(0xFF422A00),
    tertiaryContainer = Color(0xFF5E3F00),
    onTertiaryContainer = TurmericContainer,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = ErrorCoralBg
)

val GuruTaiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GuruTaiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GuruTaiTypography,
        shapes = GuruTaiShapes,
        content = content
    )
}
