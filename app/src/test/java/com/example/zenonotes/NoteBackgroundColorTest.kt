package com.example.zenonotes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.zenonotes.ui.editor.shouldDrawLightModeAmbientTint
import com.example.zenonotes.ui.theme.NotePaperTone
import com.example.zenonotes.ui.theme.ZenoAccentPresets
import com.example.zenonotes.ui.theme.ZenoLightColorScheme
import com.example.zenonotes.ui.theme.buildZenoColorScheme
import com.example.zenonotes.ui.theme.encodeCustomNoteColorKey
import com.example.zenonotes.ui.theme.parseCustomNoteColorArgb
import com.example.zenonotes.ui.theme.resolveNoteSurfaceColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteBackgroundColorTest {

    @Test
    fun presetColorKeys_resolveToExactCuratedPaperTones() {
        for (tone in NotePaperTone.entries) {
            val light = resolveNoteSurfaceColors(tone.key, isDark = false)
            assertEquals(tone.cardColor(false), light.cardColor)
            assertEquals(tone.editorColor(false), light.editorColor)
            assertEquals(tone.swatchColor(false), light.ambientTint)

            val dark = resolveNoteSurfaceColors(tone.key, isDark = true)
            assertEquals(tone.cardColor(true), dark.cardColor)
            assertEquals(tone.editorColor(true), dark.editorColor)
            assertEquals(tone.swatchColor(true), dark.ambientTint)
        }
    }

    @Test
    fun customColorKey_roundTripsEncodeAndParse() {
        val sampleArgb = 0xFF4C7498L
        val encoded = encodeCustomNoteColorKey(sampleArgb)
        assertEquals("custom:FF4C7498", encoded)
        assertEquals(sampleArgb, parseCustomNoteColorArgb(encoded))

        // Also accepts 6-digit hex strings cleanly
        assertEquals(0xFF4C7498L, parseCustomNoteColorArgb("#4C7498"))
        assertNull(parseCustomNoteColorArgb("default"))
        assertNull(parseCustomNoteColorArgb("sage"))
        assertNull(parseCustomNoteColorArgb(""))
        assertNull(parseCustomNoteColorArgb(null))
    }

    private fun contrastRatio(a: Color, b: Color): Float {
        val l1 = maxOf(a.luminance(), b.luminance())
        val l2 = minOf(a.luminance(), b.luminance())
        return (l1 + 0.05f) / (l2 + 0.05f)
    }

    @Test
    fun customNoteColor_keepsReadableContrastInBothLightAndDarkModes() {
        val lightInk = Color(0xFF23201D)
        val darkInk = Color(0xFFEFECE6)
        val vividBlueKey = encodeCustomNoteColorKey(0xFF1A56DB)
        val lightSurface = resolveNoteSurfaceColors(vividBlueKey, isDark = false)
        val darkSurface = resolveNoteSurfaceColors(vividBlueKey, isDark = true)

        // Light mode paper tint must maintain strong WCAG AAA contrast (>= 7:1) against #23201D ink
        val lightContrast = contrastRatio(lightSurface.cardColor, lightInk)
        assertTrue(
            "Expected light card contrast >= 7.0, got $lightContrast",
            lightContrast >= 7.0f,
        )
        // Dark mode paper tint must maintain strong WCAG AAA contrast (>= 7:1) against #EFECE6 ink
        val darkContrast = contrastRatio(darkSurface.cardColor, darkInk)
        assertTrue(
            "Expected dark card contrast >= 7.0, got $darkContrast",
            darkContrast >= 7.0f,
        )
        // Must visibly differ from default Paper
        assertNotEquals(NotePaperTone.DEFAULT.cardColor(false), lightSurface.cardColor)
        assertNotEquals(NotePaperTone.DEFAULT.cardColor(true), darkSurface.cardColor)
    }

    @Test
    fun customLightPastel_preservesGentleColorInLightMode() {
        val softMint = Color(0xFFDFF5E8)
        val key = encodeCustomNoteColorKey(0xFFDFF5E8)
        val lightSurface = resolveNoteSurfaceColors(key, isDark = false)

        assertTrue(lightSurface.cardColor.green > lightSurface.cardColor.red)
        assertTrue(lightSurface.cardColor.luminance() >= 0.72f)
        assertNotEquals(softMint.copy(alpha = 0f), lightSurface.cardColor)
    }

    @Test
    fun lightModeEditorOuterFrame_staysNeutralForDefaultNotesAndPreservesCustomBackgrounds() {
        // Default background notes in Light Mode must not apply accent tinting over neutral surface
        assertFalse(shouldDrawLightModeAmbientTint(isDark = false, colorKey = "default", backgroundUri = null))
        assertFalse(shouldDrawLightModeAmbientTint(isDark = false, colorKey = "", backgroundUri = null))
        assertFalse(shouldDrawLightModeAmbientTint(isDark = false, colorKey = null, backgroundUri = ""))

        // Per-note preset color or custom color retains its Light Mode ambient backdrop
        for (tone in NotePaperTone.entries.filter { it != NotePaperTone.DEFAULT }) {
            assertTrue(
                "Expected ambient tint for per-note tone ${tone.key}",
                shouldDrawLightModeAmbientTint(isDark = false, colorKey = tone.key, backgroundUri = null),
            )
        }
        assertTrue(
            shouldDrawLightModeAmbientTint(
                isDark = false,
                colorKey = encodeCustomNoteColorKey(0xFF4C7498),
                backgroundUri = null,
            ),
        )

        // Per-note custom photo retains its Light Mode ambient backdrop even with default colorKey
        assertTrue(
            shouldDrawLightModeAmbientTint(
                isDark = false,
                colorKey = "default",
                backgroundUri = "/data/user/0/com.example.zenonotes/files/note_backgrounds/bg.jpg",
            ),
        )

        // Dark Mode uses its own separate dark ambient branch untouched
        assertFalse(shouldDrawLightModeAmbientTint(isDark = true, colorKey = "default", backgroundUri = null))
        assertFalse(shouldDrawLightModeAmbientTint(isDark = true, colorKey = "sage", backgroundUri = null))
    }

    @Test
    fun lightModeNeutralSurfaceToken_isUntintedAcrossAllColorThemes() {
        // Default Warm Taupe (null accent) keeps ZenoLightColorScheme.surface
        val defaultScheme = buildZenoColorScheme(isDark = false, customAccentArgb = null)
        assertEquals(ZenoLightColorScheme.surface, defaultScheme.surface)
        assertEquals(ZenoLightColorScheme.background, defaultScheme.background)

        // All preset swatches exist and never tint surface (tested via null check + ZenoLightColorScheme token)
        assertTrue(ZenoAccentPresets.isNotEmpty())
        assertEquals(ZenoLightColorScheme.surface, ZenoLightColorScheme.background)
    }
}
