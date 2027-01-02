package com.example.zenonotes.ui.util

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Insets
import android.os.Build
import android.os.CancellationSignal
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.WindowInsetsAnimationControlListener
import android.view.WindowInsetsAnimationController
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import android.view.inputmethod.InputMethodManager
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt

/**
 * Coordinates smooth, speed-matched IME dismissal on API 30+:
 * 1. Passively observes native keyboard-UP (`show`) animations on `decorView` (using
 *    `DISPATCH_MODE_CONTINUE_ON_SUBTREE` so Compose's `InsetsListener` stays 100% untouched)
 *    to learn the exact OS keyboard-UP duration and interpolator on the current device.
 * 2. Drives keyboard-DOWN (`hide`) transitions via `WindowInsetsController.controlWindowInsetsAnimation`
 *    using the exact same duration and smooth ease-out curve as keyboard-UP, keeping the real OS
 *    keyboard, bottom toolbar, and editor scroll locked 1:1 with zero detachment.
 * 3. On API 33+, registers a `PRIORITY_OVERLAY` `OnBackInvokedCallback` strictly while the IME is
 *    visible so system Back gestures also dismiss the keyboard at the exact matched speed instead
 *    of Android's faster default hide (~180-200ms).
 */
class SmoothImeController(
    private val activity: Activity,
) {
    var learnedShowDurationMs: Long = DEFAULT_SHOW_DURATION_MS
        private set
    private var learnedShowInterpolator: Interpolator = defaultShowInterpolator()

    private var activeHideAnimator: ValueAnimator? = null
    private var activeHideSignal: CancellationSignal? = null
    private var activeHideController: WindowInsetsAnimationController? = null
    private val pendingHideFinishedCallbacks = mutableListOf<() -> Unit>()
    var isCustomHideRunning: Boolean by mutableStateOf(false)
        private set
    var imeTargetHeightPx: Int by mutableIntStateOf(0)
        private set
    var isImeAnimating: Boolean by mutableStateOf(false)
        private set
    var isImeHiding: Boolean by mutableStateOf(false)
        private set
    var isImeResizingWhileOpen: Boolean by mutableStateOf(false)
        private set

    private var isImeCurrentlyVisible: Boolean = false
    private var wasImeVisibleBeforePrepare: Boolean = false
    private var activeImeAnimationCount: Int = 0

    private var backCallbackRegistered: Boolean = false
    private var backCallback: Any? = null
    private var attached: Boolean = false

    fun attach() {
        if (attached) return
        attached = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            attachApi30()
        }
    }

    fun refreshImeVisibility() {
        if (!attached) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val rootInsets = activity.window?.decorView?.rootWindowInsets
            isImeCurrentlyVisible = rootInsets?.isVisible(WindowInsets.Type.ime()) == true
            if (isImeCurrentlyVisible) {
                val bottom = rootInsets?.getInsets(WindowInsets.Type.ime())?.bottom ?: 0
                if (bottom > 0) {
                    imeTargetHeightPx = bottom
                }
            }
            syncBackCallbackRegistration()
        }
    }

    fun detach() {
        if (!attached) return
        attached = false
        cancelActiveHide()
        activeImeAnimationCount = 0
        isImeAnimating = false
        isImeHiding = false
        isImeResizingWhileOpen = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            unregisterImeBackCallbackApi33()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.window?.decorView?.setWindowInsetsAnimationCallback(null)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun attachApi30() {
        val decorView = activity.window?.decorView ?: return

        val initialInsets = decorView.rootWindowInsets
        isImeCurrentlyVisible = initialInsets?.isVisible(WindowInsets.Type.ime()) == true
        if (isImeCurrentlyVisible) {
            val bottom = initialInsets?.getInsets(WindowInsets.Type.ime())?.bottom ?: 0
            if (bottom > 0) {
                imeTargetHeightPx = bottom
            }
        }
        syncBackCallbackRegistration()

        decorView.setWindowInsetsAnimationCallback(
            object : WindowInsetsAnimation.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                override fun onPrepare(animation: WindowInsetsAnimation) {
                    if (animation.typeMask and WindowInsets.Type.ime() != 0) {
                        wasImeVisibleBeforePrepare =
                            decorView.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
                    }
                    super.onPrepare(animation)
                }

                override fun onStart(
                    animation: WindowInsetsAnimation,
                    bounds: WindowInsetsAnimation.Bounds,
                ): WindowInsetsAnimation.Bounds {
                    if (animation.typeMask and WindowInsets.Type.ime() != 0) {
                        activeImeAnimationCount++
                        val rootInsets = decorView.rootWindowInsets
                        val visibleNow = rootInsets?.isVisible(WindowInsets.Type.ime()) == true
                        val navBottom = rootInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom ?: 0
                        val upperBottom = bounds.upperBound.bottom
                        val lowerBottom = bounds.lowerBound.bottom

                        val isResizeWhileOpen = visibleNow &&
                            wasImeVisibleBeforePrepare &&
                            lowerBottom > navBottom
                        isImeResizingWhileOpen = isResizeWhileOpen

                        if (upperBottom > 0) {
                            imeTargetHeightPx = if (visibleNow && !isResizeWhileOpen) {
                                upperBottom
                            } else {
                                maxOf(upperBottom, imeTargetHeightPx)
                            }
                        }
                        isImeAnimating = true
                        isImeHiding = !visibleNow || isCustomHideRunning

                        if (visibleNow && !isCustomHideRunning && !isResizeWhileOpen) {
                            learnedShowDurationMs = resolveShowDurationMs(
                                rawDurationMs = animation.durationMillis,
                                fallbackMs = learnedShowDurationMs,
                            )
                            animation.interpolator?.let { learnedShowInterpolator = it }
                            Log.d(
                                TAG,
                                "Learned IME show: duration=${learnedShowDurationMs}ms, targetHeight=${imeTargetHeightPx}px, interpolator=$learnedShowInterpolator",
                            )
                        }
                        isImeCurrentlyVisible = visibleNow
                        syncBackCallbackRegistration()
                    }
                    return super.onStart(animation, bounds)
                }

                override fun onProgress(
                    insets: WindowInsets,
                    runningAnimations: MutableList<WindowInsetsAnimation>,
                ): WindowInsets = insets

                override fun onEnd(animation: WindowInsetsAnimation) {
                    if (animation.typeMask and WindowInsets.Type.ime() != 0) {
                        activeImeAnimationCount = (activeImeAnimationCount - 1).coerceAtLeast(0)
                        val rootInsets = decorView.rootWindowInsets
                        val visibleNow = rootInsets?.isVisible(WindowInsets.Type.ime()) == true
                        isImeCurrentlyVisible = visibleNow
                        if (activeImeAnimationCount == 0 && !isCustomHideRunning) {
                            isImeAnimating = false
                            isImeHiding = false
                            isImeResizingWhileOpen = false
                        }
                        if (visibleNow) {
                            val settledBottom = rootInsets.getInsets(WindowInsets.Type.ime()).bottom
                            if (settledBottom > 0) {
                                imeTargetHeightPx = settledBottom
                            }
                        }
                        syncBackCallbackRegistration()
                    }
                    super.onEnd(animation)
                }
            },
        )
    }

    private fun syncBackCallbackRegistration() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (isImeCurrentlyVisible && !isCustomHideRunning) {
            registerImeBackCallbackApi33()
        } else {
            unregisterImeBackCallbackApi33()
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun registerImeBackCallbackApi33() {
        if (backCallbackRegistered) return
        val dispatcher = activity.onBackInvokedDispatcher
        val callback = (backCallback as? OnBackInvokedCallback) ?: OnBackInvokedCallback {
            val decorView = activity.window?.decorView
            val reallyVisible =
                decorView?.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
            if (reallyVisible) {
                Log.d(TAG, "PRIORITY_OVERLAY back intercepted while IME open -> smooth hide (${learnedShowDurationMs}ms)")
                hideImeSmoothly(onFinished = null)
            } else {
                // Self-heal if IME closed without an animation callback
                isImeCurrentlyVisible = false
                unregisterImeBackCallbackApi33()
                if (activity is androidx.activity.ComponentActivity) {
                    activity.onBackPressedDispatcher.onBackPressed()
                }
            }
        }.also { backCallback = it }
        runCatching {
            dispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_OVERLAY,
                callback,
            )
            backCallbackRegistered = true
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun unregisterImeBackCallbackApi33() {
        if (!backCallbackRegistered) return
        val callback = backCallback as? OnBackInvokedCallback ?: return
        runCatching {
            activity.onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
        }
        backCallbackRegistered = false
    }

    /**
     * Smoothly dismisses the soft keyboard using the learned keyboard-UP duration & curve on API 30+,
     * falling back cleanly to standard platform hide if unavailable or cancelled.
     */
    fun hideImeSmoothly(
        anchorView: View? = null,
        onFinished: (() -> Unit)? = null,
    ) {
        val targetView = anchorView ?: activity.window?.decorView
        if (targetView == null) {
            onFinished?.invoke()
            return
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(targetView.windowToken, 0)
            onFinished?.invoke()
            return
        }

        val rootInsets = targetView.rootWindowInsets
        val imeVisible = rootInsets?.isVisible(WindowInsets.Type.ime()) == true
        if (!imeVisible) {
            isImeCurrentlyVisible = false
            syncBackCallbackRegistration()
            onFinished?.invoke()
            return
        }

        if (isCustomHideRunning) {
            if (onFinished != null) {
                pendingHideFinishedCallbacks.add(onFinished)
            }
            return
        }

        val controller = targetView.windowInsetsController
        if (controller == null) {
            fallbackHideApi30(targetView)
            onFinished?.invoke()
            return
        }

        isCustomHideRunning = true
        isImeHiding = true
        if (onFinished != null) {
            pendingHideFinishedCallbacks.add(onFinished)
        }
        syncBackCallbackRegistration()
        val durationMs = learnedShowDurationMs
        val interpolator = learnedShowInterpolator
        val signal = CancellationSignal()
        activeHideSignal = signal

        val started = runCatching {
            controller.controlWindowInsetsAnimation(
                WindowInsets.Type.ime(),
                durationMs,
                interpolator,
                signal,
                object : WindowInsetsAnimationControlListener {
                    override fun onReady(
                        animController: WindowInsetsAnimationController,
                        types: Int,
                    ) {
                        activeHideController = animController
                        val startBottom = animController.currentInsets.bottom
                        val endBottom = animController.hiddenStateInsets.bottom
                        val fullShownBottom = maxOf(animController.shownStateInsets.bottom, startBottom)
                        if (fullShownBottom > 0) {
                            imeTargetHeightPx = fullShownBottom
                        }
                        isImeResizingWhileOpen = false
                        isImeAnimating = true
                        isImeHiding = true
                        if (startBottom <= endBottom || !animController.isReady) {
                            if (animController.isReady) {
                                animController.finish(false)
                            } else {
                                completeCustomHide(invokeCallbacks = true)
                            }
                            return
                        }

                        var animatorCancelled = false
                        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
                            duration = durationMs
                            this.interpolator = interpolator
                            addUpdateListener { anim ->
                                if (!animController.isReady) {
                                    anim.cancel()
                                    return@addUpdateListener
                                }
                                val easedFraction = anim.animatedValue as Float
                                val currentBottom =
                                    (startBottom + (endBottom - startBottom) * easedFraction)
                                        .roundToInt()
                                        .coerceIn(endBottom, startBottom)
                                animController.setInsetsAndAlpha(
                                    Insets.of(0, 0, 0, currentBottom),
                                    1f,
                                    anim.animatedFraction,
                                )
                            }
                            addListener(
                                object : AnimatorListenerAdapter() {
                                    override fun onAnimationCancel(animation: Animator) {
                                        animatorCancelled = true
                                    }

                                    override fun onAnimationEnd(animation: Animator) {
                                        if (!animatorCancelled && animController.isReady) {
                                            animController.finish(false)
                                        }
                                    }
                                },
                            )
                        }
                        activeHideAnimator = animator
                        animator.start()
                    }

                    override fun onFinished(animController: WindowInsetsAnimationController) {
                        Log.d(TAG, "Smooth IME hide finished (${durationMs}ms)")
                        completeCustomHide(invokeCallbacks = true)
                    }

                    override fun onCancelled(animController: WindowInsetsAnimationController?) {
                        Log.d(TAG, "Smooth IME hide cancelled")
                        activeHideAnimator?.cancel()
                        // Do NOT run onFinished (e.g. clearFocus) if cancelled because the user
                        // tapped back into an input field mid-dismiss.
                        completeCustomHide(invokeCallbacks = false)
                    }
                },
            )
            true
        }.getOrDefault(false)

        if (!started) {
            completeCustomHide(invokeCallbacks = false)
            fallbackHideApi30(targetView)
            onFinished?.invoke()
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun fallbackHideApi30(view: View) {
        view.windowInsetsController?.hide(WindowInsets.Type.ime())
    }

    private fun cancelActiveHide() {
        pendingHideFinishedCallbacks.clear()
        activeHideAnimator?.cancel()
        activeHideAnimator = null
        activeHideSignal?.cancel()
        activeHideSignal = null
        activeHideController = null
        isCustomHideRunning = false
        isImeHiding = false
    }

    private fun completeCustomHide(invokeCallbacks: Boolean) {
        val callbacks = if (invokeCallbacks && pendingHideFinishedCallbacks.isNotEmpty()) {
            pendingHideFinishedCallbacks.toList()
        } else {
            emptyList()
        }
        pendingHideFinishedCallbacks.clear()
        activeHideAnimator = null
        activeHideSignal = null
        activeHideController = null
        isCustomHideRunning = false
        isImeAnimating = activeImeAnimationCount > 0
        isImeHiding = false
        isImeResizingWhileOpen = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val rootInsets = activity.window?.decorView?.rootWindowInsets
            isImeCurrentlyVisible = rootInsets?.isVisible(WindowInsets.Type.ime()) == true
            if (isImeCurrentlyVisible && rootInsets != null) {
                val settledBottom = rootInsets.getInsets(WindowInsets.Type.ime()).bottom
                if (settledBottom > 0) {
                    imeTargetHeightPx = settledBottom
                }
            }
        } else {
            isImeCurrentlyVisible = false
        }
        syncBackCallbackRegistration()
        callbacks.forEach { it.invoke() }
    }

    companion object {
        private const val TAG = "SmoothImeController"
        internal const val DEFAULT_SHOW_DURATION_MS = 285L
        internal const val MIN_SHOW_DURATION_MS = 180L
        internal const val MAX_SHOW_DURATION_MS = 450L

        internal fun resolveShowDurationMs(rawDurationMs: Long, fallbackMs: Long = DEFAULT_SHOW_DURATION_MS): Long =
            if (rawDurationMs in MIN_SHOW_DURATION_MS..MAX_SHOW_DURATION_MS) rawDurationMs else fallbackMs

        internal fun defaultShowInterpolator(): Interpolator =
            PathInterpolator(0.0f, 0.0f, 0.2f, 1.0f)
    }
}

val LocalSmoothImeController = staticCompositionLocalOf<SmoothImeController?> { null }
