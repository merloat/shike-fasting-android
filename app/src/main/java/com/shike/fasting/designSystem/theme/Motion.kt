package com.shike.fasting.designSystem.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

val LocalReducedMotion = compositionLocalOf { false }

object ShikeMotion {
    @Composable
    fun <T> expressiveSpring(): AnimationSpec<T> {
        return if (LocalReducedMotion.current) {
            snap()
        } else {
            spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            )
        }
    }

    @Composable
    fun <T> gentleSpring(): AnimationSpec<T> {
        return if (LocalReducedMotion.current) {
            snap()
        } else {
            spring(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessLow
            )
        }
    }

    @Composable
    fun <T> snappySpring(): AnimationSpec<T> {
        return if (LocalReducedMotion.current) {
            snap()
        } else {
            spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium
            )
        }
    }

    @Composable
    fun chartSweepSpec(durationMillis: Int = 720): AnimationSpec<Float> {
        return if (LocalReducedMotion.current) {
            snap()
        } else {
            tween(durationMillis = durationMillis)
        }
    }
}
