package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BeautyDarkColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = CosmicVoid,
    primaryContainer = AuroraCyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = IrisViolet,
    onSecondary = CosmicVoid,
    secondaryContainer = IrisVioletDim,
    onSecondaryContainer = TextPrimary,
    tertiary = NebulaRose,
    onTertiary = CosmicVoid,
    background = CosmicVoid,
    onBackground = TextPrimary,
    surface = CosmicSurface,
    onSurface = TextPrimary,
    surfaceVariant = CosmicSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CosmicSurfaceBorder,
    outlineVariant = CosmicSurfaceBorder.copy(alpha = 0.55f),
    error = BlockedCrimson,
    onError = TextPrimary,
    errorContainer = BlockedCrimsonBg,
    onErrorContainer = TextPrimary
)

val BeautyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BeautyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BeautyDarkColorScheme,
        typography = BeautyTypography,
        shapes = BeautyShapes,
        content = content
    )
}
