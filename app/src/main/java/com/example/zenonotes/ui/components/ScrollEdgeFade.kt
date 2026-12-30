package com.example.zenonotes.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Smooth multi-stop vertical fading background brushes inspired by edge-to-edge
 * floating chrome scrims. Scrolling content glides underneath floating top/bottom
 * bars and dissolves softly into [backgroundColor] without harsh cutoff edges.
 */
object ScrollEdgeFade {
    fun topBrush(backgroundColor: Color): Brush =
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to backgroundColor.copy(alpha = 0.98f),
                0.26f to backgroundColor.copy(alpha = 0.90f),
                0.48f to backgroundColor.copy(alpha = 0.68f),
                0.70f to backgroundColor.copy(alpha = 0.36f),
                0.86f to backgroundColor.copy(alpha = 0.12f),
                1.00f to backgroundColor.copy(alpha = 0.00f),
            ),
        )

    fun bottomBrush(backgroundColor: Color): Brush =
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to backgroundColor.copy(alpha = 0.00f),
                0.16f to backgroundColor.copy(alpha = 0.14f),
                0.36f to backgroundColor.copy(alpha = 0.40f),
                0.58f to backgroundColor.copy(alpha = 0.70f),
                0.80f to backgroundColor.copy(alpha = 0.90f),
                1.00f to backgroundColor.copy(alpha = 0.98f),
            ),
        )
}

/**
 * Stops pointer hit-testing from passing through floating edge-fade chrome overlays
 * to the scrollable note grid underneath, without consuming events on [PointerEventPass.Initial]
 * or [PointerEventPass.Main] so interactive child controls (buttons, search field) remain
 * completely unaffected and no visual or accessibility semantics are altered.
 */
fun Modifier.blockScrollEdgeTouches(): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Final)
            }
        }
    }
