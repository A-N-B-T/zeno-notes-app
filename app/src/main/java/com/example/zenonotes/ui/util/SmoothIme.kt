package com.example.zenonotes.ui.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity

/**
 * Smoothly tracks the IME keyboard lift above the navigation bar in pixels.
 *
 * - Rising (keyboard opening): uses a responsive critically-damped spring so floating
 *   bottom bars glide up smoothly right above the rising keyboard without lagging behind.
 * - Descending (keyboard closing): uses a gentler critically-damped glide spring
 *   (`dampingRatio = 0.95f`, `stiffness = 175f`) so bottom bars settle smoothly instead of
 *   snapping/dropping abruptly with Android's fast system IME dismiss animation.
 *
 * Read [State.value] inside `Modifier.graphicsLayer { translationY = -liftPx.value }`
 * so the entire motion executes on the GPU with zero per-frame layout passes.
 */
@Composable
fun rememberSmoothImeLiftPx(): State<Float> {
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val targetLiftPx = (imeBottomPx - navBottomPx).coerceAtLeast(0).toFloat()

    val animatedLift = remember { Animatable(targetLiftPx) }

    LaunchedEffect(targetLiftPx) {
        val isOpening = targetLiftPx > animatedLift.value
        val spec = if (isOpening) {
            spring<Float>(
                dampingRatio = 0.96f,
                stiffness = 460f,
            )
        } else {
            spring<Float>(
                dampingRatio = 0.95f,
                stiffness = 175f,
            )
        }
        animatedLift.animateTo(
            targetValue = targetLiftPx,
            animationSpec = spec,
        )
    }

    return animatedLift.asState()
}
