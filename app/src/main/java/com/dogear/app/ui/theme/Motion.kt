package com.dogear.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

object DogearMotion {
    /** Material 3 Expressive easing curves for calm, fluid, zero-jank motion */
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val emphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val standardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    /** Silky critically-damped spring with zero wobble for layout & state changes */
    fun <T> smoothSpring() = spring<T>(
        dampingRatio = 0.90f,
        stiffness = 460f
    )

    /** Subtle organic settle (refined — lively without rubbery overshoot) */
    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 430f
    )

    /** Crisp tactile press-and-release rebound for cards, chips, and buttons */
    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = 580f
    )

    /** Fluid spatial spring for zoom-open overlays and bottom sheets */
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = 380f
    )

    /** Smooth indicator glide with gentle settle */
    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 440f
    )

    val floatSpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 450f
    )

    val offsetSpring = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 420f
    )

    fun <T> enterTween(durationMillis: Int = 220) = tween<T>(
        durationMillis = durationMillis,
        easing = emphasizedDecelerate
    )

    fun <T> exitTween(durationMillis: Int = 160) = tween<T>(
        durationMillis = durationMillis,
        easing = emphasizedAccelerate
    )
}
