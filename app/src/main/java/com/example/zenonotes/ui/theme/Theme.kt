package com.example.zenonotes.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.zenonotes.data.preferences.ThemeMode

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_COLOR),
        label = label,
    )
    return animated
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animateThemeColor(target.primary, "primary"),
    onPrimary = animateThemeColor(target.onPrimary, "onPrimary"),
    primaryContainer = animateThemeColor(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animateThemeColor(target.onPrimaryContainer, "onPrimaryContainer"),
    secondary = animateThemeColor(target.secondary, "secondary"),
    onSecondary = animateThemeColor(target.onSecondary, "onSecondary"),
    secondaryContainer = animateThemeColor(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animateThemeColor(target.onSecondaryContainer, "onSecondaryContainer"),
    background = animateThemeColor(target.background, "background"),
    onBackground = animateThemeColor(target.onBackground, "onBackground"),
    surface = animateThemeColor(target.surface, "surface"),
    onSurface = animateThemeColor(target.onSurface, "onSurface"),
    surfaceVariant = animateThemeColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animateThemeColor(target.onSurfaceVariant, "onSurfaceVariant"),
    surfaceContainerLowest = animateThemeColor(target.surfaceContainerLowest, "surfaceContainerLowest"),
    surfaceContainerLow = animateThemeColor(target.surfaceContainerLow, "surfaceContainerLow"),
    surfaceContainer = animateThemeColor(target.surfaceContainer, "surfaceContainer"),
    surfaceContainerHigh = animateThemeColor(target.surfaceContainerHigh, "surfaceContainerHigh"),
    surfaceContainerHighest = animateThemeColor(target.surfaceContainerHighest, "surfaceContainerHighest"),
    outline = animateThemeColor(target.outline, "outline"),
    outlineVariant = animateThemeColor(target.outlineVariant, "outlineVariant"),
    inverseSurface = animateThemeColor(target.inverseSurface, "inverseSurface"),
    inverseOnSurface = animateThemeColor(target.inverseOnSurface, "inverseOnSurface"),
    inversePrimary = animateThemeColor(target.inversePrimary, "inversePrimary"),
)

@Composable
fun ZenoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColorArgb: Long? = null,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val targetScheme = buildZenoColorScheme(isDark = isDark, customAccentArgb = accentColorArgb)
    val animatedScheme = animateColorScheme(targetScheme)

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = ZenoTypography,
            content = content,
        )
    }
}
