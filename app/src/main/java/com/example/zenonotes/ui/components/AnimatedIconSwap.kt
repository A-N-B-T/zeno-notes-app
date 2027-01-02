package com.example.zenonotes.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal const val ICON_SWAP_DURATION_MS = 200
internal const val ICON_SWAP_MIN_SCALE = 0.75f
internal val ICON_SWAP_MAX_BLUR: Dp = 5.dp
private val ICON_SWAP_MIN_BLUR_EPSILON: Dp = 0.05.dp

internal fun resolveIconSwapBlurRadius(
    blurFraction: Float,
    maxBlur: Dp = ICON_SWAP_MAX_BLUR,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Dp {
    if (sdkInt < Build.VERSION_CODES.S || maxBlur <= 0.dp) return 0.dp
    val clamped = blurFraction.coerceIn(0f, 1f)
    val radius = maxBlur * clamped
    return if (radius > ICON_SWAP_MIN_BLUR_EPSILON) radius else 0.dp
}

internal fun resolveIconSwapScale(
    progress: Float,
    minScale: Float = ICON_SWAP_MIN_SCALE,
): Float {
    val clamped = progress.coerceIn(0f, 1f)
    return minScale + (1f - minScale) * clamped
}

internal fun resolveIconSwapAlpha(progress: Float): Float = progress.coerceIn(0f, 1f)

/**
 * Smooth "Icon swap" crossfade for stateful icon buttons:
 * - Outgoing icon scales down (`1f -> 0.75f`), fades out (`1f -> 0f`), and applies a brief
 *   unbounded blur (`0.dp -> 5.dp` on Android 12+).
 * - Incoming icon enters in reverse (`5.dp -> 0.dp` blur, `0.75f -> 1f` scale, `0f -> 1f` alpha)
 *   over ~200ms.
 * - Android version safety: `Modifier.blur` is applied strictly when
 *   `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`; older Android versions fall back cleanly
 *   to the exact same scale + alpha crossfade with zero crash.
 */
@Composable
fun <T> AnimatedIconSwap(
    targetState: T,
    modifier: Modifier = Modifier,
    durationMillis: Int = ICON_SWAP_DURATION_MS,
    minScale: Float = ICON_SWAP_MIN_SCALE,
    maxBlur: Dp = ICON_SWAP_MAX_BLUR,
    contentAlignment: Alignment = Alignment.Center,
    label: String = "AnimatedIconSwap",
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            (EnterTransition.None togetherWith ExitTransition.None)
                .using(SizeTransform(clip = false))
        },
        contentAlignment = contentAlignment,
        modifier = modifier,
        label = label,
    ) { state ->
        val progressState = transition.animateFloat(
            transitionSpec = {
                tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
            },
            label = "${label}_progress",
        ) { enterExitState ->
            if (enterExitState == EnterExitState.Visible) 1f else 0f
        }

        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && maxBlur > 0.dp) {
            val blurRadius = resolveIconSwapBlurRadius(
                blurFraction = 1f - progressState.value,
                maxBlur = maxBlur,
            )
            if (blurRadius > 0.dp) {
                Modifier.blur(
                    radius = blurRadius,
                    edgeTreatment = BlurredEdgeTreatment.Unbounded,
                )
            } else {
                Modifier
            }
        } else {
            Modifier
        }

        // Apply unbounded blur outside the scale/alpha graphicsLayer so HWUI never clips
        // the soft blur halo to the inner icon's tight bounds while alpha < 1f.
        Box(
            modifier = blurModifier,
            contentAlignment = contentAlignment,
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val progress = progressState.value
                    val scale = resolveIconSwapScale(progress = progress, minScale = minScale)
                    alpha = resolveIconSwapAlpha(progress)
                    scaleX = scale
                    scaleY = scale
                },
                contentAlignment = contentAlignment,
            ) {
                content(state)
            }
        }
    }
}
