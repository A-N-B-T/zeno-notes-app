package com.example.zenonotes

import android.os.Build
import androidx.compose.ui.unit.dp
import com.example.zenonotes.ui.components.ICON_SWAP_DURATION_MS
import com.example.zenonotes.ui.components.ICON_SWAP_MAX_BLUR
import com.example.zenonotes.ui.components.ICON_SWAP_MIN_SCALE
import com.example.zenonotes.ui.components.resolveIconSwapAlpha
import com.example.zenonotes.ui.components.resolveIconSwapBlurRadius
import com.example.zenonotes.ui.components.resolveIconSwapScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimatedIconSwapTest {

    @Test
    fun defaultsStayWithinRequestedSpecRanges() {
        assertTrue(ICON_SWAP_DURATION_MS in 180..220)
        assertEquals(0.75f, ICON_SWAP_MIN_SCALE, 0.0001f)
        assertTrue(ICON_SWAP_MAX_BLUR in 4.dp..6.dp)
    }

    @Test
    fun blurRadiusIsDisabledBelowAndroid12() {
        val preSLevels = listOf(
            Build.VERSION_CODES.N,
            Build.VERSION_CODES.O,
            Build.VERSION_CODES.Q,
            Build.VERSION_CODES.R,
        )
        for (sdk in preSLevels) {
            assertEquals(
                "Blur must stay 0.dp on API $sdk (< Android 12)",
                0.dp,
                resolveIconSwapBlurRadius(blurFraction = 1f, maxBlur = 5.dp, sdkInt = sdk),
            )
            assertEquals(
                0.dp,
                resolveIconSwapBlurRadius(blurFraction = 0.5f, maxBlur = 5.dp, sdkInt = sdk),
            )
        }
    }

    @Test
    fun blurRadiusInterpolatesCleanlyOnAndroid12AndUp() {
        val apiS = Build.VERSION_CODES.S
        assertEquals(0.dp, resolveIconSwapBlurRadius(blurFraction = 0f, maxBlur = 5.dp, sdkInt = apiS))
        assertEquals(2.5.dp, resolveIconSwapBlurRadius(blurFraction = 0.5f, maxBlur = 5.dp, sdkInt = apiS))
        assertEquals(5.dp, resolveIconSwapBlurRadius(blurFraction = 1f, maxBlur = 5.dp, sdkInt = apiS))

        // Out-of-bounds fractions clamp cleanly and tiny sub-pixel blur snaps to 0.dp
        assertEquals(5.dp, resolveIconSwapBlurRadius(blurFraction = 1.4f, maxBlur = 5.dp, sdkInt = apiS))
        assertEquals(0.dp, resolveIconSwapBlurRadius(blurFraction = -0.2f, maxBlur = 5.dp, sdkInt = apiS))
        assertEquals(0.dp, resolveIconSwapBlurRadius(blurFraction = 0.005f, maxBlur = 5.dp, sdkInt = apiS))
    }

    @Test
    fun scaleAndAlphaMatchReverseEnterExitBounds() {
        // Hidden / outgoing end / incoming start
        assertEquals(0.75f, resolveIconSwapScale(progress = 0f), 0.0001f)
        assertEquals(0f, resolveIconSwapAlpha(progress = 0f), 0.0001f)

        // Midpoint
        assertEquals(0.875f, resolveIconSwapScale(progress = 0.5f), 0.0001f)
        assertEquals(0.5f, resolveIconSwapAlpha(progress = 0.5f), 0.0001f)

        // Settled visible state
        assertEquals(1f, resolveIconSwapScale(progress = 1f), 0.0001f)
        assertEquals(1f, resolveIconSwapAlpha(progress = 1f), 0.0001f)

        // Clamping guards
        assertEquals(0.75f, resolveIconSwapScale(progress = -0.5f), 0.0001f)
        assertEquals(1f, resolveIconSwapScale(progress = 1.5f), 0.0001f)
        assertEquals(0f, resolveIconSwapAlpha(progress = -0.5f), 0.0001f)
        assertEquals(1f, resolveIconSwapAlpha(progress = 1.5f), 0.0001f)
    }
}
