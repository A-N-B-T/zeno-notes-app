package com.example.zenonotes.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Smooth multi-stop vertical fading background brushes inspired by edge-to-edge
 * floating chrome scrims. Scrolling content glides underneath floating top/bottom
 * bars and dissolves softly into [backgroundColor] without harsh cutoff edges.
 */
object ScrollEdgeFade {
    fun topBrush(backgroundColor: Color): Brush =
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to backgroundColor.copy(alpha = 1.00f),
                0.76f to backgroundColor.copy(alpha = 1.00f),
                0.83f to backgroundColor.copy(alpha = 0.84f),
                0.90f to backgroundColor.copy(alpha = 0.48f),
                0.95f to backgroundColor.copy(alpha = 0.16f),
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
