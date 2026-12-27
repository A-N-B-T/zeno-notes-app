package com.example.zenonotes.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Shared silky-smooth gliding motion tokens for Zeno Notes.
 * Uses unhurried exponential-out deceleration curves rather than snappy/abrupt springs
 * so panels, popovers, cards, and theme shifts glide effortlessly like butter.
 */
object ZenoMotion {
    val GlideEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val GlideExitEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    const val DURATION_ENTER = 360
    const val DURATION_EXIT = 250
    const val DURATION_ACCORDION = 340
    const val DURATION_COLOR = 380
    const val DURATION_SCREEN_ENTER = 420
    const val DURATION_SCREEN_EXIT = 300

    fun <T> glideTween(durationMillis: Int = DURATION_ENTER): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMillis, easing = GlideEasing)

    fun <T> glideExitTween(durationMillis: Int = DURATION_EXIT): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMillis, easing = GlideExitEasing)

    val sizeGlideSpec: FiniteAnimationSpec<IntSize> =
        tween(durationMillis = DURATION_ACCORDION, easing = GlideEasing)

    val cardPlacementSpec: FiniteAnimationSpec<IntOffset> =
        spring(
            dampingRatio = 0.92f,
            stiffness = 240f,
        )

    val gentleSpringFloat: FiniteAnimationSpec<Float> =
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 240f,
        )

    val cardLiftSpring: FiniteAnimationSpec<Float> =
        spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium,
        )

    val dropSettleSpring: FiniteAnimationSpec<Float> =
        spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMedium,
        )
}
