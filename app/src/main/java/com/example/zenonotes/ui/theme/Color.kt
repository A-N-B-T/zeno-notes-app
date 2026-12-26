package com.example.zenonotes.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Light Palette — Natural unbleached literary book paper (DESIGN.md)
val ZenoLightColorScheme = lightColorScheme(
    primary = Color(0xFFA28670),
    onPrimary = Color(0xFFFAF9F4),
    primaryContainer = Color(0xFF8B715C),
    onPrimaryContainer = Color(0xFFFAF9F4),
    secondary = Color(0xFFA28670),
    onSecondary = Color(0xFFFAF9F4),
    secondaryContainer = Color(0xFFE5D7C8),
    onSecondaryContainer = Color(0xFF4D3C2E),
    tertiary = Color(0xFF7D6351),
    onTertiary = Color(0xFFFAF9F4),
    tertiaryContainer = Color(0xFF9C806B),
    onTertiaryContainer = Color(0xFFFAF9F4),
    error = Color(0xFFA64B42),
    onError = Color(0xFFFAF9F4),
    errorContainer = Color(0xFFF2DDD9),
    onErrorContainer = Color(0xFF732922),
    background = Color(0xFFF6F4EE),
    onBackground = Color(0xFF23201D),
    surface = Color(0xFFF6F4EE),
    onSurface = Color(0xFF23201D),
    surfaceVariant = Color(0xFFE9E5DC),
    onSurfaceVariant = Color(0xFF665E56),
    surfaceDim = Color(0xFFE1DDD3),
    surfaceBright = Color(0xFFF6F4EE),
    surfaceContainerLowest = Color(0xFFFAF9F4),
    surfaceContainerLow = Color(0xFFEFECE4),
    surfaceContainer = Color(0xFFE8E4DB),
    surfaceContainerHigh = Color(0xFFDFDAD0),
    surfaceContainerHighest = Color(0xFFD5CFC4),
    outline = Color(0xFF8D847B),
    outlineVariant = Color(0xFFD6D0C6),
    inverseSurface = Color(0xFF23201D),
    inverseOnSurface = Color(0xFFF6F4EE),
    inversePrimary = Color(0xFFCBB4A0),
    scrim = Color(0xFF000000),
)

// Dark Palette — Deep charcoal ink with warm stone-taupe accents (DESIGN.md)
val ZenoDarkColorScheme = darkColorScheme(
    primary = Color(0xFFB5A597),
    onPrimary = Color(0xFF161514),
    primaryContainer = Color(0xFF453E38),
    onPrimaryContainer = Color(0xFFEFECE6),
    secondary = Color(0xFFB5A597),
    onSecondary = Color(0xFF161514),
    secondaryContainer = Color(0xFF3D3732),
    onSecondaryContainer = Color(0xFFEFECE6),
    tertiary = Color(0xFFBEB0A3),
    onTertiary = Color(0xFF231F1C),
    tertiaryContainer = Color(0xFF433B35),
    onTertiaryContainer = Color(0xFFEFECE6),
    error = Color(0xFFD9968E),
    onError = Color(0xFF3D1612),
    errorContainer = Color(0xFF5E2A24),
    onErrorContainer = Color(0xFFF7DDD9),
    background = Color(0xFF161514),
    onBackground = Color(0xFFEFECE6),
    surface = Color(0xFF161514),
    onSurface = Color(0xFFEFECE6),
    surfaceVariant = Color(0xFF312E2B),
    onSurfaceVariant = Color(0xFFABA69F),
    surfaceDim = Color(0xFF131211),
    surfaceBright = Color(0xFF3B3935),
    surfaceContainerLowest = Color(0xFF11100F),
    surfaceContainerLow = Color(0xFF1C1B19),
    surfaceContainer = Color(0xFF21201E),
    surfaceContainerHigh = Color(0xFF2A2826),
    surfaceContainerHighest = Color(0xFF33312E),
    outline = Color(0xFF807B75),
    outlineVariant = Color(0xFF3C3936),
    inverseSurface = Color(0xFFEFECE6),
    inverseOnSurface = Color(0xFF1C1B19),
    inversePrimary = Color(0xFF78685B),
    scrim = Color(0xFF000000),
)

/**
 * Curated tactile book-paper tones for individual notes.
 * Each tone provides harmonious unbleached light & deep charcoal-tinted dark colors.
 */
enum class NotePaperTone(
    val key: String,
    val label: String,
    val lightCard: Color,
    val lightEditor: Color,
    val darkCard: Color,
    val darkEditor: Color,
    val swatchLight: Color,
    val swatchDark: Color,
) {
    DEFAULT(
        key = "default",
        label = "Paper",
        lightCard = Color(0xFFFAF9F4),
        lightEditor = Color(0xFFF6F4EE),
        darkCard = Color(0xFF21201E),
        darkEditor = Color(0xFF161514),
        swatchLight = Color(0xFFFAF9F4),
        swatchDark = Color(0xFF252421),
    ),
    LINEN(
        key = "linen",
        label = "Linen",
        lightCard = Color(0xFFF2EAE0),
        lightEditor = Color(0xFFF0E8DD),
        darkCard = Color(0xFF2B2520),
        darkEditor = Color(0xFF211C18),
        swatchLight = Color(0xFFE8D9C5),
        swatchDark = Color(0xFF3B3128),
    ),
    SAGE(
        key = "sage",
        label = "Sage",
        lightCard = Color(0xFFECEFE9),
        lightEditor = Color(0xFFE9EDE5),
        darkCard = Color(0xFF202621),
        darkEditor = Color(0xFF171C18),
        swatchLight = Color(0xFFD6E0D0),
        swatchDark = Color(0xFF2D382E),
    ),
    MIST(
        key = "mist",
        label = "Mist",
        lightCard = Color(0xFFEBEEF1),
        lightEditor = Color(0xFFE8ECEF),
        darkCard = Color(0xFF1F2429),
        darkEditor = Color(0xFF161A1E),
        swatchLight = Color(0xFFD2DCE4),
        swatchDark = Color(0xFF2B343D),
    ),
    CLAY(
        key = "clay",
        label = "Clay",
        lightCard = Color(0xFFF3EAE7),
        lightEditor = Color(0xFFF1E7E3),
        darkCard = Color(0xFF2B2220),
        darkEditor = Color(0xFF201917),
        swatchLight = Color(0xFFE5CEC7),
        swatchDark = Color(0xFF3E2E2A),
    ),
    DUSK(
        key = "dusk",
        label = "Dusk",
        lightCard = Color(0xFFEEEBF2),
        lightEditor = Color(0xFFECE8F0),
        darkCard = Color(0xFF25222A),
        darkEditor = Color(0xFF1B1820),
        swatchLight = Color(0xFFDAD3E4),
        swatchDark = Color(0xFF342E3D),
    );

    fun cardColor(isDark: Boolean): Color = if (isDark) darkCard else lightCard
    fun editorColor(isDark: Boolean): Color = if (isDark) darkEditor else lightEditor
    fun swatchColor(isDark: Boolean): Color = if (isDark) swatchDark else swatchLight

    companion object {
        fun fromKey(key: String?): NotePaperTone = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
