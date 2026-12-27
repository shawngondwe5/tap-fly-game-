package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WindspireColorScheme = darkColorScheme(
    primary = TerracottaPrimary,
    onPrimary = SunCream,
    primaryContainer = TerracottaDark,
    onPrimaryContainer = SunCream,
    secondary = SunGold,
    onSecondary = InkDark,
    secondaryContainer = DeepLagoonCard,
    onSecondaryContainer = SunCream,
    tertiary = TurquoiseGlow,
    onTertiary = InkDark,
    background = CeruleanDeep,
    onBackground = SunCream,
    surface = DeepLagoonSurface,
    onSurface = SunCream,
    surfaceVariant = DeepLagoonCard,
    onSurfaceVariant = MistAqua,
    outline = DeepLagoonCardBorder,
)

private val WindspireShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun WindspireTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WindspireColorScheme,
        typography = AppTypography,
        shapes = WindspireShapes,
        content = content
    )
}
