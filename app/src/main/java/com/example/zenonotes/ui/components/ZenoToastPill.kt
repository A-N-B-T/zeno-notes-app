package com.example.zenonotes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Canonical bottom offset above navigation bar / IME insets used for EVERY toast popup
 * across the entire app (Home, Trash, Undo, Sync, Backup, and Note Editor).
 */
val ZenoToastDefaultBottomOffset: Dp = 84.dp

/**
 * Transparent breathing room kept *inside* the animated graphics layer of [ZenoToastHost]
 * so the offscreen alpha layer created while `alpha < 1f` never slices off the diffused
 * drop shadow around [ZenoToastPill].
 */
val ZenoToastShadowTopBleed: Dp = 24.dp
val ZenoToastShadowBottomBleed: Dp = 28.dp
val ZenoToastShadowHorizontalBleed: Dp = 24.dp

data class ZenoToastData(
    val id: Long,
    val message: String,
    val actionLabel: String? = null,
    val actionContentDescription: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMillis: Long = DEFAULT_DURATION_MS,
) {
    companion object {
        const val DEFAULT_DURATION_MS: Long = 2_800L
        const val UNDO_DURATION_MS: Long = 4_500L
    }
}

/**
 * Single app-wide toast controller ensuring only one popup is ever active at a time
 * (preventing stacking) while assigning every emission a fresh monotonic [ZenoToastData.id]
 * so repeated identical actions (such as consecutive swipe-to-trash or permanent deletes)
 * always play a crisp re-entry animation.
 */
@Stable
class ZenoToastHostState {
    private var nextId = 0L
    private var dismissJob: Job? = null

    var currentToast by mutableStateOf<ZenoToastData?>(null)
        private set

    val isVisible: Boolean
        get() = currentToast != null

    fun show(
        scope: CoroutineScope,
        message: String,
        actionLabel: String? = null,
        actionContentDescription: String? = null,
        onAction: (() -> Unit)? = null,
        durationMillis: Long = if (actionLabel != null) {
            ZenoToastData.UNDO_DURATION_MS
        } else {
            ZenoToastData.DEFAULT_DURATION_MS
        },
        autoDismiss: Boolean = true,
    ): Long {
        dismissJob?.cancel()
        dismissJob = null

        val id = ++nextId
        currentToast = ZenoToastData(
            id = id,
            message = message,
            actionLabel = actionLabel,
            actionContentDescription = actionContentDescription,
            onAction = onAction,
            durationMillis = durationMillis,
        )

        if (autoDismiss) {
            dismissJob = scope.launch {
                delay(durationMillis)
                if (currentToast?.id == id) {
                    currentToast = null
                }
            }
        }
        return id
    }

    fun dismiss(expectedId: Long? = null) {
        if (expectedId != null && currentToast?.id != expectedId) return
        dismissJob?.cancel()
        dismissJob = null
        currentToast = null
    }
}

/**
 * Single unified bottom toast host for the entire app.
 *
 * Uses one slot with sequential non-overlapping handoff:
 * - Fresh appearance: smooth bottom-rise (`22.dp`) + gentle scale (`0.94 -> 1.0`) + fade.
 * - Replacement while visible (e.g., rapid swipe-delete or consecutive Trash deletes):
 *   snappy `85ms` dip-out followed immediately by the same smooth bottom-rise so two popups
 *   never stack on top of each other and every new event gives clear visual confirmation.
 * - Dismissal: unhurried smooth glide-down + fade-out with zero shadow clipping.
 */
@Composable
fun ZenoToastHost(
    hostState: ZenoToastHostState,
    modifier: Modifier = Modifier,
    bottomOffset: Dp = ZenoToastDefaultBottomOffset,
) {
    val density = LocalDensity.current
    val slideOffsetPx = remember(density) { with(density) { 22.dp.toPx() } }

    var displayedToast by remember { mutableStateOf<ZenoToastData?>(null) }
    var isExiting by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    val targetToast = hostState.currentToast
    LaunchedEffect(targetToast?.id) {
        if (targetToast == null) {
            if (displayedToast != null) {
                isExiting = true
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = ZenoMotion.glideExitTween(220),
                )
                displayedToast = null
                isExiting = false
            }
        } else {
            val isReplacingVisible = displayedToast != null &&
                displayedToast?.id != targetToast.id &&
                progress.value > 0.05f
            if (isReplacingVisible) {
                isExiting = true
                val quickExitMs = (85f * progress.value).roundToInt().coerceIn(35, 85)
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = quickExitMs, easing = ZenoMotion.GlideExitEasing),
                )
            }
            displayedToast = targetToast
            isExiting = false
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = ZenoMotion.glideTween(340),
            )
        }
    }

    val toast = displayedToast
    val p = progress.value.coerceIn(0f, 1f)
    if (toast != null && p > 0.001f) {
        val alpha = if (isExiting) p else (p / 0.72f).coerceIn(0f, 1f)
        val scale = if (isExiting) (0.96f + 0.04f * p) else (0.94f + 0.06f * p)
        val translationY = slideOffsetPx * (1f - p)
        val canInvokeAction = !isExiting && targetToast?.id == toast.id

        Box(
            modifier = modifier
                .padding(bottom = (bottomOffset - ZenoToastShadowBottomBleed).coerceAtLeast(0.dp))
                .graphicsLayer {
                    this.alpha = alpha
                    this.scaleX = scale
                    this.scaleY = scale
                    this.translationY = translationY
                    this.transformOrigin = TransformOrigin(0.5f, 0.55f)
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = ZenoToastShadowHorizontalBleed,
                        end = ZenoToastShadowHorizontalBleed,
                        top = ZenoToastShadowTopBleed,
                        bottom = ZenoToastShadowBottomBleed,
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                ZenoToastPill(
                    message = toast.message,
                    actionLabel = toast.actionLabel,
                    actionContentDescription = toast.actionContentDescription,
                    onAction = toast.onAction?.let { action ->
                        {
                            if (canInvokeAction) {
                                action()
                            }
                        }
                    },
                )
            }
        }
    }
}

/**
 * Single compact, theme-matched floating toast pill used across the entire app
 * (Home, Trash, Sync, Undo, and Note Editor). Never stretches full-width and
 * matches the active Dark/Light theme instead of inverting it.
 */
@Composable
fun ZenoToastPill(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionContentDescription: String? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val hasAction = !actionLabel.isNullOrBlank() && onAction != null

    val containerColor = if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surfaceContainerLowest
    }
    val borderColor = if (isDark) {
        colorScheme.outlineVariant.copy(alpha = 0.72f)
    } else {
        colorScheme.outlineVariant.copy(alpha = 0.78f)
    }
    val textColor = colorScheme.onSurface
    val actionBg = colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.16f)
    val actionTextColor = if (isDark) {
        colorScheme.primary
    } else {
        lerp(colorScheme.primary, colorScheme.onSurface, 0.28f)
    }
    val ambientShadow = remember(isDark) {
        Shadow(
            radius = if (isDark) 12.dp else 11.dp,
            color = if (isDark) Color.Black else Color(0xFF23201D),
            offset = DpOffset(0.dp, if (isDark) 5.dp else 4.dp),
            alpha = if (isDark) 0.44f else 0.14f,
        )
    }
    val contactShadow = remember(isDark) {
        Shadow(
            radius = 3.dp,
            color = if (isDark) Color.Black else Color(0xFF23201D),
            offset = DpOffset(0.dp, 1.dp),
            alpha = if (isDark) 0.24f else 0.06f,
        )
    }

    // Use Canvas dropShadow instead of HWUI RenderNode shadowElevation so the shadow renders
    // identically during alpha < 1f enter/exit animations with zero light-source pop or jump.
    Surface(
        modifier = modifier
            .wrapContentSize()
            .widthIn(max = 320.dp)
            .dropShadow(shape = CircleShape, shadow = ambientShadow)
            .dropShadow(shape = CircleShape, shadow = contactShadow),
        shape = CircleShape,
        color = containerColor,
        contentColor = textColor,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .padding(
                    start = if (hasAction) 16.dp else 18.dp,
                    end = if (hasAction) 8.dp else 18.dp,
                    top = if (hasAction) 7.dp else 9.dp,
                    bottom = if (hasAction) 7.dp else 9.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 19.sp,
                ),
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )

            if (hasAction) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(actionBg)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .semantics {
                            contentDescription = actionContentDescription ?: actionLabel
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = actionTextColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
