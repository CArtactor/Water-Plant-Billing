package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val AmanCoolingLightScheme = lightColorScheme(
    primary = AquaPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = AquaDeep,
    secondary = AquaOcean,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = AquaDeep,
    tertiary = AquaCyan,
    onTertiary = Color.White,
    background = BgBottom,
    onBackground = TextPrimary,
    surface = GlassSurfaceStrong,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFE0F2FE),
    onSurfaceVariant = TextSecondary,
    outline = GlassAquaBorder,
    error = CustomerRed,
    onError = Color.White,
    errorContainer = StatusRedBg,
    onErrorContainer = CustomerRed
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AmanCoolingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmanCoolingLightScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
