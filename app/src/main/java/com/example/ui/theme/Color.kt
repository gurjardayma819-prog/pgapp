package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary Brand Defaults (Rose Pink & Royal Purple)
val PinkPrimary = Color(0xFFF06292)
val PinkDeep = Color(0xFFC2185B)
val PinkContainer = Color(0xFFFCE4EC)
val OnPinkContainer = Color(0xFF560027)

val PurpleSecondary = Color(0xFF7E57C2)
val PurpleDeep = Color(0xFF4527A0)
val PurpleContainer = Color(0xFFEDE7F6)
val OnPurpleContainer = Color(0xFF2B1063)

val BlushWhiteBg = Color(0xFFFFF7FA)
val PureWhite = Color(0xFFFFFFFF)
val SoftBlushSurface = Color(0xFFFCEEF5)
val TextPrimaryDark = Color(0xFF23182B)
val TextMutedPlum = Color(0xFF6B5A78)
val HairlineOutline = Color(0xFFE5D4E3)

// Dark Theme Tokens
val DarkCanvas = Color(0xFF140D1B)
val DarkSurface = Color(0xFF21162B)
val DarkSurfaceVariant = Color(0xFF2E203C)
val PinkBright = Color(0xFFFF8CB4)
val PurpleBright = Color(0xFFB39DDB)

// Semantic Status Colors
val StatusPaid = Color(0xFF16834E)
val StatusPaidBg = Color(0xFFD9F7E8)
val StatusPartial = Color(0xFFD16A00)
val StatusPartialBg = Color(0xFFFFF0D4)
val StatusPending = Color(0xFFD82B4B)
val StatusPendingBg = Color(0xFFFFE3EA)
val StatusInProgress = Color(0xFF6A48B8)
val StatusInProgressBg = Color(0xFFECE6FA)

// Colorful Meal & Quick-Action Tile Accents
val TileAmber = Color(0xFFFF9800)
val TileAmberBg = Color(0xFFFFF3E0)
val TileTeal = Color(0xFF00897B)
val TileTealBg = Color(0xFFE0F2F1)
val TileIndigo = Color(0xFF5C6BC0)
val TileIndigoBg = Color(0xFFE8EAF6)
val TileRose = Color(0xFFE91E63)
val TileRoseBg = Color(0xFFFCE4EC)

enum class AppThemePalette(
    val title: String,
    val primary: Color,
    val secondary: Color,
    val lightBg: Color,
    val lightSurfaceVariant: Color,
    val lightPrimaryContainer: Color,
    val lightSecondaryContainer: Color
) {
    ROSE_PURPLE(
        title = "Rose & Purple",
        primary = Color(0xFFF06292),
        secondary = Color(0xFF7E57C2),
        lightBg = Color(0xFFFFF6FA),
        lightSurfaceVariant = Color(0xFFFCEEF5),
        lightPrimaryContainer = Color(0xFFFCE4EC),
        lightSecondaryContainer = Color(0xFFEDE7F6)
    ),
    SUNSET_CORAL(
        title = "Sunset Coral",
        primary = Color(0xFFFF5A5F),
        secondary = Color(0xFFAB47BC),
        lightBg = Color(0xFFFFF7F4),
        lightSurfaceVariant = Color(0xFFFFEDE8),
        lightPrimaryContainer = Color(0xFFFFE0DF),
        lightSecondaryContainer = Color(0xFFF3E5F5)
    ),
    PEACOCK_MINT(
        title = "Peacock Mint",
        primary = Color(0xFF00897B),
        secondary = Color(0xFFEC407A),
        lightBg = Color(0xFFF3FBF9),
        lightSurfaceVariant = Color(0xFFE2F5F2),
        lightPrimaryContainer = Color(0xFFD5F5EE),
        lightSecondaryContainer = Color(0xFFFCE4EC)
    ),
    ROYAL_BERRY(
        title = "Royal Berry",
        primary = Color(0xFF5E35B1),
        secondary = Color(0xFFF50057),
        lightBg = Color(0xFFF7F5FF),
        lightSurfaceVariant = Color(0xFFEDE8FF),
        lightPrimaryContainer = Color(0xFFE7DEFF),
        lightSecondaryContainer = Color(0xFFFFE0EB)
    ),
    MANGO_PLUM(
        title = "Mango Plum",
        primary = Color(0xFFF57C00),
        secondary = Color(0xFF8E24AA),
        lightBg = Color(0xFFFFF9F1),
        lightSurfaceVariant = Color(0xFFFFF0DB),
        lightPrimaryContainer = Color(0xFFFFE6C2),
        lightSecondaryContainer = Color(0xFFF3E5F5)
    );

    companion object {
        fun fromName(name: String?): AppThemePalette =
            entries.firstOrNull { it.name == name } ?: ROSE_PURPLE
    }
}
