package com.example.zenonotes.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import kotlin.math.abs

internal const val SCROLL_JUMP_IDLE_HIDE_DELAY_MS = 2_500L
internal const val SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS = 1_750L
internal const val SCROLL_JUMP_DEFAULT_DEADZONE_PX = 30f

internal enum class ScrollJumpDirection {
    UP,
    DOWN,
}

/**
 * Pure state machine managing visibility, direction, deadzone filtering, edge flipping,
 * programmatic jump lifecycle, and suppression guards for the Home floating scroll button.
 */
@Stable
internal class HomeScrollJumpController(
    private val deadzonePx: Float = SCROLL_JUMP_DEFAULT_DEADZONE_PX,
    private val scrollBoundsProvider: (() -> Pair<Boolean, Boolean>)? = null,
) {
    var isVisible by mutableStateOf(false)
        private set

    var direction by mutableStateOf(ScrollJumpDirection.DOWN)
        private set

    var hideDelayMs by mutableLongStateOf(SCROLL_JUMP_IDLE_HIDE_DELAY_MS)
        private set

    var activityNonce by mutableIntStateOf(0)
        private set

    var isProgrammaticScrolling by mutableStateOf(false)
        private set

    private var accumulatedDeltaPx: Float = 0f
    private var lastCanScrollBackward: Boolean = false
    private var lastCanScrollForward: Boolean = false
    private var suppressed: Boolean = false

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (consumed.y != 0f) {
                val (canBack, canFwd) = scrollBoundsProvider?.invoke()
                    ?: (lastCanScrollBackward to lastCanScrollForward)
                onUserScrollDelta(
                    consumedY = consumed.y,
                    canScrollBackward = canBack,
                    canScrollForward = canFwd,
                )
            }
            return Offset.Zero
        }
    }

    /**
     * Synchronizes scroll bounds and suppression guards (selection mode, drag-reorder,
     * IME keyboard open, toast pill visible, overlays open).
     */
    fun updateEnvironment(
        canScrollBackward: Boolean,
        canScrollForward: Boolean,
        isScrollInProgress: Boolean,
        isSuppressed: Boolean,
    ) {
        lastCanScrollBackward = canScrollBackward
        lastCanScrollForward = canScrollForward
        suppressed = isSuppressed

        val isScrollable = canScrollBackward || canScrollForward
        if (!isScrollable || isSuppressed) {
            if (isVisible) {
                isVisible = false
            }
            accumulatedDeltaPx = 0f
            return
        }

        if (!isScrollInProgress && !isProgrammaticScrolling) {
            accumulatedDeltaPx = 0f
        }

        if (isProgrammaticScrolling) {
            return
        }

        // Edge handling: reaching absolute top switches to Down; reaching absolute bottom switches to Up.
        // Only runs while the button is already visible so initial app launch, tiny sub-deadzone taps,
        // or programmatic resets (e.g. clearing search) never pop up the button unprompted.
        val reachedTop = !canScrollBackward && canScrollForward
        val reachedBottom = !canScrollForward && canScrollBackward

        if (isVisible && reachedTop && direction != ScrollJumpDirection.DOWN) {
            direction = ScrollJumpDirection.DOWN
            hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
            activityNonce++
        } else if (isVisible && reachedBottom && direction != ScrollJumpDirection.UP) {
            direction = ScrollJumpDirection.UP
            hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
            activityNonce++
        }
    }

    /**
     * Processes vertical scroll delta from [NestedScrollConnection.onPostScroll].
     * In Compose screen coordinates:
     * - `consumedY < 0` -> finger moved up -> scrolling DOWN toward the bottom of the list.
     * - `consumedY > 0` -> finger moved down -> scrolling UP toward the top of the list.
     */
    fun onUserScrollDelta(
        consumedY: Float,
        canScrollBackward: Boolean = lastCanScrollBackward,
        canScrollForward: Boolean = lastCanScrollForward,
    ) {
        lastCanScrollBackward = canScrollBackward
        lastCanScrollForward = canScrollForward

        val isScrollable = canScrollBackward || canScrollForward
        if (!isScrollable || suppressed || isProgrammaticScrolling || consumedY == 0f) {
            return
        }

        // Reset accumulation immediately on direction reversal so flipping feels crisp
        if (accumulatedDeltaPx != 0f && (accumulatedDeltaPx > 0f) != (consumedY > 0f)) {
            accumulatedDeltaPx = consumedY
        } else {
            val maxAccum = deadzonePx * 4f
            accumulatedDeltaPx = (accumulatedDeltaPx + consumedY).coerceIn(-maxAccum, maxAccum)
        }

        // While already visible, any ongoing scroll movement resets the inactivity countdown
        if (isVisible) {
            hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
            activityNonce++
        }

        if (abs(accumulatedDeltaPx) < deadzonePx) {
            return
        }

        val desiredDirection = when {
            !canScrollBackward && canScrollForward -> ScrollJumpDirection.DOWN
            !canScrollForward && canScrollBackward -> ScrollJumpDirection.UP
            accumulatedDeltaPx < 0f -> ScrollJumpDirection.DOWN
            else -> ScrollJumpDirection.UP
        }

        direction = desiredDirection
        isVisible = true
        hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
        activityNonce++
    }

    fun onProgrammaticJumpStarted() {
        isProgrammaticScrolling = true
        accumulatedDeltaPx = 0f
    }

    fun onProgrammaticJumpFinished(
        canScrollBackward: Boolean,
        canScrollForward: Boolean,
        wasInterrupted: Boolean = false,
    ) {
        lastCanScrollBackward = canScrollBackward
        lastCanScrollForward = canScrollForward
        isProgrammaticScrolling = false
        accumulatedDeltaPx = 0f

        val isScrollable = canScrollBackward || canScrollForward
        if (!isScrollable || suppressed) {
            isVisible = false
            return
        }

        if (!wasInterrupted) {
            when {
                !canScrollBackward && canScrollForward -> direction = ScrollJumpDirection.DOWN
                !canScrollForward && canScrollBackward -> direction = ScrollJumpDirection.UP
            }
            if (isVisible) {
                hideDelayMs = SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS
                activityNonce++
            }
        }
    }

    fun onViewModeChanged() {
        accumulatedDeltaPx = 0f
        isProgrammaticScrolling = false
    }

    fun onAutoHideTimeout() {
        isVisible = false
        accumulatedDeltaPx = 0f
    }
}

internal suspend fun LazyGridState.smoothScrollToVeryBottom() {
    val totalItems = layoutInfo.totalItemsCount
    if (totalItems <= 0) return
    animateScrollToItem(index = totalItems - 1)
    withFrameNanos { }

    var attempts = 0
    while (canScrollForward && attempts < 4) {
        attempts++
        val info = layoutInfo
        val maxBottom = info.visibleItemsInfo.maxOfOrNull { it.offset.y + it.size.height } ?: break
        val remaining = (maxBottom + info.afterContentPadding - info.viewportEndOffset).toFloat()
        val delta = if (remaining > 1f) remaining else (info.viewportSize.height * 0.35f).coerceAtLeast(120f)
        animateScrollBy(
            value = delta,
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideEasing),
        )
        withFrameNanos { }
    }
}

internal suspend fun LazyStaggeredGridState.smoothScrollToVeryBottom() {
    val totalItems = layoutInfo.totalItemsCount
    if (totalItems <= 0) return
    animateScrollToItem(index = totalItems - 1)
    withFrameNanos { }

    var attempts = 0
    while (canScrollForward && attempts < 4) {
        attempts++
        val info = layoutInfo
        val maxBottom = info.visibleItemsInfo.maxOfOrNull { it.offset.y + it.size.height } ?: break
        val remaining = (maxBottom + info.afterContentPadding - info.viewportEndOffset).toFloat()
        val delta = if (remaining > 1f) remaining else (info.viewportSize.height * 0.35f).coerceAtLeast(120f)
        animateScrollBy(
            value = delta,
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideEasing),
        )
        withFrameNanos { }
    }
}

/**
 * Compact, calm circular floating scroll jump button matching Zeno Notes' floating dock
 * surface, hairline border, and soft elevation in both Light and Dark themes.
 */
@Composable
internal fun HomeScrollJumpButton(
    visible: Boolean,
    direction: ScrollJumpDirection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val containerColor = if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surfaceContainerLowest
    }
    val borderColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.56f else 0.62f)
    val iconTint = colorScheme.onSurface.copy(alpha = if (isDark) 0.88f else 0.82f)
    val buttonShadow = if (isDark) {
        Color.Black.copy(alpha = 0.52f)
    } else {
        Color(0xFF23201D).copy(alpha = 0.14f)
    }

    val arrowRotation by animateFloatAsState(
        targetValue = if (direction == ScrollJumpDirection.UP) 0f else 180f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "homeScrollJumpArrowRotation",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideEasing),
        ) + scaleIn(
            animationSpec = tween(durationMillis = 240, easing = ZenoMotion.GlideEasing),
            initialScale = 0.84f,
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 240, easing = ZenoMotion.GlideEasing),
            initialOffsetY = { it / 3 },
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
        ) + scaleOut(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
            targetScale = 0.84f,
        ) + slideOutVertically(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
            targetOffsetY = { it / 3 },
        ),
        modifier = modifier,
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            contentColor = iconTint,
            border = BorderStroke(0.75.dp, borderColor),
            modifier = Modifier
                .size(42.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = buttonShadow,
                    spotColor = buttonShadow,
                )
                .semantics {
                    contentDescription = if (direction == ScrollJumpDirection.UP) {
                        "Scroll to top"
                    } else {
                        "Scroll to bottom"
                    }
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            rotationZ = arrowRotation
                        },
                )
            }
        }
    }
}
