package com.shike.fasting.designSystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shike.fasting.designSystem.theme.LocalReducedMotion
import com.shike.fasting.designSystem.theme.ShikeMotion
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hero circular fasting progress ring with thick rounded cap, subtle hour ticks,
 * and smooth initial draw animation without continuous idle spinning.
 */
@Composable
fun FastingProgressRing(
    progress: Float,
    progressColor: Color,
    trackColor: Color,
    tickColor: Color,
    modifier: Modifier = Modifier,
    ringSize: Dp = 276.dp,
    strokeWidth: Dp = 18.dp,
    tickCount: Int = 24,
    endpointDotColor: Color = trackColor,
    centerContent: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val entryReveal = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val sweepSpec = ShikeMotion.chartSweepSpec(durationMillis = 760)

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            entryReveal.animateTo(1f, animationSpec = sweepSpec)
        } else {
            entryReveal.snapTo(1f)
        }
    }

    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ShikeMotion.gentleSpring(),
        label = "ringProgress"
    )

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 13.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val arcRadius = arcSize.minDimension / 2f
            val outerTickR = this.size.minDimension / 2f - 1.dp.toPx()
            val innerTickR = outerTickR - 4.dp.toPx()

            // Subtle inner atmospheric radial tint for depth without harsh shadows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(progressColor.copy(alpha = 0.08f), Color.Transparent),
                    center = center,
                    radius = arcRadius * 0.92f
                ),
                radius = arcRadius * 0.92f,
                center = center
            )

            // Refined peripheral time ticks (4 cardinal major ticks)
            for (i in 0 until tickCount) {
                val angleDeg = -90.0 + (360.0 / tickCount) * i
                val rad = Math.toRadians(angleDeg)
                val major = i % 6 == 0
                val rIn = if (major) innerTickR - 2.5.dp.toPx() else innerTickR
                drawLine(
                    color = if (major) tickColor.copy(alpha = 0.58f) else tickColor.copy(alpha = 0.22f),
                    start = Offset(
                        center.x + (rIn * cos(rad)).toFloat(),
                        center.y + (rIn * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerTickR * cos(rad)).toFloat(),
                        center.y + (outerTickR * sin(rad)).toFloat()
                    ),
                    strokeWidth = if (major) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Full background track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress arc + crisp tactile endpoint anchor dot
            val sweep = 360f * smoothProgress * entryReveal.value
            if (sweep > 0.5f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                val headRad = Math.toRadians((-90f + sweep).toDouble())
                val headPos = Offset(
                    center.x + (arcRadius * cos(headRad)).toFloat(),
                    center.y + (arcRadius * sin(headRad)).toFloat()
                )
                drawCircle(
                    color = endpointDotColor,
                    radius = strokePx * 0.24f,
                    center = headPos
                )
            }
        }

        centerContent()
    }
}

/**
 * Interactive 24-hour circular schedule selector allowing drag on Start and End handles
 * (snaps to 30-minute steps, clamping fasting duration to 12..16 hours in custom mode).
 */
@Composable
fun Draggable24HourClockPicker(
    startMinuteOfDay: Int,
    fastingMinutes: Int,
    onScheduleChanged: (newStartMinuteOfDay: Int, newFastingMinutes: Int) -> Unit,
    fastingArcColor: Color,
    eatingArcColor: Color,
    handleColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    minFastMinutes: Int = 12 * 60,
    maxFastMinutes: Int = 16 * 60
) {
    val endMinuteOfDay = (startMinuteOfDay + fastingMinutes) % 1440
    var activeHandle by remember { mutableStateOf<Int?>(null) } // 0 = start, 1 = end

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(startMinuteOfDay, fastingMinutes) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val radius = min(cx, cy) - 26.dp.toPx()
                            val startRad = Math.toRadians(-90.0 + (startMinuteOfDay / 1440.0) * 360.0)
                            val endRad = Math.toRadians(-90.0 + (endMinuteOfDay / 1440.0) * 360.0)
                            val sx = cx + (radius * cos(startRad)).toFloat()
                            val sy = cy + (radius * sin(startRad)).toFloat()
                            val ex = cx + (radius * cos(endRad)).toFloat()
                            val ey = cy + (radius * sin(endRad)).toFloat()
                            val dStart = sqrt((offset.x - sx) * (offset.x - sx) + (offset.y - sy) * (offset.y - sy))
                            val dEnd = sqrt((offset.x - ex) * (offset.x - ex) + (offset.y - ey) * (offset.y - ey))
                            activeHandle = if (dStart <= dEnd) 0 else 1
                        },
                        onDragEnd = { activeHandle = null },
                        onDragCancel = { activeHandle = null },
                        onDrag = { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val angleRad = atan2(change.position.y - cy, change.position.x - cx)
                            var deg = Math.toDegrees(angleRad.toDouble()) + 90.0
                            if (deg < 0) deg += 360.0
                            val rawMinute = ((deg / 360.0) * 1440.0).roundToInt()
                            val snappedMinute = ((rawMinute + 15) / 30 * 30) % 1440

                            when (activeHandle) {
                                0 -> {
                                    // Moving start handle rotates the whole schedule cleanly
                                    onScheduleChanged(snappedMinute, fastingMinutes)
                                }
                                1 -> {
                                    // Moving end handle adjusts fasting duration within [minFast, maxFast]
                                    var delta = snappedMinute - startMinuteOfDay
                                    if (delta <= 0) delta += 1440
                                    val clampedDuration = delta.coerceIn(minFastMinutes, maxFastMinutes)
                                    val snappedDuration = (clampedDuration / 30) * 30
                                    onScheduleChanged(startMinuteOfDay, snappedDuration)
                                }
                            }
                        }
                    )
                }
        ) {
            val strokePx = 22.dp.toPx()
            val pad = 26.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2, this.size.height - pad * 2)
            val topLeft = Offset(pad, pad)
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val radius = (this.size.minDimension / 2f) - pad

            // Eating window background ring
            drawArc(
                color = eatingArcColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Fasting window arc
            val startAngle = -90f + (startMinuteOfDay / 1440f) * 360f
            val sweepAngle = (fastingMinutes / 1440f) * 360f
            drawArc(
                color = fastingArcColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // 24h cardinal markers (0, 6, 12, 18)
            for (h in 0 until 24) {
                val rad = Math.toRadians(-90.0 + h * 15.0)
                val innerR = radius - strokePx * 0.85f
                val outerR = innerR - if (h % 6 == 0) 6.dp.toPx() else 3.dp.toPx()
                drawLine(
                    color = labelColor.copy(alpha = if (h % 6 == 0) 0.55f else 0.22f),
                    start = Offset(cx + (innerR * cos(rad)).toFloat(), cy + (innerR * sin(rad)).toFloat()),
                    end = Offset(cx + (outerR * cos(rad)).toFloat(), cy + (outerR * sin(rad)).toFloat()),
                    strokeWidth = if (h % 6 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Start & End handles
            val startRad = Math.toRadians(startAngle.toDouble())
            val endRad = Math.toRadians((startAngle + sweepAngle).toDouble())
            val startPos = Offset(cx + (radius * cos(startRad)).toFloat(), cy + (radius * sin(startRad)).toFloat())
            val endPos = Offset(cx + (radius * cos(endRad)).toFloat(), cy + (radius * sin(endRad)).toFloat())

            drawCircle(color = handleColor, radius = 13.dp.toPx(), center = startPos)
            drawCircle(color = fastingArcColor, radius = 6.dp.toPx(), center = startPos)

            drawCircle(color = handleColor, radius = 13.dp.toPx(), center = endPos)
            drawCircle(color = eatingArcColor, radius = 6.dp.toPx(), center = endPos)
        }

        val fastHours = fastingMinutes / 60f
        val fastLabel = if (fastingMinutes % 60 == 0) "${fastingMinutes / 60}小时" else String.format("%.1f小时", fastHours)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = fastLabel,
                style = MaterialTheme.typography.headlineMedium,
                color = labelColor
            )
            Text(
                text = "拖动圆点调整起止",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor.copy(alpha = 0.7f)
            )
        }
    }
}

data class WeightChartPoint(
    val epochDay: Long,
    val label: String,
    val valueDisplay: Double,
    val movingAvgDisplay: Double?
)

/**
 * Native interactive Weight Trend Chart with smooth path, 7-day moving average dashed curve,
 * optional goal weight line, and touch/drag inspection cursor.
 * Never fills missing days with 0 and never distorts the Y axis.
 */
@Composable
fun WeightTrendChart(
    points: List<WeightChartPoint>,
    minY: Double,
    maxY: Double,
    targetValueDisplay: Double?,
    lineColor: Color,
    movingAvgColor: Color,
    targetLineColor: Color,
    gridColor: Color,
    onPointSelected: (WeightChartPoint?) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val reveal = remember(points.size) { Animatable(if (reducedMotion) 1f else 0f) }
    val sweepSpec = ShikeMotion.chartSweepSpec(durationMillis = 680)
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    LaunchedEffect(points) {
        if (!reducedMotion) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, animationSpec = sweepSpec)
        } else {
            reveal.snapTo(1f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .pointerInput(points) {
                detectTapGestures { offset ->
                    if (points.isEmpty()) return@detectTapGestures
                    val idx = findNearestPointIndex(offset.x, size.width.toFloat(), points)
                    selectedIndex = idx
                    onPointSelected(points.getOrNull(idx))
                }
            }
            .pointerInput(points) {
                detectDragGestures(
                    onDrag = { change, _ ->
                        change.consume()
                        if (points.isEmpty()) return@detectDragGestures
                        val idx = findNearestPointIndex(change.position.x, size.width.toFloat(), points)
                        selectedIndex = idx
                        onPointSelected(points.getOrNull(idx))
                    }
                )
            }
    ) {
        if (points.isEmpty()) return@Canvas
        val padH = 18.dp.toPx()
        val padV = 18.dp.toPx()
        val chartW = size.width - padH * 2f
        val chartH = size.height - padV * 2f
        val yRange = (maxY - minY).coerceAtLeast(0.5)

        val firstDay = points.first().epochDay
        val lastDay = points.last().epochDay
        val daySpan = (lastDay - firstDay).coerceAtLeast(1L)

        fun xFor(point: WeightChartPoint, index: Int): Float {
            return if (points.size == 1) {
                padH + chartW / 2f
            } else {
                padH + ((point.epochDay - firstDay).toFloat() / daySpan.toFloat()) * chartW
            }
        }

        fun yFor(value: Double): Float {
            val normalized = ((value - minY) / yRange).toFloat().coerceIn(0f, 1f)
            return padV + chartH * (1f - normalized)
        }

        // Subtle horizontal reference lines
        for (i in 0..3) {
            val y = padV + (chartH / 3f) * i
            drawLine(
                color = gridColor.copy(alpha = 0.25f),
                start = Offset(padH, y),
                end = Offset(size.width - padH, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Optional goal weight reference line
        if (targetValueDisplay != null && targetValueDisplay in minY..maxY) {
            val ty = yFor(targetValueDisplay)
            drawLine(
                color = targetLineColor,
                start = Offset(padH, ty),
                end = Offset(size.width - padH, ty),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )
        }

        val coords = points.mapIndexed { idx, p -> Offset(xFor(p, idx), yFor(p.valueDisplay)) }
        val visibleCount = ((coords.size * reveal.value).roundToInt()).coerceIn(1, coords.size)
        val visibleCoords = coords.take(visibleCount)

        // Soft vertical gradient fill under actual weight curve
        if (visibleCoords.size >= 2) {
            val areaPath = Path().apply {
                moveTo(visibleCoords.first().x, padV + chartH)
                lineTo(visibleCoords.first().x, visibleCoords.first().y)
                for (i in 1 until visibleCoords.size) {
                    val prev = visibleCoords[i - 1]
                    val curr = visibleCoords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
                lineTo(visibleCoords.last().x, padV + chartH)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.24f), Color.Transparent),
                    startY = padV,
                    endY = padV + chartH
                )
            )

            // Main weight trend curve
            val linePath = Path().apply {
                moveTo(visibleCoords.first().x, visibleCoords.first().y)
                for (i in 1 until visibleCoords.size) {
                    val prev = visibleCoords[i - 1]
                    val curr = visibleCoords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 3.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // 7-day moving average smooth curve (using only real non-null points)
        val maCoords = points.mapIndexedNotNull { idx, p ->
            p.movingAvgDisplay?.let { Offset(xFor(p, idx), yFor(it)) }
        }.take(visibleCount)
        if (maCoords.size >= 2) {
            val maPath = Path().apply {
                moveTo(maCoords.first().x, maCoords.first().y)
                for (i in 1 until maCoords.size) {
                    val prev = maCoords[i - 1]
                    val curr = maCoords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = maPath,
                color = movingAvgColor,
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
                )
            )
        }

        // Data points & active draggable cursor
        visibleCoords.forEachIndexed { idx, pt ->
            val isSelected = selectedIndex == idx
            if (isSelected) {
                drawLine(
                    color = lineColor.copy(alpha = 0.4f),
                    start = Offset(pt.x, padV),
                    end = Offset(pt.x, padV + chartH),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 12.dp.toPx(), center = pt)
                drawCircle(color = lineColor, radius = 6.dp.toPx(), center = pt)
            } else if (visibleCoords.size <= 35) {
                drawCircle(color = lineColor, radius = 3.8.dp.toPx(), center = pt)
            }
        }
    }
}

private fun findNearestPointIndex(touchX: Float, width: Float, points: List<WeightChartPoint>): Int {
    if (points.size <= 1) return 0
    val pad = 48f
    val chartW = (width - pad * 2f).coerceAtLeast(1f)
    val firstDay = points.first().epochDay
    val lastDay = points.last().epochDay
    val span = (lastDay - firstDay).coerceAtLeast(1L)
    var bestIdx = 0
    var bestDist = Float.MAX_VALUE
    points.forEachIndexed { idx, p ->
        val px = pad + ((p.epochDay - firstDay).toFloat() / span.toFloat()) * chartW
        val dist = kotlin.math.abs(px - touchX)
        if (dist < bestDist) {
            bestDist = dist
            bestIdx = idx
        }
    }
    return bestIdx
}

/**
 * Compact sparkline for the Home weight quick card.
 */
@Composable
fun MiniSparkline(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minVal = values.min()
        val maxVal = values.max()
        val span = (maxVal - minVal).coerceAtLeast(0.4)
        val pad = 4.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        val path = Path()
        values.forEachIndexed { index, v ->
            val x = pad + (index.toFloat() / (values.size - 1)) * w
            val y = pad + h * (1f - ((v - minVal) / span).toFloat())
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Rounded expressive bar chart for fasting durations & water intake trends.
 */
@Composable
fun RoundedBarChart(
    values: List<Float>,
    maxValue: Float,
    barColor: Color,
    highlightBarColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    goalLineValue: Float? = null,
    goalLineColor: Color = barColor
) {
    val reducedMotion = LocalReducedMotion.current
    val reveal = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val sweepSpec = ShikeMotion.chartSweepSpec(durationMillis = 360)

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            reveal.animateTo(1f, animationSpec = sweepSpec)
        } else {
            reveal.snapTo(1f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        if (values.isEmpty()) return@Canvas
        val safeMax = maxValue.coerceAtLeast(1f)
        val count = values.size
        val gap = (size.width / (count * 3.4f)).coerceIn(6.dp.toPx(), 16.dp.toPx())
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8.dp.toPx())
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

        values.forEachIndexed { idx, v ->
            val left = idx * (barWidth + gap)
            // Ultra-light vertical slot track so real data pops effortlessly
            drawRoundRect(
                color = trackColor.copy(alpha = 0.14f),
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = corner
            )
            drawRoundRect(
                color = trackColor.copy(alpha = 0.28f),
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = corner,
                style = Stroke(width = 1.dp.toPx())
            )
            val ratio = (v / safeMax).coerceIn(0f, 1f) * reveal.value
            val barH = (size.height * ratio).coerceAtLeast(if (v > 0f) barWidth * 0.65f else 0f)
            if (barH > 0f) {
                val metGoal = goalLineValue != null && v >= goalLineValue
                drawRoundRect(
                    color = if (metGoal) highlightBarColor else barColor,
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = corner
                )
            }
        }

        if (goalLineValue != null && goalLineValue <= safeMax) {
            val y = size.height * (1f - (goalLineValue / safeMax))
            drawLine(
                color = goalLineColor.copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }
    }
}

data class DonutSlice(
    val label: String,
    val value: Float,
    val color: Color
)

/**
 * Clean Material 3 Donut chart for fasting plan distribution.
 */
@Composable
fun PlanDistributionDonut(
    slices: List<DonutSlice>,
    emptyColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    centerContent: @Composable () -> Unit = {}
) {
    val total = slices.sumOf { it.value.toDouble() }.toFloat()
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 17.dp.toPx()
            val pad = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            if (total <= 0f) {
                drawArc(
                    color = emptyColor.copy(alpha = 0.45f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                return@Canvas
            }
            var currentAngle = -90f
            slices.filter { it.value > 0f }.forEach { slice ->
                val sweep = (slice.value / total) * 360f
                drawArc(
                    color = slice.color,
                    startAngle = currentAngle,
                    sweepAngle = (sweep - 5f).coerceAtLeast(2f),
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                currentAngle += sweep
            }
        }
        centerContent()
    }
}

/**
 * Horizontal 24-hour visual bar showing eating vs fasting distribution for plan comparison cards.
 */
@Composable
fun DayRhythmBar24h(
    startMinuteOfDay: Int,
    fastingMinutes: Int,
    fastingColor: Color,
    eatingColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = eatingColor,
            size = size,
            cornerRadius = corner
        )
        val startFrac = (startMinuteOfDay % 1440) / 1440f
        val durFrac = (fastingMinutes.coerceIn(0, 1440)) / 1440f
        val firstPart = min(1f - startFrac, durFrac)
        val overflow = (durFrac - firstPart).coerceAtLeast(0f)

        if (firstPart > 0f) {
            drawRoundRect(
                color = fastingColor,
                topLeft = Offset(size.width * startFrac, 0f),
                size = Size(size.width * firstPart, size.height),
                cornerRadius = corner
            )
        }
        if (overflow > 0f) {
            drawRoundRect(
                color = fastingColor,
                topLeft = Offset(0f, 0f),
                size = Size(size.width * overflow, size.height),
                cornerRadius = corner
            )
        }
    }
}
