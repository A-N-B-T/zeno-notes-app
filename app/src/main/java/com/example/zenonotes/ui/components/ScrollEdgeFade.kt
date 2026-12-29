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
                0.00f to backgroundColor.copy(alpha = 0.98f),
                0.26f to backgroundColor.copy(alpha = 0.90f),
                0.48f to backgroundColor.copy(alpha = 0.68f),
                0.70f to backgroundColor.copy(alpha = 0.36f),
                0.86f to backgroundColor.copy(alpha = 0.12f),
                1.00f to backgroundColor.copy(alpha = 0.00f),
            ),
        )

    /**
     * Bottom-edge fade strip placed immediately beneath the solid theme-matched top header.
     * Starts at 100% opaque [backgroundColor] for a seamless join with the solid header bar
     * and dissolves cleanly into transparent so scrolled cards never bleed behind header text.
     */
    fun topHeaderScrimBrush(backgroundColor: Color): Brush =
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to backgroundColor.copy(alpha = 1.00f),
                0.30f to backgroundColor.copy(alpha = 0.78f),
                0.64f to backgroundColor.copy(alpha = 0.34f),
                0.88f to backgroundColor.copy(alpha = 0.08f),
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
