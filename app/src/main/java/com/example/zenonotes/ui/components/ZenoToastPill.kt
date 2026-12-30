package com.example.zenonotes.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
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

/**
 * Transparent breathing room kept *inside* animated toast hosts ([ZenoToastPopup],
 * `SnackbarHost`) so the offscreen alpha compositing layer created while `alpha < 1f`
 * never slices off the diffused drop shadow around [ZenoToastPill].
 */
val ZenoToastShadowTopBleed: Dp = 24.dp
val ZenoToastShadowBottomBleed: Dp = 28.dp
val ZenoToastShadowHorizontalBleed: Dp = 24.dp

/**
 * Smooth bottom-rising overlay wrapper for [ZenoToastPill] that reserves shadow bleed
 * inside the animated layer so enter/exit transitions glide cleanly with zero shadow clipping.
 */
@Composable
fun ZenoToastPopup(
    visible: Boolean,
    bottomOffset: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val slideOffsetPx = remember(density) { with(density) { 22.dp.roundToPx() } }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = ZenoMotion.glideTween(340),
            initialOffsetY = { slideOffsetPx },
        ) + scaleIn(
            animationSpec = ZenoMotion.glideTween(340),
            initialScale = 0.94f,
            transformOrigin = TransformOrigin(0.5f, 0.55f),
        ) + fadeIn(
            animationSpec = ZenoMotion.glideTween(240),
        ),
        exit = slideOutVertically(
            animationSpec = ZenoMotion.glideExitTween(240),
            targetOffsetY = { slideOffsetPx },
        ) + scaleOut(
            animationSpec = ZenoMotion.glideExitTween(240),
            targetScale = 0.96f,
            transformOrigin = TransformOrigin(0.5f, 0.55f),
        ) + fadeOut(
            animationSpec = ZenoMotion.glideExitTween(190),
        ),
        modifier = modifier
            .padding(bottom = (bottomOffset - ZenoToastShadowBottomBleed).coerceAtLeast(0.dp)),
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
            content()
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
            modifier = Modifier.padding(
                start = if (hasAction) 16.dp else 18.dp,
                end = if (hasAction) 8.dp else 18.dp,
                top = if (hasAction) 7.dp else 10.dp,
                bottom = if (hasAction) 7.dp else 10.dp,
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
