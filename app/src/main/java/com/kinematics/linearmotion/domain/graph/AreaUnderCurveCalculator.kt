package com.kinematics.linearmotion.domain.graph

import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphPoint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class CurveAreaResult(
    val startTime: Double,
    val endTime: Double,
    val signedArea: Double,
    val unsignedArea: Double
)

class AreaUnderCurveCalculator(
    private val epsilon: Double = 1e-9
) {
    /**
     * Integrates any piecewise-linear GraphDataset over [startTime, endTime],
     * splitting segments cleanly at zero crossings so unsignedArea is exact.
     */
    fun computeArea(
        dataset: GraphDataset,
        startTime: Double = dataset.minTime,
        endTime: Double = dataset.maxTime
    ): CurveAreaResult {
        val pts = dataset.points
        if (pts.size < 2 || endTime <= startTime + epsilon) {
            return CurveAreaResult(startTime, endTime, 0.0, 0.0)
        }

        var signedTotal = 0.0
        var unsignedTotal = 0.0

        for (i in 0 until pts.size - 1) {
            val p1 = pts[i]
            val p2 = pts[i + 1]
            val segStart = p1.time
            val segEnd = p2.time

            if (segEnd <= segStart + epsilon) continue
            val overlapStart = max(startTime, segStart)
            val overlapEnd = min(endTime, segEnd)
            if (overlapEnd <= overlapStart + epsilon) continue

            val y1 = interpolateY(p1, p2, overlapStart)
            val y2 = interpolateY(p1, p2, overlapEnd)
            val dt = overlapEnd - overlapStart

            val segSigned = 0.5 * (y1 + y2) * dt
            signedTotal += segSigned

            val crossesZero = (y1 > epsilon && y2 < -epsilon) || (y1 < -epsilon && y2 > epsilon)
            unsignedTotal += if (crossesZero) {
                val tZero = overlapStart + (abs(y1) / (abs(y1) + abs(y2))) * dt
                val area1 = 0.5 * abs(y1) * (tZero - overlapStart)
                val area2 = 0.5 * abs(y2) * (overlapEnd - tZero)
                area1 + area2
            } else {
                abs(segSigned)
            }
        }

        return CurveAreaResult(
            startTime = startTime,
            endTime = endTime,
            signedArea = cleanZero(signedTotal),
            unsignedArea = cleanZero(unsignedTotal)
        )
    }

    private fun interpolateY(p1: GraphPoint, p2: GraphPoint, t: Double): Double {
        val dt = p2.time - p1.time
        if (abs(dt) <= epsilon) return p1.value
        val fraction = (t - p1.time) / dt
        return p1.value + fraction * (p2.value - p1.value)
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value
}