package com.shike.fasting.designSystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shike.fasting.designSystem.theme.LocalReducedMotion
import com.shike.fasting.designSystem.theme.ShikeMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Compose Canvas water droplet/orb gauge with animated fill level and brief ripple on intake add.
 * No continuous idle infinite animation to keep battery usage minimal.
 */
@Composable
fun WaterWaveOrb(
    progress: Float,
    rippleTrigger: Int,
    waveColor: Color,
    backWaveColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    centerContent: @Composable () -> Unit = {}
) {
    val reducedMotion = LocalReducedMotion.current
    val clamped = progress.coerceIn(0f, 1f)

    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = ShikeMotion.gentleSpring(),
        label = "waterFill"
    )

    // Brief one-shot wave ripple whenever user logs water (no continuous infinite loop)
    val ripplePhase = remember { Animatable(0f) }
    val rippleAmplitude = remember { Animatable(0f) }

    LaunchedEffect(rippleTrigger) {
        if (rippleTrigger > 0 && !reducedMotion) {
            rippleAmplitude.snapTo(1f)
            ripplePhase.snapTo(0f)
            ripplePhase.animateTo(
                targetValue = (2f * PI).toFloat(),
                animationSpec = tween(durationMillis = 900)
            )
            rippleAmplitude.animateTo(0f, animationSpec = tween(durationMillis = 350))
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val circlePath = Path().apply {
                addOval(Rect(0f, 0f, w, h))
            }

            // Outer calm track orb
            drawCircle(color = trackColor)

            // Clipped fluid fill
            clipPath(circlePath, clipOp = ClipOp.Intersect) {
                val fillTop = h * (1f - animatedFill)
                val baseAmp = if (animatedFill in 0.02f..0.98f) {
                    (h * 0.025f) + (h * 0.03f * rippleAmplitude.value)
                } else 0f

                // Secondary subtle background wave
                val backPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, fillTop)
                    val steps = 36
                    for (i in 0..steps) {
                        val x = (w / steps) * i
                        val theta = (i.toFloat() / steps) * 2f * PI.toFloat() + ripplePhase.value + 1.4f
                        val y = fillTop + sin(theta) * baseAmp * 0.8f
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(backPath, color = backWaveColor)

                // Primary foreground wave
                val frontPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, fillTop)
                    val steps = 36
                    for (i in 0..steps) {
                        val x = (w / steps) * i
                        val theta = (i.toFloat() / steps) * 2f * PI.toFloat() + ripplePhase.value
                        val y = fillTop + sin(theta) * baseAmp
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(frontPath, color = waveColor)
            }

            // Soft crisp border ring
            drawCircle(
                color = waveColor.copy(alpha = 0.35f),
                style = Stroke(width = 3.dp.toPx())
            )
        }

        centerContent()
    }
}
