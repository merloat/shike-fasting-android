package com.shike.fasting.designSystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shike.fasting.designSystem.theme.DeepPine
import com.shike.fasting.designSystem.theme.EatingAmber
import com.shike.fasting.designSystem.theme.ForestGreen
import com.shike.fasting.designSystem.theme.KnowledgeSky
import com.shike.fasting.designSystem.theme.LimeAccent
import com.shike.fasting.designSystem.theme.SoftMint
import com.shike.fasting.designSystem.theme.WaterLavender
import com.shike.fasting.designSystem.theme.WaterLavenderDeep
import com.shike.fasting.designSystem.theme.WeightApricot
import com.shike.fasting.designSystem.theme.WeightApricotDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Original geometric Brand Emblem for Shike: circular rhythm arc + botanical leaf + dawn dot.
 */
@Composable
fun ShikeBrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    primaryColor: Color = DeepPine,
    accentColor: Color = LimeAccent,
    leafColor: Color = SoftMint
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        drawCircle(color = primaryColor, radius = w * 0.48f, center = Offset(cx, cy))

        val strokeW = w * 0.085f
        val ringPad = w * 0.16f
        drawArc(
            color = ForestGreen,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(ringPad, ringPad),
            size = Size(w - ringPad * 2, h - ringPad * 2),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = 240f,
            useCenter = false,
            topLeft = Offset(ringPad, ringPad),
            size = Size(w - ringPad * 2, h - ringPad * 2),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        val leafPath = Path().apply {
            moveTo(cx, h * 0.34f)
            cubicTo(w * 0.64f, h * 0.34f, w * 0.70f, h * 0.45f, w * 0.68f, h * 0.56f)
            cubicTo(w * 0.60f, h * 0.58f, w * 0.53f, h * 0.63f, cx, h * 0.68f)
            cubicTo(w * 0.39f, h * 0.64f, w * 0.33f, h * 0.56f, w * 0.34f, h * 0.47f)
            cubicTo(w * 0.35f, h * 0.38f, w * 0.43f, h * 0.34f, cx, h * 0.34f)
            close()
        }
        drawPath(path = leafPath, color = leafColor)

        drawLine(
            color = primaryColor,
            start = Offset(cx, h * 0.65f),
            end = Offset(cx, h * 0.44f),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = primaryColor,
            start = Offset(cx, h * 0.54f),
            end = Offset(w * 0.58f, h * 0.48f),
            strokeWidth = w * 0.032f,
            cap = StrokeCap.Round
        )

        drawCircle(color = EatingAmber, radius = w * 0.048f, center = Offset(w * 0.28f, h * 0.30f))
    }
}

enum class BodyStageArtworkType {
    DIGESTION,
    GLUCOSE_INSULIN,
    INTERMEAL_ENERGY,
    HEPATIC_GLYCOGEN,
    LIPID_CONTRIBUTION,
    METABOLIC_ADAPTATION
}

/**
 * Helper drawing an expressive Material 3 scalloped medallion backdrop.
 */
private fun DrawScope.drawScallopBackdrop(
    color: Color,
    petals: Int = 8,
    ampRatio: Float = 0.065f
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = min(cx, cy) * (0.94f - ampRatio)
    val amp = min(cx, cy) * ampRatio
    val path = Path()
    val steps = 72
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val r = baseR + amp * cos(petals * theta).toFloat()
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

/**
 * Original Material 3 Expressive vector illustrations for the 6 physiological education topics.
 */
@Composable
fun BodyStageIllustration(
    type: BodyStageArtworkType,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    primaryTint: Color = ForestGreen,
    accentTint: Color = LimeAccent
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when (type) {
            BodyStageArtworkType.DIGESTION -> {
                drawScallopBackdrop(EatingAmber.copy(alpha = 0.38f), petals = 8)
                val stomach = Path().apply {
                    moveTo(w * 0.36f, h * 0.25f)
                    cubicTo(w * 0.42f, h * 0.36f, w * 0.74f, h * 0.33f, w * 0.70f, h * 0.58f)
                    cubicTo(w * 0.67f, h * 0.75f, w * 0.34f, h * 0.77f, w * 0.30f, h * 0.62f)
                    cubicTo(w * 0.27f, h * 0.50f, w * 0.42f, h * 0.48f, w * 0.38f, h * 0.36f)
                    close()
                }
                drawPath(stomach, color = primaryTint)
                drawCircle(color = accentTint, radius = w * 0.06f, center = Offset(w * 0.48f, h * 0.58f))
                drawCircle(color = EatingAmber, radius = w * 0.045f, center = Offset(w * 0.58f, h * 0.50f))
            }

            BodyStageArtworkType.GLUCOSE_INSULIN -> {
                drawScallopBackdrop(KnowledgeSky.copy(alpha = 0.42f), petals = 6)
                val wave = Path().apply {
                    moveTo(w * 0.18f, h * 0.56f)
                    cubicTo(w * 0.34f, h * 0.28f, w * 0.48f, h * 0.32f, w * 0.60f, h * 0.52f)
                    cubicTo(w * 0.68f, h * 0.64f, w * 0.76f, h * 0.58f, w * 0.82f, h * 0.52f)
                }
                drawPath(wave, color = primaryTint, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
                drawCircle(color = accentTint, radius = w * 0.075f, center = Offset(w * 0.40f, h * 0.38f))
                drawCircle(color = DeepPine, radius = w * 0.048f, center = Offset(w * 0.68f, h * 0.56f))
            }

            BodyStageArtworkType.INTERMEAL_ENERGY -> {
                drawScallopBackdrop(SoftMint.copy(alpha = 0.42f), petals = 8)
                drawArc(
                    color = primaryTint,
                    startAngle = -120f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.22f, h * 0.22f),
                    size = Size(w * 0.56f, h * 0.56f),
                    style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentTint,
                    startAngle = 110f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(w * 0.22f, h * 0.22f),
                    size = Size(w * 0.56f, h * 0.56f),
                    style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
                )
                drawCircle(color = DeepPine, radius = w * 0.11f, center = Offset(cx, cy))
            }

            BodyStageArtworkType.HEPATIC_GLYCOGEN -> {
                drawScallopBackdrop(WeightApricot.copy(alpha = 0.42f), petals = 6)
                val liver = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    cubicTo(w * 0.26f, h * 0.27f, w * 0.74f, h * 0.29f, w * 0.78f, h * 0.46f)
                    cubicTo(w * 0.80f, h * 0.60f, w * 0.54f, h * 0.66f, w * 0.36f, h * 0.68f)
                    cubicTo(w * 0.22f, h * 0.70f, w * 0.18f, h * 0.56f, w * 0.22f, h * 0.44f)
                    close()
                }
                drawPath(liver, color = primaryTint)
                drawCircle(color = accentTint, radius = w * 0.055f, center = Offset(w * 0.40f, h * 0.48f))
                drawCircle(color = SoftMint, radius = w * 0.055f, center = Offset(w * 0.54f, h * 0.44f))
                drawCircle(color = EatingAmber, radius = w * 0.045f, center = Offset(w * 0.48f, h * 0.57f))
            }

            BodyStageArtworkType.LIPID_CONTRIBUTION -> {
                drawScallopBackdrop(SoftMint.copy(alpha = 0.42f), petals = 10)
                drawCircle(color = EatingAmber, radius = w * 0.18f, center = Offset(w * 0.38f, h * 0.54f))
                drawCircle(color = primaryTint, radius = w * 0.20f, center = Offset(w * 0.60f, h * 0.46f))
                drawCircle(color = accentTint, radius = w * 0.095f, center = Offset(w * 0.58f, h * 0.46f))
                drawRoundRect(
                    color = DeepPine,
                    topLeft = Offset(w * 0.33f, h * 0.49f),
                    size = Size(w * 0.10f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
            }

            BodyStageArtworkType.METABOLIC_ADAPTATION -> {
                drawScallopBackdrop(WaterLavender.copy(alpha = 0.46f), petals = 8)
                drawRoundRect(
                    color = primaryTint,
                    topLeft = Offset(w * 0.22f, h * 0.31f),
                    size = Size(w * 0.56f, h * 0.38f),
                    cornerRadius = CornerRadius(w * 0.19f, w * 0.19f)
                )
                val inner = Path().apply {
                    moveTo(w * 0.32f, h * 0.50f)
                    cubicTo(w * 0.40f, h * 0.38f, w * 0.46f, h * 0.62f, w * 0.54f, h * 0.50f)
                    cubicTo(w * 0.60f, h * 0.40f, w * 0.64f, h * 0.54f, w * 0.68f, h * 0.48f)
                }
                drawPath(inner, color = accentTint, style = Stroke(width = w * 0.06f, cap = StrokeCap.Round))
            }
        }
    }
}

/**
 * Distinct editorial M3 Expressive vector artwork per Knowledge Center topic key,
 * preventing repetitive identical thumbnails across articles.
 */
@Composable
fun ArticleEditorialArtwork(
    artworkKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp,
    primaryTint: Color = ForestGreen
) {
    when (artworkKey) {
        "glycogen" -> BodyStageIllustration(BodyStageArtworkType.HEPATIC_GLYCOGEN, modifier, size, primaryTint)
        "lipid" -> BodyStageIllustration(BodyStageArtworkType.LIPID_CONTRIBUTION, modifier, size, primaryTint)
        "adaptation" -> BodyStageIllustration(BodyStageArtworkType.METABOLIC_ADAPTATION, modifier, size, primaryTint)
        "meal" -> BodyStageIllustration(BodyStageArtworkType.DIGESTION, modifier, size, primaryTint)
        "energy" -> BodyStageIllustration(BodyStageArtworkType.INTERMEAL_ENERGY, modifier, size, primaryTint)
        else -> Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            when (artworkKey) {
                "rhythm" -> {
                    // Botanical sprout inside rhythm halo
                    drawScallopBackdrop(SoftMint.copy(alpha = 0.45f), petals = 8)
                    val leaf = Path().apply {
                        moveTo(cx, h * 0.25f)
                        cubicTo(w * 0.70f, h * 0.27f, w * 0.76f, h * 0.52f, cx, h * 0.74f)
                        cubicTo(w * 0.24f, h * 0.52f, w * 0.30f, h * 0.27f, cx, h * 0.25f)
                        close()
                    }
                    drawPath(leaf, color = primaryTint)
                    drawLine(LimeAccent, Offset(cx, h * 0.68f), Offset(cx, h * 0.38f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                }
                "plans" -> {
                    // Stacked proportional rhythm bars (12:12 / 14:10 / 16:8)
                    drawScallopBackdrop(KnowledgeSky.copy(alpha = 0.45f), petals = 6)
                    drawRoundRect(primaryTint, Offset(w * 0.22f, h * 0.28f), Size(w * 0.32f, h * 0.11f), CornerRadius(w * 0.06f, w * 0.06f))
                    drawRoundRect(EatingAmber, Offset(w * 0.58f, h * 0.28f), Size(w * 0.20f, h * 0.11f), CornerRadius(w * 0.06f, w * 0.06f))
                    drawRoundRect(primaryTint, Offset(w * 0.22f, h * 0.45f), Size(w * 0.40f, h * 0.11f), CornerRadius(w * 0.06f, w * 0.06f))
                    drawRoundRect(LimeAccent, Offset(w * 0.66f, h * 0.45f), Size(w * 0.12f, h * 0.11f), CornerRadius(w * 0.06f, w * 0.06f))
                    drawRoundRect(DeepPine, Offset(w * 0.22f, h * 0.62f), Size(w * 0.46f, h * 0.11f), CornerRadius(w * 0.06f, w * 0.06f))
                }
                "clock" -> {
                    // Sun & crescent 24h dial
                    drawScallopBackdrop(EatingAmber.copy(alpha = 0.42f), petals = 10)
                    drawCircle(color = primaryTint, radius = w * 0.28f, center = Offset(cx, cy), style = Stroke(width = w * 0.07f))
                    drawLine(LimeAccent, Offset(cx, cy), Offset(cx, h * 0.32f), strokeWidth = w * 0.065f, cap = StrokeCap.Round)
                    drawLine(EatingAmber, Offset(cx, cy), Offset(w * 0.64f, h * 0.56f), strokeWidth = w * 0.065f, cap = StrokeCap.Round)
                    drawCircle(DeepPine, radius = w * 0.055f, center = Offset(cx, cy))
                }
                "water" -> {
                    // Crisp stylized droplet
                    drawScallopBackdrop(WaterLavender.copy(alpha = 0.52f), petals = 8)
                    val drop = Path().apply {
                        moveTo(cx, h * 0.20f)
                        cubicTo(w * 0.72f, h * 0.48f, w * 0.74f, h * 0.76f, cx, h * 0.78f)
                        cubicTo(w * 0.26f, h * 0.76f, w * 0.28f, h * 0.48f, cx, h * 0.20f)
                        close()
                    }
                    drawPath(drop, color = WaterLavenderDeep)
                    drawCircle(Color.White.copy(alpha = 0.45f), radius = w * 0.06f, center = Offset(w * 0.43f, h * 0.56f))
                }
                "weight" -> {
                    // Minimal smooth trend scale arc
                    drawScallopBackdrop(WeightApricot.copy(alpha = 0.48f), petals = 6)
                    drawRoundRect(WeightApricotDeep, Offset(w * 0.22f, h * 0.26f), Size(w * 0.56f, h * 0.48f), CornerRadius(w * 0.14f, w * 0.14f))
                    drawArc(
                        WeightApricot,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.30f, h * 0.36f),
                        size = Size(w * 0.40f, h * 0.36f),
                        style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
                    )
                    drawLine(LimeAccent, Offset(cx, h * 0.58f), Offset(w * 0.58f, h * 0.42f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                }
                "exercise" -> {
                    // Energetic stride curve & pulse dot
                    drawScallopBackdrop(SoftMint.copy(alpha = 0.45f), petals = 8)
                    val pulse = Path().apply {
                        moveTo(w * 0.18f, h * 0.54f)
                        lineTo(w * 0.36f, h * 0.54f)
                        lineTo(w * 0.46f, h * 0.30f)
                        lineTo(w * 0.56f, h * 0.68f)
                        lineTo(w * 0.66f, h * 0.46f)
                        lineTo(w * 0.82f, h * 0.46f)
                    }
                    drawPath(pulse, color = primaryTint, style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
                    drawCircle(LimeAccent, radius = w * 0.06f, center = Offset(w * 0.46f, h * 0.30f))
                }
                "sleep" -> {
                    // Calm crescent moon & star
                    drawScallopBackdrop(WaterLavender.copy(alpha = 0.48f), petals = 8)
                    val moon = Path().apply {
                        moveTo(w * 0.56f, h * 0.24f)
                        cubicTo(w * 0.30f, h * 0.28f, w * 0.26f, h * 0.68f, w * 0.58f, h * 0.74f)
                        cubicTo(w * 0.44f, h * 0.64f, w * 0.44f, h * 0.38f, w * 0.56f, h * 0.24f)
                        close()
                    }
                    drawPath(moon, color = WaterLavenderDeep)
                    drawCircle(EatingAmber, radius = w * 0.055f, center = Offset(w * 0.66f, h * 0.38f))
                }
                "calendar" -> {
                    // Clean calendar card with highlighted rest/event day
                    drawScallopBackdrop(EatingAmber.copy(alpha = 0.40f), petals = 8)
                    drawRoundRect(primaryTint, Offset(w * 0.23f, h * 0.26f), Size(w * 0.54f, h * 0.48f), CornerRadius(w * 0.12f, w * 0.12f))
                    drawCircle(LimeAccent, radius = w * 0.075f, center = Offset(w * 0.42f, h * 0.52f))
                    drawCircle(EatingAmber, radius = w * 0.06f, center = Offset(w * 0.60f, h * 0.52f))
                }
                "safety" -> {
                    // Protective shield with calm cross emblem
                    drawScallopBackdrop(WeightApricot.copy(alpha = 0.50f), petals = 6)
                    val shield = Path().apply {
                        moveTo(cx, h * 0.20f)
                        lineTo(w * 0.74f, h * 0.32f)
                        cubicTo(w * 0.74f, h * 0.58f, w * 0.60f, h * 0.72f, cx, h * 0.80f)
                        cubicTo(w * 0.40f, h * 0.72f, w * 0.26f, h * 0.58f, w * 0.26f, h * 0.32f)
                        close()
                    }
                    drawPath(shield, color = WeightApricotDeep)
                    drawLine(WeightApricot, Offset(cx, h * 0.38f), Offset(cx, h * 0.60f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                    drawLine(WeightApricot, Offset(w * 0.39f, h * 0.49f), Offset(w * 0.61f, h * 0.49f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                }
                else -> {
                    // "feeling" — soft balanced wave & warm sun
                    drawScallopBackdrop(KnowledgeSky.copy(alpha = 0.45f), petals = 8)
                    drawCircle(EatingAmber, radius = w * 0.15f, center = Offset(cx, h * 0.40f))
                    val smile = Path().apply {
                        moveTo(w * 0.28f, h * 0.62f)
                        cubicTo(w * 0.40f, h * 0.74f, w * 0.60f, h * 0.74f, w * 0.72f, h * 0.62f)
                    }
                    drawPath(smile, color = primaryTint, style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
                }
            }
        }
    }
}
