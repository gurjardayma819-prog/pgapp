package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalThemePalette = staticCompositionLocalOf { AppThemePalette.ROSE_PURPLE }

val DivyanshiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun StayLedgerTheme(
    palette: AppThemePalette = AppThemePalette.ROSE_PURPLE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary.copy(alpha = 0.92f),
            onPrimary = PureWhite,
            primaryContainer = palette.primary.copy(alpha = 0.28f),
            onPrimaryContainer = PureWhite,
            secondary = palette.secondary.copy(alpha = 0.92f),
            onSecondary = PureWhite,
            secondaryContainer = palette.secondary.copy(alpha = 0.28f),
            onSecondaryContainer = PureWhite,
            tertiary = palette.secondary,
            onTertiary = PureWhite,
            background = DarkCanvas,
            onBackground = Color(0xFFF7EEF6),
            surface = DarkSurface,
            onSurface = Color(0xFFF7EEF6),
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = Color(0xFFCBBAD6),
            outline = Color(0xFF473658),
            error = Color(0xFFFF8FA3),
            onError = DarkCanvas
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = PureWhite,
            primaryContainer = palette.lightPrimaryContainer,
            onPrimaryContainer = TextPrimaryDark,
            secondary = palette.secondary,
            onSecondary = PureWhite,
            secondaryContainer = palette.lightSecondaryContainer,
            onSecondaryContainer = TextPrimaryDark,
            tertiary = palette.secondary,
            onTertiary = PureWhite,
            background = palette.lightBg,
            onBackground = TextPrimaryDark,
            surface = PureWhite,
            onSurface = TextPrimaryDark,
            surfaceVariant = palette.lightSurfaceVariant,
            onSurfaceVariant = TextMutedPlum,
            outline = HairlineOutline,
            error = StatusPending,
            onError = PureWhite
        )
    }

    CompositionLocalProvider(LocalThemePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StayLedgerTypography,
            shapes = DivyanshiShapes,
            content = content
        )
    }
}
