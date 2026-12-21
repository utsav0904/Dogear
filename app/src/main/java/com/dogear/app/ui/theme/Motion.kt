package com.dogear.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

object DogearMotion {
    /** Material 3 Expressive curves for slick GPU-friendly transitions */
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val emphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val standardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    /** Smooth tactile spring with subtle organic settle */
    fun <T> smoothSpring() = spring<T>(
        dampingRatio = 0.74f,
        stiffness = 460f
    )

    /** Playful bumpy overshoot for pop-ins, badges, pills, and toggles */
    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.62f,
        stiffness = 420f
    )

    /** Ultra-snappy press rebound for cards, chips, and tactile buttons */
    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.66f,
        stiffness = 560f
    )

    /** Lush spatial spring for zoom-open overlays and hero transitions */
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.69f,
        stiffness = 340f
    )

    /** Backward-compatible bouncy spring tuned livelier */
    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.64f,
        stiffness = 420f
    )

    val floatSpring = spring<Float>(
        dampingRatio = 0.64f,
        stiffness = 430f
    )

    val offsetSpring = spring<IntOffset>(
        dampingRatio = 0.70f,
        stiffness = 400f
    )

    fun <T> enterTween(durationMillis: Int = 240) = tween<T>(
        durationMillis = durationMillis,
        easing = emphasizedDecelerate
    )

    fun <T> exitTween(durationMillis: Int = 180) = tween<T>(
        durationMillis = durationMillis,
        easing = emphasizedAccelerate
    )
}
