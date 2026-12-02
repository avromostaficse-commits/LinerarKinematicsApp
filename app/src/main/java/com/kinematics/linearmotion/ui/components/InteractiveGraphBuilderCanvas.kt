package com.kinematics.linearmotion.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kinematics.linearmotion.domain.model.GraphPoint
import com.kinematics.linearmotion.ui.theme.VelocityCurveColor
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.round

@Composable
fun InteractiveGraphBuilderCanvas(
    controlPoints: List<GraphPoint>,
    onPointDragged: (index: Int, updatedPoint: GraphPoint) -> Unit,
    modifier: Modifier = Modifier,
    canvasHeight: Dp = 230.dp,
    maxTime: Double = 10.0,
    minVelocity: Double = -20.0,
    maxVelocity: Double = 20.0
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val zeroAxisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    val labelArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val handleColor = MaterialTheme.colorScheme.primary

    var activeIndex by remember { mutableIntStateOf(-1) }

    val axisPaint = remember(labelArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = 26f
            typeface = Typeface.MONOSPACE
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(canvasHeight)
            .pointerInput(controlPoints, maxTime, minVelocity, maxVelocity) {
                val leftPad = 84f
                val rightPad = 28f
                val topPad = 24f
                val bottomPad = 42f
                val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                fun toPixel(pt: GraphPoint): Offset {
                    val x = leftPad + ((pt.time / maxTime).toFloat().coerceIn(0f, 1f)) * plotWidth
                    val yFrac = ((pt.value - minVelocity) / (maxVelocity - minVelocity)).toFloat().coerceIn(0f, 1f)
                    val y = (size.height - bottomPad) - yFrac * plotHeight
                    return Offset(x, y)
                }

                detectDragGestures(
                    onDragStart = { startOffset ->
                        var nearest = -1
                        var bestDist = 64f
                        controlPoints.forEachIndexed { idx, pt ->
                            val px = toPixel(pt)
                            val d = hypot(px.x - startOffset.x, px.y - startOffset.y)
                            if (d < bestDist) {
                                bestDist = d
                                nearest = idx
                            }
                        }
                        activeIndex = nearest
                    },
                    onDragEnd = { activeIndex = -1 },
                    onDragCancel = { activeIndex = -1 },
                    onDrag = { change, _ ->
                        change.consume()
                        val idx = activeIndex
                        if (idx in controlPoints.indices) {
                            val rawVFrac = (((size.height - bottomPad) - change.position.y) / plotHeight).coerceIn(0f, 1f)
                            val snappedV = round((minVelocity + rawVFrac * (maxVelocity - minVelocity)) * 2.0) / 2.0

                            val newTime = if (idx == 0) {
                                0.0
                            } else if (idx == controlPoints.lastIndex) {
                                maxTime
                            } else {
                                val minAllowedT = controlPoints[idx - 1].time + 0.5
                                val maxAllowedT = controlPoints[idx + 1].time - 0.5
                                val rawTFrac = ((change.position.x - leftPad) / plotWidth).coerceIn(0f, 1f)
                                val snappedT = round((rawTFrac * maxTime) * 2.0) / 2.0
                                snappedT.coerceIn(minAllowedT, maxAllowedT)
                            }

                            onPointDragged(idx, controlPoints[idx].copy(time = newTime, value = snappedV))
                        }
                    }
                )
            }
    ) {
        val leftPad = 84f
        val rightPad = 28f
        val topPad = 24f
        val bottomPad = 42f
        val plotLeft = leftPad
        val plotRight = size.width - rightPad
        val plotTop = topPad
        val plotBottom = size.height - bottomPad
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

        fun mapX(t: Double): Float =
            plotLeft + ((t / maxTime).toFloat().coerceIn(0f, 1f)) * plotWidth

        fun mapY(v: Double): Float {
            val frac = ((v - minVelocity) / (maxVelocity - minVelocity)).toFloat().coerceIn(0f, 1f)
            return plotBottom - frac * plotHeight
        }

        // Grid
        for (i in 0..4) {
            val frac = i / 4f
            val y = plotBottom - frac * plotHeight
            val vTick = minVelocity + frac * (maxVelocity - minVelocity)
            drawLine(gridColor, Offset(plotLeft, y), Offset(plotRight, y), 1.5f)
            drawContext.canvas.nativeCanvas.drawText(
                String.format(Locale.US, "%.0f", vTick),
                12f,
                y + 9f,
                axisPaint
            )

            val x = plotLeft + frac * plotWidth
            val tTick = frac * maxTime
            drawLine(gridColor, Offset(x, plotTop), Offset(x, plotBottom), 1.5f)
            drawContext.canvas.nativeCanvas.drawText(
                String.format(Locale.US, "%.1fs", tTick),
                x - 24f,
                size.height - 10f,
                axisPaint
            )
        }

        val zeroY = mapY(0.0)
        drawLine(zeroAxisColor, Offset(plotLeft, zeroY), Offset(plotRight, zeroY), 2.5f)

        if (controlPoints.size >= 2) {
            val areaPath = Path().apply {
                moveTo(mapX(controlPoints.first().time), zeroY)
                controlPoints.forEach { lineTo(mapX(it.time), mapY(it.value)) }
                lineTo(mapX(controlPoints.last().time), zeroY)
                close()
            }
            drawPath(areaPath, VelocityCurveColor.copy(alpha = 0.16f))

            val linePath = Path().apply {
                moveTo(mapX(controlPoints.first().time), mapY(controlPoints.first().value))
                for (i in 1 until controlPoints.size) {
                    lineTo(mapX(controlPoints[i].time), mapY(controlPoints[i].value))
                }
            }
            drawPath(
                path = linePath,
                color = VelocityCurveColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Draggable vertex handles
        controlPoints.forEachIndexed { idx, pt ->
            val center = Offset(mapX(pt.time), mapY(pt.value))
            val radius = if (idx == activeIndex) 16f else 12f
            drawCircle(color = Color.White, radius = radius + 3f, center = center)
            drawCircle(color = handleColor, radius = radius, center = center)
        }
    }
}