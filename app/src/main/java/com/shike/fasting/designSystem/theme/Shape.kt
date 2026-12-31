package com.shike.fasting.designSystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

val ShikeShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(40.dp)
)

object ExpressiveShapes {
    val HeroContainer = RoundedCornerShape(36.dp)
    val Pill = CircleShape
    val QuickCardLeft = RoundedCornerShape(topStart = 32.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 32.dp)
    val QuickCardRight = RoundedCornerShape(topStart = 20.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 20.dp)
    val AsymmetricBanner = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 12.dp, bottomEnd = 28.dp)
    val BottomSheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val ConnectedStart = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp)
    val ConnectedMiddle = RoundedCornerShape(8.dp)
    val ConnectedEnd = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 24.dp, bottomEnd = 24.dp)
    val SoftSquircle = RoundedCornerShape(22.dp)
    val ScallopBadge = ScallopPolygonShape(petals = 8, amplitudeRatio = 0.08f)
    val SoftCloverBadge = ScallopPolygonShape(petals = 4, amplitudeRatio = 0.10f)
}

/**
 * Material 3 Expressive organic cookie / petal badge shape for milestones and stage medallions.
 */
class ScallopPolygonShape(
    private val petals: Int = 8,
    private val amplitudeRatio: Float = 0.08f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = min(cx, cy) * (1f - amplitudeRatio)
        val amp = min(cx, cy) * amplitudeRatio
        val steps = 96
        val path = Path()
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseRadius + amp * cos(petals * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
