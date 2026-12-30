package com.example.zenonotes.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.roundToInt

data class ZenoAccentPreset(
    val name: String,
    val argb: Long?, // null = default warm taupe
    val swatchColor: Color,
)

val ZenoAccentPresets: List<ZenoAccentPreset> = listOf(
    ZenoAccentPreset("Warm Taupe", null, Color(0xFFA28670)),
    ZenoAccentPreset("Ochre Gold", 0xFFC59B38L, Color(0xFFC59B38)),
    ZenoAccentPreset("Terracotta", 0xFFB86349L, Color(0xFFB86349)),
    ZenoAccentPreset("Sage Moss", 0xFF5D7F68L, Color(0xFF5D7F68)),
    ZenoAccentPreset("Slate Blue", 0xFF4C7498L, Color(0xFF4C7498)),
    ZenoAccentPreset("Muted Plum", 0xFF7A5D94L, Color(0xFF7A5D94)),
    ZenoAccentPreset("Graphite", 0xFF636160L, Color(0xFF636160)),
)

fun buildZenoColorScheme(
    isDark: Boolean,
    customAccentArgb: Long?,
): ColorScheme {
    val base = if (isDark) ZenoDarkColorScheme else ZenoLightColorScheme
    if (customAccentArgb == null) return base

    val rawColor = Color(customAccentArgb.toInt())
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(rawColor.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]

    return if (isDark) {
        // Lift dark-mode primary slightly for calm readability on deep charcoal
        val primary = Color(
            AndroidColor.HSVToColor(
                floatArrayOf(
                    hue,
                    (sat * 0.72f).coerceIn(0.05f, 0.68f),
                    value.coerceIn(0.66f, 0.88f),
                ),
            ),
        )
        val onPrimary = if (primary.luminance() > 0.42f) Color(0xFF161514) else Color(0xFFFAF9F4)
        val primaryContainer = Color(
            AndroidColor.HSVToColor(
                floatArrayOf(
                    hue,
                    (sat * 0.65f).coerceIn(0.05f, 0.55f),
                    0.30f,
                ),
            ),
        )
        val secondaryContainer = Color(
            AndroidColor.HSVToColor(
                floatArrayOf(
                    hue,
                    (sat * 0.52f).coerceIn(0.04f, 0.45f),
                    0.26f,
                ),
            ),
        )
        base.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = Color(0xFFEFECE6),
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = Color(0xFFEFECE6),
            inversePrimary = rawColor,
        )
    } else {
        val primary = Color(
            AndroidColor.HSVToColor(
                floatArrayOf(
                    hue,
                    sat.coerceIn(0.04f, 0.78f),
                    value.coerceIn(0.32f, 0.72f),
                ),
            ),
        )
        val onPrimary = if (primary.luminance() > 0.52f) Color(0xFF23201D) else Color(0xFFFAF9F4)
        val secondaryContainer = Color(
            AndroidColor.HSVToColor(
                floatArrayOf(
                    hue,
                    (sat * 0.34f).coerceIn(0.03f, 0.28f),
                    0.90f,
                ),
            ),
        )
        val onSecondaryContainer = Color(
            AndroidColor.HSVToColor(
                floatArrayOf(
                    hue,
                    (sat * 0.72f).coerceIn(0.06f, 0.62f),
                    0.28f,
                ),
            ),
        )
        base.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary,
            onPrimaryContainer = onPrimary,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            inversePrimary = Color(
                AndroidColor.HSVToColor(
                    floatArrayOf(
                        hue,
                        (sat * 0.52f).coerceIn(0.05f, 0.50f),
                        0.78f,
                    ),
                ),
            ),
        )
    }
}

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

const val CUSTOM_NOTE_COLOR_PREFIX = "custom:"

fun encodeCustomNoteColorKey(argb: Long): String =
    "$CUSTOM_NOTE_COLOR_PREFIX%08X".format(argb and 0xFFFFFFFFL)

fun parseCustomNoteColorArgb(colorKey: String?): Long? {
    val raw = colorKey?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val hex = when {
        raw.startsWith(CUSTOM_NOTE_COLOR_PREFIX, ignoreCase = true) ->
            raw.substring(CUSTOM_NOTE_COLOR_PREFIX.length).removePrefix("#")
        raw.startsWith("#") -> raw.removePrefix("#")
        else -> return null
    }
    val parsed = hex.toLongOrNull(16) ?: return null
    return when (hex.length) {
        6 -> (0xFF000000L or parsed)
        8 -> (parsed and 0xFFFFFFFFL)
        else -> null
    }
}

data class ResolvedNoteSurfaceColors(
    val cardColor: Color,
    val editorColor: Color,
    val ambientTint: Color,
)

fun resolveNoteSurfaceColors(
    colorKey: String?,
    isDark: Boolean,
): ResolvedNoteSurfaceColors {
    val customArgb = parseCustomNoteColorArgb(colorKey)
    if (customArgb == null) {
        val tone = NotePaperTone.fromKey(colorKey)
        return ResolvedNoteSurfaceColors(
            cardColor = tone.cardColor(isDark),
            editorColor = tone.editorColor(isDark),
            ambientTint = tone.swatchColor(isDark),
        )
    }

    val rawColor = Color(customArgb.toInt())
    val (hue, sat, value) = rgbToHsv(rawColor.red, rawColor.green, rawColor.blue)

    return if (isDark) {
        // Harmonious deep charcoal-tinted dark paper surface so #EFECE6 ink stays crisp
        val darkSat = (sat * 0.36f).coerceIn(0.04f, 0.36f)
        val darkCardVal = (0.14f + value * 0.08f).coerceIn(0.14f, 0.22f)
        val darkEditorVal = (darkCardVal - 0.04f).coerceAtLeast(0.10f)
        val darkSwatchVal = (darkCardVal + 0.08f).coerceAtMost(0.32f)
        ResolvedNoteSurfaceColors(
            cardColor = hsvToComposeColor(hue, darkSat, darkCardVal),
            editorColor = hsvToComposeColor(hue, darkSat, darkEditorVal),
            ambientTint = hsvToComposeColor(hue, (darkSat * 1.15f).coerceAtMost(0.45f), darkSwatchVal),
        )
    } else {
        // Harmonious sunlit pastel paper tint so #23201D ink stays crisp and legible
        val cardColor = if (rawColor.luminance() >= 0.72f) {
            lerp(Color(0xFFFAF9F4), rawColor, 0.78f)
        } else {
            val lightSat = (sat * 0.24f).coerceIn(0.04f, 0.24f)
            val lightVal = (0.91f + value * 0.05f).coerceIn(0.90f, 0.96f)
            hsvToComposeColor(hue, lightSat, lightVal)
        }
        val editorColor = lerp(Color(0xFFF6F4EE), cardColor, 0.85f)
        val ambientTint = lerp(cardColor, rawColor, 0.35f)
        ResolvedNoteSurfaceColors(
            cardColor = cardColor,
            editorColor = editorColor,
            ambientTint = ambientTint,
        )
    }
}

private fun rgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta <= 1e-5f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val sat = if (max <= 1e-5f) 0f else delta / max
    return Triple(hue, sat, max)
}

private fun hsvToComposeColor(hue: Float, sat: Float, value: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = sat.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
        green = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
        blue = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255),
    )
}
