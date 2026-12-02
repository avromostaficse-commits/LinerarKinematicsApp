package com.kinematics.linearmotion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kinematics.linearmotion.domain.model.ParticleInitialConfig
import com.kinematics.linearmotion.domain.model.TwoParticleSolution
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun DualParticleCanvasView(
    solution: TwoParticleSolution,
    maxTime: Double,
    scrubTime: Double,
    onScrubTimeChanged: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorA = Color(0xFF0284C7) // Sky-600 for Particle A
    val colorB = Color(0xFFD97706) // Amber-600 for Particle B
    val meetColor = Color(0xFF10B981) // Emerald-500 for Meeting Points
    val nearMissColor = Color(0xFFEF4444) // Red-500 for Closest Approach
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val zeroAxisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val cursorColor = MaterialTheme.colorScheme.primary

    val particleA = solution.scenario.particleA
    val particleB = solution.scenario.particleB
    val safeMaxTime = max(1.0, maxTime)

    val steps = 140
    val samplesA = (0..steps).map { idx ->
        val t = (safeMaxTime * idx) / steps
        t to evalPosition(particleA, t)
    }
    val samplesB = (0..steps).map { idx ->
        val t = (safeMaxTime * idx) / steps
        t to evalPosition(particleB, t)
    }

    val rawMinY = min(samplesA.minOf { it.second }, samplesB.minOf { it.second })
    val rawMaxY = max(samplesA.maxOf { it.second }, samplesB.maxOf { it.second })
    val spanY = (rawMaxY - rawMinY).let { if (it < 1e-6) 2.0 else it }
    val minY = rawMinY - spanY * 0.1
    val maxY = rawMaxY + spanY * 0.1

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(color = colorA, label = particleA.name)
                LegendChip(color = colorB, label = particleB.name)
                if (solution.encounters.isNotEmpty()) {
                    LegendChip(color = meetColor, label = "Meet")
                } else {
                    LegendChip(color = nearMissColor, label = "Min Gap")
                }
            }
            Text(
                text = "x: ${fmtAxis(minY)}..${fmtAxis(maxY)} m",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .pointerInput(safeMaxTime) {
                    detectTapGestures { offset ->
                        val padL = 24.dp.toPx()
                        val padR = 16.dp.toPx()
                        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                        val frac = ((offset.x - padL) / plotW).coerceIn(0f, 1f)
                        onScrubTimeChanged(frac * safeMaxTime)
                    }
                }
                .pointerInput(safeMaxTime) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val padL = 24.dp.toPx()
                        val padR = 16.dp.toPx()
                        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                        val frac = ((change.position.x - padL) / plotW).coerceIn(0f, 1f)
                        onScrubTimeChanged(frac * safeMaxTime)
                    }
                }
        ) {
            val padL = 24.dp.toPx()
            val padR = 16.dp.toPx()
            val padT = 16.dp.toPx()
            val padB = 22.dp.toPx()

            val plotW = (size.width - padL - padR).coerceAtLeast(1f)
            val plotH = (size.height - padT - padB).coerceAtLeast(1f)

            fun toX(t: Double): Float = padL + ((t / safeMaxTime).toFloat().coerceIn(0f, 1f)) * plotW
            fun toY(x: Double): Float {
                val norm = ((x - minY) / (maxY - minY)).toFloat().coerceIn(0f, 1f)
                return padT + plotH * (1f - norm)
            }

            // Grid lines (4x4)
            for (i in 0..4) {
                val gx = padL + (plotW * i) / 4f
                drawLine(gridColor, Offset(gx, padT), Offset(gx, padT + plotH), strokeWidth = 1.dp.toPx())
                val gy = padT + (plotH * i) / 4f
                drawLine(gridColor, Offset(padL, gy), Offset(padL + plotW, gy), strokeWidth = 1.dp.toPx())
            }

            // Zero position line if inside bounds
            if (0.0 in minY..maxY) {
                val zeroY = toY(0.0)
                drawLine(
                    color = zeroAxisColor,
                    start = Offset(padL, zeroY),
                    end = Offset(padL + plotW, zeroY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }

            // Closest approach marker when no encounter occurs
            if (solution.encounters.isEmpty()) {
                solution.closestApproachTime?.let { tMin ->
                    if (tMin in 0.0..safeMaxTime) {
                        val cx = toX(tMin)
                        val yA = toY(evalPosition(particleA, tMin))
                        val yB = toY(evalPosition(particleB, tMin))
                        drawLine(
                            color = nearMissColor,
                            start = Offset(cx, yA),
                            end = Offset(cx, yB),
                            strokeWidth = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                        drawCircle(nearMissColor, radius = 4.dp.toPx(), center = Offset(cx, yA))
                        drawCircle(nearMissColor, radius = 4.dp.toPx(), center = Offset(cx, yB))
                    }
                }
            }

            // Curve A
            val pathA = Path().apply {
                samplesA.forEachIndexed { i, (t, pos) ->
                    val pt = Offset(toX(t), toY(pos))
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = pathA,
                color = colorA,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Curve B
            val pathB = Path().apply {
                samplesB.forEachIndexed { i, (t, pos) ->
                    val pt = Offset(toX(t), toY(pos))
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = pathB,
                color = colorB,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Encounter markers
            solution.encounters.forEach { ev ->
                if (ev.time in 0.0..safeMaxTime) {
                    val center = Offset(toX(ev.time), toY(ev.position))
                    drawCircle(meetColor.copy(alpha = 0.25f), radius = 11.dp.toPx(), center = center)
                    drawCircle(meetColor, radius = 5.5.dp.toPx(), center = center)
                    drawCircle(Color.White, radius = 2.dp.toPx(), center = center)
                }
            }

            // Interactive scrub cursor
            val clampedScrub = scrubTime.coerceIn(0.0, safeMaxTime)
            val scrubX = toX(clampedScrub)
            drawLine(
                color = cursorColor.copy(alpha = 0.7f),
                start = Offset(scrubX, padT),
                end = Offset(scrubX, padT + plotH),
                strokeWidth = 1.5.dp.toPx()
            )
            val scrubYA = toY(evalPosition(particleA, clampedScrub))
            val scrubYB = toY(evalPosition(particleB, clampedScrub))
            drawCircle(colorA, radius = 5.dp.toPx(), center = Offset(scrubX, scrubYA))
            drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(scrubX, scrubYA))
            drawCircle(colorB, radius = 5.dp.toPx(), center = Offset(scrubX, scrubYB))
            drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(scrubX, scrubYB))
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = Modifier.size(10.dp),
            shape = CircleShape,
            color = color
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun evalPosition(p: ParticleInitialConfig, t: Double): Double {
    if (t <= p.startTime) return p.initialPosition
    val dt = t - p.startTime
    return p.initialPosition + p.initialVelocity * dt + 0.5 * p.acceleration * dt * dt
}

private fun fmtAxis(v: Double): String =
    String.format(Locale.US, "%.3g", if (abs(v) <= 1e-8) 0.0 else v)