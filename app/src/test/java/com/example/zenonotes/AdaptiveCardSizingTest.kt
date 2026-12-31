package com.example.zenonotes

import com.example.zenonotes.ui.components.ADAPTIVE_CARD_MAX_HEIGHT_DP
import com.example.zenonotes.ui.components.computeAdaptiveBodyMaxLines
import com.example.zenonotes.ui.components.computeAdaptiveCardMaxHeightDp
import com.example.zenonotes.ui.components.computeAdaptiveTextScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveCardSizingTest {

    private fun estimatedCardHeightDp(
        titleLines: Int,
        bodyLines: Int,
        titleLineHeightDp: Float = 25f,
        bodyLineHeightDp: Float = 21f,
    ): Float {
        val titleBlock = if (titleLines > 0) titleLines * titleLineHeightDp + 6f else 0f
        return 32f + titleBlock + bodyLines * bodyLineHeightDp + 12f + 20f
    }

    @Test
    fun longNoteWithOneLineTitle_isClearlyTallerThanShorterNotesWithTwoLineTitles() {
        val kitchenPrepTitle = "Sunday Kitchen Prep"
        val kitchenPrepBody =
            "Roasted heirloom tomatoes with garlic, thyme, and olive oil. Simmered with vegetable stock and finished with toasted pine nuts and cracked black pepper."

        val readingTitle = "Reading Highlights"
        val readingBody =
            "Good tools recede into the background until you need them. Thoughtful spacing and tactile feedback turn everyday note-taking into a calm ritual.\n\nAdditional evening notes: double-checked lighting, color harmony, and legibility across adaptive and grid layouts."

        val longTitle = "dfasdfasdfasd"
        val longBody = List(20) { "fsfasdfsadfr fwref asf w ef ewr f sadf asdf" }.joinToString("\n")

        val kitchenMax = computeAdaptiveCardMaxHeightDp(kitchenPrepTitle, kitchenPrepBody, false, false)
        val readingMax = computeAdaptiveCardMaxHeightDp(readingTitle, readingBody, false, false)
        val longMax = computeAdaptiveCardMaxHeightDp(longTitle, longBody, false, false)

        val kitchenLines = computeAdaptiveBodyMaxLines(kitchenMax, titleLines = 2, isPinnedWithoutTitle = false, 25f, 21f)
        val readingLines = computeAdaptiveBodyMaxLines(readingMax, titleLines = 2, isPinnedWithoutTitle = false, 25f, 21f)
        val longLines = computeAdaptiveBodyMaxLines(longMax, titleLines = 1, isPinnedWithoutTitle = false, 25f, 21f)

        val kitchenHeight = estimatedCardHeightDp(titleLines = 2, bodyLines = kitchenLines)
        val readingHeight = estimatedCardHeightDp(titleLines = 2, bodyLines = readingLines)
        val longHeight = estimatedCardHeightDp(titleLines = 1, bodyLines = longLines)

        assertTrue(
            "Long note ($longHeight dp) must be clearly taller than Reading Highlights ($readingHeight dp)",
            longHeight > readingHeight + 50f,
        )
        assertTrue(
            "Reading Highlights ($readingHeight dp) must be at least as tall as Sunday Kitchen Prep ($kitchenHeight dp)",
            readingHeight >= kitchenHeight,
        )
        assertTrue(
            "Long note ($longHeight dp) must respect the card ceiling ($ADAPTIVE_CARD_MAX_HEIGHT_DP dp)",
            longHeight <= ADAPTIVE_CARD_MAX_HEIGHT_DP,
        )
    }

    @Test
    fun untitledLongNote_usesFullCardCeilingInsteadOfShrinking() {
        val longBody = List(25) { "Long paragraph text with plenty of words to fill the adaptive card." }.joinToString("\n")
        val maxHeight = computeAdaptiveCardMaxHeightDp("", longBody, false, false)
        assertEquals(ADAPTIVE_CARD_MAX_HEIGHT_DP, maxHeight, 0.01f)

        val untitledLines = computeAdaptiveBodyMaxLines(maxHeight, titleLines = 0, isPinnedWithoutTitle = false, 25f, 21f)
        val twoLineTitleLines = computeAdaptiveBodyMaxLines(maxHeight, titleLines = 2, isPinnedWithoutTitle = false, 25f, 21f)

        val untitledHeight = estimatedCardHeightDp(titleLines = 0, bodyLines = untitledLines)
        val twoLineHeight = estimatedCardHeightDp(titleLines = 2, bodyLines = twoLineTitleLines)

        assertTrue("Untitled long note should show more body lines than 2-line title note", untitledLines > twoLineTitleLines)
        assertTrue("Untitled long note ($untitledHeight dp) should sit near the cap", untitledHeight >= 340f)
        assertTrue("Both heights must remain within the cap", untitledHeight <= ADAPTIVE_CARD_MAX_HEIGHT_DP && twoLineHeight <= ADAPTIVE_CARD_MAX_HEIGHT_DP)
    }

    @Test
    fun cardMaxHeight_scalesMonotonicallyAndCapsAtUpperLimit() {
        val shortMax = computeAdaptiveCardMaxHeightDp("Hi", "Short note.", false, false)
        val mediumMax = computeAdaptiveCardMaxHeightDp("Title", "word ".repeat(55), false, false)
        val longMax = computeAdaptiveCardMaxHeightDp("Title", "word ".repeat(200), false, false)
        val hugeMax = computeAdaptiveCardMaxHeightDp("Title", "word ".repeat(2000), false, false)

        assertTrue("Medium ($mediumMax) > short ($shortMax)", mediumMax > shortMax)
        assertTrue("Long ($longMax) > medium ($mediumMax)", longMax > mediumMax)
        assertEquals(ADAPTIVE_CARD_MAX_HEIGHT_DP, longMax, 0.01f)
        assertEquals(ADAPTIVE_CARD_MAX_HEIGHT_DP, hugeMax, 0.01f)
    }

    @Test
    fun bodyLines_fitCleanlyUnderLargeFontScaleWithoutClipping() {
        val scale = 1.3f
        val titleLh = 25f * scale
        val bodyLh = 21f * scale
        val lines = computeAdaptiveBodyMaxLines(
            maxCardHeightDp = ADAPTIVE_CARD_MAX_HEIGHT_DP,
            titleLines = 2,
            isPinnedWithoutTitle = false,
            titleLineHeightDp = titleLh,
            bodyLineHeightDp = bodyLh,
        )
        val totalHeight = estimatedCardHeightDp(
            titleLines = 2,
            bodyLines = lines,
            titleLineHeightDp = titleLh,
            bodyLineHeightDp = bodyLh,
        )
        assertTrue(
            "Scaled total height ($totalHeight dp) must fit within $ADAPTIVE_CARD_MAX_HEIGHT_DP dp",
            totalHeight <= ADAPTIVE_CARD_MAX_HEIGHT_DP,
        )
        assertTrue("Score should count both chars and words", computeAdaptiveTextScore("One", "two three") >= 15)
    }

    @Test
    fun adaptiveTextScore_matchesWhitespaceCollapseFormulaExactly() {
        val regex = Regex("[ \\t]+")
        fun referenceScore(title: String, content: String): Int {
            val normTitle = title.trim().replace(regex, " ")
            val normBody = content.trim().replace(regex, " ")
            val chars = normTitle.length + normBody.length
            val words = normTitle.split(Regex("\\s+")).count { it.isNotEmpty() } +
                normBody.split(Regex("\\s+")).count { it.isNotEmpty() }
            return maxOf(chars, words * 5)
        }

        val samples = listOf(
            "" to "",
            "   \t\n  " to "  \n\t ",
            "  Hello   \t  world  " to "Line 1\n\nLine   2\t\tLine 3",
            "Autumn Coastal Walk" to "Early morning mist along the cliff path.\nWarm light broke through.",
            "a b c d e f" to "x  y\tz\nw",
        )
        for ((title, body) in samples) {
            assertEquals(
                "Mismatch for title='$title' body='$body'",
                referenceScore(title, body),
                computeAdaptiveTextScore(title, body),
            )
        }
    }
}
