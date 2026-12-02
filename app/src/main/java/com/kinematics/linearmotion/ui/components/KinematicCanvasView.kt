package com.kinematics.linearmotion.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kinematics.linearmotion.domain.model.GraphAnnotation
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphPoint
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.ui.theme.AccelerationCurveColor
import com.kinematics.linearmotion.ui.theme.DisplacementCurveColor
import com.kinematics.linearmotion.ui.theme.ParticleBCurveColor
import com.kinematics.linearmotion.ui.theme.SpeedCurveColor
import com.kinematics.linearmotion.ui.theme.VelocityCurveColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun KinematicCanvasView(
    dataset: GraphDataset,
    modifier: Modifier = Modifier,
    canvasHeight: Dp = 210.dp,
    curveColor: Color = defaultColorFor(dataset.type),
    secondaryDataset: GraphDataset? = null,
    secondaryColor: Color = ParticleBCurveColor,
    scrubTime: Double? = null,
    onScrubTimeChanged: ((Double) -> Unit)? = null,
    showShadedArea: Boolean = true,
    tangentOverlay: GraphAnnotation.TangentLine? = null
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val zeroAxisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val labelArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val scrubberColor = MaterialTheme.colorScheme.primary

    val axisPaint = remember(labelArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = 26f
            typeface = Typeface.MONOSPACE
        }
    }

    val combinedMinT = min(dataset.minTime, secondaryDataset?.minTime ?: dataset.minTime)
    val combinedMaxT = max(dataset.maxTime, secondaryDataset?.maxTime ?: dataset.maxTime)
        .let { if (it <= combinedMinT + 1e-9) combinedMinT + 1.0 else it }

    val rawMinY = min(
        min(dataset.minValue, 0.0),
        secondaryDataset?.minValue ?: 0.0
    )
    val rawMaxY = max(
        max(dataset.maxValue, 0.0),
        secondaryDataset?.maxValue ?: 0.0
    )
    val ySpan = (rawMaxY - rawMinY).let { if (it <= 1e-9) 2.0 else it }
    val minY = rawMinY - ySpan * 0.1
    val maxY = rawMaxY + ySpan * 0.1

    val interactionModifier = if (onScrubTimeChanged != null) {
        Modifier
            .pointerInput(combinedMinT, combinedMaxT) {
                detectTapGestures { offset ->
                    val leftPad = 84f
                    val rightPad = 24f
                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val fraction = ((offset.x - leftPad) / plotW).coerceIn(0f, 1f)
                    onScrubTimeChanged(combinedMinT + fraction * (combinedMaxT - combinedMinT))
                }
            }
            .pointerInput(combinedMinT, combinedMaxT) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val leftPad = 84f
                    val rightPad = 24f
                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val fraction = ((change.position.x - leftPad) / plotW).coerceIn(0f, 1f)
                    onScrubTimeChanged(combinedMinT + fraction * (combinedMaxT - combinedMinT))
                }
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(canvasHeight)
            .then(interactionModifier)
    ) {
        val leftPad = 84f
        val rightPad = 24f
        val topPad = 24f
        val bottomPad = 42f

        val plotLeft = leftPad
        val plotRight = size.width - rightPad
        val plotTop = topPad
        val plotBottom = size.height - bottomPad
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

        fun mapX(t: Double): Float {
            val frac = ((t - combinedMinT) / (combinedMaxT - combinedMinT)).toFloat().coerceIn(0f, 1f)
            return plotLeft + frac * plotWidth
        }

        fun mapY(v: Double): Float {
            val frac = ((v - minY) / (maxY - minY)).toFloat().coerceIn(0f, 1f)
            return plotBottom - frac * plotHeight
        }

        // 1. Horizontal & vertical grid lines
        val gridSteps = 4
        for (i in 0..gridSteps) {
            val frac = i.toFloat() / gridSteps
            val y = plotBottom - frac * plotHeight
            val yVal = minY + frac * (maxY - minY)
            drawLine(gridColor, Offset(plotLeft, y), Offset(plotRight, y), strokeWidth = 1.5f)
            drawContext.canvas.nativeCanvas.drawText(
                formatTick(yVal),
                8f,
                y + 9f,
                axisPaint
            )

            val x = plotLeft + frac * plotWidth
            val tVal = combinedMinT + frac * (combinedMaxT - combinedMinT)
            drawLine(gridColor, Offset(x, plotTop), Offset(x, plotBottom), strokeWidth = 1.5f)
            drawContext.canvas.nativeCanvas.drawText(
                "${formatTick(tVal)}s",
                x - 22f,
                size.height - 10f,
                axisPaint
            )
        }

        // 2. Zero baseline (y = 0)
        val zeroY = mapY(0.0)
        if (zeroY in plotTop..plotBottom) {
            drawLine(
                color = zeroAxisColor,
                start = Offset(plotLeft, zeroY),
                end = Offset(plotRight, zeroY),
                strokeWidth = 2.5f
            )
        }

        // 3. Shaded area under primary curve (useful for v-t, |v|-t, and a-t)
        if (showShadedArea && dataset.points.size >= 2 && dataset.type != GraphType.DISPLACEMENT_TIME) {
            val fillPath = Path().apply {
                val first = dataset.points.first()
                moveTo(mapX(first.time), zeroY)
                for (pt in dataset.points) {
                    lineTo(mapX(pt.time), mapY(pt.value))
                }
                val last = dataset.points.last()
                lineTo(mapX(last.time), zeroY)
                close()
            }
            drawPath(
                path = fillPath,
                color = curveColor.copy(alpha = 0.16f)
            )
        }

        // 4. Secondary curve (e.g. Particle B in Two-Particle encounter view)
        secondaryDataset?.let { sec ->
            if (sec.points.size >= 2) {
                val secPath = buildCurvePath(sec.points, ::mapX, ::mapY)
                drawPath(
                    path = secPath,
                    color = secondaryColor,
                    style = Stroke(
                        width = 4.5f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
            }
        }

        // 5. Primary curve
        if (dataset.points.size >= 2) {
            val primaryPath = buildCurvePath(dataset.points, ::mapX, ::mapY)
            drawPath(
                path = primaryPath,
                color = curveColor,
                style = Stroke(
                    width = 5.5f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // 6. KeyPoint annotations (turning points, meeting points, start/end)
        dataset.annotations.filterIsInstance<GraphAnnotation.KeyPoint>().forEach { kp ->
            val cx = mapX(kp.time)
            val cy = mapY(kp.value)
            drawCircle(color = Color.White, radius = 8f, center = Offset(cx, cy))
            drawCircle(color = curveColor, radius = 5.5f, center = Offset(cx, cy))
        }

        // 7. Tangent slope overlay
        tangentOverlay?.let { tangent ->
            val spanT = (combinedMaxT - combinedMinT) * 0.18
            val tLeft = (tangent.time - spanT).coerceAtLeast(combinedMinT)
            val tRight = (tangent.time + spanT).coerceAtMost(combinedMaxT)
            val yLeft = tangent.value + tangent.slope * (tLeft - tangent.time)
            val yRight = tangent.value + tangent.slope * (tRight - tangent.time)

            drawLine(
                color = Color(0xFF9333EA),
                start = Offset(mapX(tLeft), mapY(yLeft)),
                end = Offset(mapX(tRight), mapY(yRight)),
                strokeWidth = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }

        // 8. Interactive time scrubber cursor
        if (scrubTime != null && dataset.points.isNotEmpty()) {
            val clampedT = scrubTime.coerceIn(combinedMinT, combinedMaxT)
            val sx = mapX(clampedT)
            drawLine(
                color = scrubberColor,
                start = Offset(sx, plotTop),
                end = Offset(sx, plotBottom),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            val yAtScrub = interpolateDatasetValue(dataset.points, clampedT)
            val sy = mapY(yAtScrub)
            drawCircle(color = Color.White, radius = 10f, center = Offset(sx, sy))
            drawCircle(color = scrubberColor, radius = 7f, center = Offset(sx, sy))
        }
    }
}

private fun buildCurvePath(
    points: List<GraphPoint>,
    mapX: (Double) -> Float,
    mapY: (Double) -> Float
): Path {
    return Path().apply {
        val first = points.first()
        moveTo(mapX(first.time), mapY(first.value))
        for (i in 1 until points.size) {
            lineTo(mapX(points[i].time), mapY(points[i].value))
        }
    }
}

fun interpolateDatasetValue(points: List<GraphPoint>, queryTime: Double): Double {
    if (points.isEmpty()) return 0.0
    if (points.size == 1 || queryTime <= points.first().time) return points.first().value
    if (queryTime >= points.last().time) return points.last().value

    for (i in 0 until points.size - 1) {
        val p1 = points[i]
        val p2 = points[i + 1]
        if (queryTime <= p2.time + 1e-9) {
            val dt = p2.time - p1.time
            if (abs(dt) <= 1e-9) return p1.value
            val fraction = ((queryTime - p1.time) / dt).coerceIn(0.0, 1.0)
            return p1.value + fraction * (p2.value - p1.value)
        }
    }
    return points.last().value
}

private fun defaultColorFor(type: GraphType): Color = when (type) {
    GraphType.DISPLACEMENT_TIME -> DisplacementCurveColor
    GraphType.VELOCITY_TIME -> VelocityCurveColor
    GraphType.SPEED_TIME -> SpeedCurveColor
    GraphType.ACCELERATION_TIME -> AccelerationCurveColor
}

private fun formatTick(value: Double): String {
    val clean = if (abs(value) <= 1e-7) 0.0 else value
    return String.format(Locale.US, "%.3g", clean)
}