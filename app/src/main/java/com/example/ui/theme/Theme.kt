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

private val AietDarkColorScheme = darkColorScheme(
    primary = CobaltLight,
    onPrimary = NavyDeep,
    primaryContainer = Color(0xFF1C3B78),
    onPrimaryContainer = Color(0xFFDAE6FF),
    secondary = CyanBright,
    onSecondary = Color(0xFF00363F),
    secondaryContainer = Color(0xFF004F5E),
    onSecondaryContainer = Color(0xFFB4F2FF),
    tertiary = GoldBright,
    onTertiary = Color(0xFF422700),
    tertiaryContainer = Color(0xFF603B00),
    onTertiaryContainer = Color(0xFFFFDFAA),
    background = NavyDeep,
    onBackground = Color(0xFFEAF0FC),
    surface = NavySurface,
    onSurface = Color(0xFFEAF0FC),
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = Color(0xFFAAC0E4),
    outline = OutlineDark,
    outlineVariant = Color(0xFF1E3259),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AietLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E6FF),
    onPrimaryContainer = Color(0xFF061E52),
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC2F0FA),
    onSecondaryContainer = Color(0xFF002A33),
    tertiary = GoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE5B8),
    onTertiaryContainer = Color(0xFF361F00),
    background = AlabasterBg,
    onBackground = InkDark,
    surface = AlabasterSurface,
    onSurface = InkDark,
    surfaceVariant = AlabasterVariant,
    onSurfaceVariant = InkMuted,
    outline = OutlineSoft,
    outlineVariant = Color(0xFFDCE4F2),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = Color(0xFF410006)
)

val AietShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AietTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AietDarkColorScheme else AietLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AietTypography,
        shapes = AietShapes,
        content = content
    )
}
