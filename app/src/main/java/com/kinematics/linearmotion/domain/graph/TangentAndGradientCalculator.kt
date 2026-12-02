package com.kinematics.linearmotion.domain.graph

import com.kinematics.linearmotion.domain.model.GraphAnnotation
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphPoint
import com.kinematics.linearmotion.domain.model.GraphType
import java.util.Locale
import kotlin.math.abs

data class GradientEvaluation(
    val time: Double,
    val valueAtTime: Double,
    val slope: Double,
    val physicalQuantityLabel: String,
    val unitSymbol: String
)

class TangentAndGradientCalculator(
    private val epsilon: Double = 1e-9
) {
    /**
     * Evaluates the instantaneous slope (tangent) on a GraphDataset at [queryTime]
     * using central differences over adjacent sample points.
     */
    fun evaluateTangent(
        dataset: GraphDataset,
        queryTime: Double
    ): GradientEvaluation {
        val pts = dataset.points
        val (quantityLabel, unitSymbol) = metadataFor(dataset.type)

        if (pts.isEmpty()) {
            return GradientEvaluation(queryTime, 0.0, 0.0, quantityLabel, unitSymbol)
        }
        if (pts.size == 1) {
            return GradientEvaluation(pts[0].time, pts[0].value, 0.0, quantityLabel, unitSymbol)
        }

        val clampedT = queryTime.coerceIn(dataset.minTime, dataset.maxTime)
        val idx = findSegmentIndex(pts, clampedT)
        val p1 = pts[idx]
        val p2 = pts[idx + 1]

        val valAtT = interpolateValue(p1, p2, clampedT)
        val slope = if (dataset.type == GraphType.ACCELERATION_TIME) {
            0.0
        } else {
            val dt = p2.time - p1.time
            if (abs(dt) <= epsilon) 0.0 else (p2.value - p1.value) / dt
        }

        return GradientEvaluation(
            time = clampedT,
            valueAtTime = cleanZero(valAtT),
            slope = cleanZero(slope),
            physicalQuantityLabel = quantityLabel,
            unitSymbol = unitSymbol
        )
    }

    /**
     * Computes the average (secant) gradient Δy / Δt between [startTime] and [endTime].
     */
    fun computeSecantGradient(
        dataset: GraphDataset,
        startTime: Double,
        endTime: Double
    ): GradientEvaluation {
        val (quantityLabel, unitSymbol) = metadataFor(dataset.type)
        val dt = endTime - startTime
        if (abs(dt) <= epsilon || dataset.points.isEmpty()) {
            return GradientEvaluation(startTime, 0.0, 0.0, "Average $quantityLabel", unitSymbol)
        }
        val y1 = valueAt(dataset.points, startTime)
        val y2 = valueAt(dataset.points, endTime)
        val avgSlope = (y2 - y1) / dt
        return GradientEvaluation(
            time = 0.5 * (startTime + endTime),
            valueAtTime = cleanZero(0.5 * (y1 + y2)),
            slope = cleanZero(avgSlope),
            physicalQuantityLabel = "Average $quantityLabel",
            unitSymbol = unitSymbol
        )
    }

    fun toTangentAnnotation(evaluation: GradientEvaluation): GraphAnnotation.TangentLine {
        val label = if (evaluation.unitSymbol.isNotEmpty()) {
            "${evaluation.physicalQuantityLabel} = ${fmt(evaluation.slope)} ${evaluation.unitSymbol}"
        } else {
            "Slope = ${fmt(evaluation.slope)}"
        }
        return GraphAnnotation.TangentLine(
            time = evaluation.time,
            value = evaluation.valueAtTime,
            slope = evaluation.slope,
            label = label
        )
    }

    private fun valueAt(pts: List<GraphPoint>, t: Double): Double {
        if (pts.size == 1) return pts[0].value
        val idx = findSegmentIndex(pts, t)
        return interpolateValue(pts[idx], pts[idx + 1], t)
    }

    private fun findSegmentIndex(pts: List<GraphPoint>, t: Double): Int {
        for (i in 0 until pts.size - 1) {
            if (t <= pts[i + 1].time + epsilon) {
                return i
            }
        }
        return pts.size - 2
    }

    private fun interpolateValue(p1: GraphPoint, p2: GraphPoint, t: Double): Double {
        val dt = p2.time - p1.time
        if (abs(dt) <= epsilon) return p1.value
        val fraction = ((t - p1.time) / dt).coerceIn(0.0, 1.0)
        return p1.value + fraction * (p2.value - p1.value)
    }

    private fun metadataFor(type: GraphType): Pair<String, String> = when (type) {
        GraphType.DISPLACEMENT_TIME -> "Instantaneous Velocity (v)" to "m/s"
        GraphType.VELOCITY_TIME -> "Instantaneous Acceleration (a)" to "m/s²"
        GraphType.SPEED_TIME -> "Rate of Change of Speed (d|v|/dt)" to "m/s²"
        GraphType.ACCELERATION_TIME -> "Jerk (da/dt)" to "m/s³"
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", cleanZero(value))
}