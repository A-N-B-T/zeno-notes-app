package com.example.zenonotes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.zenonotes.ui.editor.shouldDrawEditorAmbientTint
import com.example.zenonotes.ui.theme.NotePaperTone
import com.example.zenonotes.ui.theme.ZenoAccentPresets
import com.example.zenonotes.ui.theme.ZenoDarkColorScheme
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
    fun editorOuterFrame_staysNeutralAcrossDefaultColoredAndPhotoNotes() {
        // Default background notes (in both Light and Dark Mode) never draw accent/color tinting
        assertFalse(shouldDrawEditorAmbientTint(colorKey = "default", backgroundUri = null))
        assertFalse(shouldDrawEditorAmbientTint(colorKey = "", backgroundUri = null))
        assertFalse(shouldDrawEditorAmbientTint(colorKey = null, backgroundUri = ""))

        // Per-note preset colors and custom colors also stay strictly on neutral surface
        // (no app Color theme / primaryAccent wash behind the rounded note card)
        for (tone in NotePaperTone.entries) {
            assertFalse(
                "Expected no ambient accent tint for per-note tone ${tone.key}",
                shouldDrawEditorAmbientTint(colorKey = tone.key, backgroundUri = null),
            )
        }
        assertFalse(
            shouldDrawEditorAmbientTint(
                colorKey = encodeCustomNoteColorKey(0xFF4C7498),
                backgroundUri = null,
            ),
        )

        // Custom photo backgrounds also never bleed Color theme tint behind the blurred photo aura
        assertFalse(
            shouldDrawEditorAmbientTint(
                colorKey = "default",
                backgroundUri = "/data/user/0/com.example.zenonotes/files/note_backgrounds/bg.jpg",
            ),
        )
        assertFalse(
            shouldDrawEditorAmbientTint(
                colorKey = NotePaperTone.SAGE.key,
                backgroundUri = "/data/user/0/com.example.zenonotes/files/note_backgrounds/bg.jpg",
            ),
        )
    }

    @Test
    fun lightAndDarkNeutralSurfaceTokens_areUntintedAcrossAllColorThemes() {
        // Default Warm Taupe (null accent) keeps neutral surface in both Light and Dark Mode
        val lightScheme = buildZenoColorScheme(isDark = false, customAccentArgb = null)
        assertEquals(ZenoLightColorScheme.surface, lightScheme.surface)
        assertEquals(ZenoLightColorScheme.background, lightScheme.background)

        val darkScheme = buildZenoColorScheme(isDark = true, customAccentArgb = null)
        assertEquals(ZenoDarkColorScheme.surface, darkScheme.surface)
        assertEquals(ZenoDarkColorScheme.background, darkScheme.background)

        assertTrue(ZenoAccentPresets.isNotEmpty())
        assertEquals(ZenoLightColorScheme.surface, ZenoLightColorScheme.background)
        assertEquals(ZenoDarkColorScheme.surface, ZenoDarkColorScheme.background)
    }

    @Test
    fun noteBackgroundMenuSwatches_andPaperCards_areVisiblyDistinctAndReadable() {
        val lightMenuContainer = ZenoLightColorScheme.surfaceContainer
        val darkMenuContainer = ZenoDarkColorScheme.surfaceContainer
        val lightInk = Color(0xFF23201D)
        val darkInk = Color(0xFFEFECE6)

        for (tone in NotePaperTone.entries.filter { it != NotePaperTone.DEFAULT }) {
            // Menu swatches stand out clearly from the menu container in both Light and Dark modes
            val lightSwatchContrast = contrastRatio(tone.swatchColor(false), lightMenuContainer)
            val darkSwatchContrast = contrastRatio(tone.swatchColor(true), darkMenuContainer)
            assertTrue(
                "Expected visible light menu swatch for ${tone.key}, contrast=$lightSwatchContrast",
                lightSwatchContrast >= 2.2f,
            )
            assertTrue(
                "Expected visible dark menu swatch for ${tone.key}, contrast=$darkSwatchContrast",
                darkSwatchContrast >= 3.0f,
            )

            // Colored note paper surfaces are visibly tinted while preserving WCAG AAA ink contrast (>= 10:1)
            val lightCard = tone.cardColor(false)
            val darkCard = tone.cardColor(true)
            assertTrue(
                "Expected light card ${tone.key} luminance in [0.65, 0.78], got ${lightCard.luminance()}",
                lightCard.luminance() in 0.65f..0.78f,
            )
            assertTrue(
                "Expected dark card ${tone.key} luminance in [0.02, 0.05], got ${darkCard.luminance()}",
                darkCard.luminance() in 0.02f..0.05f,
            )
            assertTrue(
                "Expected WCAG AAA light ink contrast >= 10.0 for ${tone.key}",
                contrastRatio(lightCard, lightInk) >= 10.0f,
            )
            assertTrue(
                "Expected WCAG AAA dark ink contrast >= 10.0 for ${tone.key}",
                contrastRatio(darkCard, darkInk) >= 10.0f,
            )
        }
    }
}
