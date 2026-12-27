package com.example.zenonotes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.zenonotes.ui.editor.SketchStroke
import com.example.zenonotes.ui.editor.isStrokeHitByEraserSegment
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SketchPadEraserTest {

    @Test
    fun eraserSwipeCrossingMiddleOfLongStrokeHitsEntireStroke() {
        val horizontalStroke = SketchStroke(
            points = listOf(Offset(50f, 200f), Offset(450f, 200f)),
            color = Color.Black,
            strokeWidthPx = 12f,
        )

        // Vertical swipe crossing right through the middle of the long segment
        assertTrue(
            isStrokeHitByEraserSegment(
                stroke = horizontalStroke,
                segStart = Offset(250f, 150f),
                segEnd = Offset(250f, 260f),
                eraserTolerancePx = 16f,
            ),
        )
    }

    @Test
    fun eraserTapNearStrokeWithinToleranceHitsStroke() {
        val stroke = SketchStroke(
            points = listOf(Offset(100f, 100f), Offset(200f, 120f), Offset(300f, 100f)),
            color = Color.Black,
            strokeWidthPx = 10f,
        )

        // Tap 15px away from the curve (threshold = 5 + 16 = 21px)
        assertTrue(
            isStrokeHitByEraserSegment(
                stroke = stroke,
                segStart = Offset(200f, 135f),
                segEnd = Offset(200f, 135f),
                eraserTolerancePx = 16f,
            ),
        )
    }

    @Test
    fun eraserFarFromStrokeDoesNotHitNeighboringStroke() {
        val topStroke = SketchStroke(
            points = listOf(Offset(50f, 100f), Offset(400f, 100f)),
            color = Color.Black,
            strokeWidthPx = 12f,
        )
        val bottomStroke = SketchStroke(
            points = listOf(Offset(50f, 260f), Offset(400f, 260f)),
            color = Color.Black,
            strokeWidthPx = 12f,
        )

        // Swipe only across topStroke
        val swipeStart = Offset(200f, 80f)
        val swipeEnd = Offset(200f, 120f)
        assertTrue(isStrokeHitByEraserSegment(topStroke, swipeStart, swipeEnd, eraserTolerancePx = 18f))
        assertFalse(isStrokeHitByEraserSegment(bottomStroke, swipeStart, swipeEnd, eraserTolerancePx = 18f))
    }

    @Test
    fun singleDotStrokeIsErasedByTapOrSwipe() {
        val dot = SketchStroke(
            points = listOf(Offset(180f, 180f)),
            color = Color.Black,
            strokeWidthPx = 14f,
        )

        assertTrue(
            isStrokeHitByEraserSegment(
                stroke = dot,
                segStart = Offset(170f, 185f),
                segEnd = Offset(195f, 185f),
                eraserTolerancePx = 14f,
            ),
        )
        assertFalse(
            isStrokeHitByEraserSegment(
                stroke = dot,
                segStart = Offset(300f, 300f),
                segEnd = Offset(340f, 320f),
                eraserTolerancePx = 14f,
            ),
        )
    }
}
