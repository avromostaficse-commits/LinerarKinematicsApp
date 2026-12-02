package com.kinematics.linearmotion.ui.screens.graphs

import androidx.lifecycle.ViewModel
import com.kinematics.linearmotion.domain.graph.AreaUnderCurveCalculator
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphPoint
import com.kinematics.linearmotion.domain.model.GraphType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.abs

data class SegmentSummary(
    val index: Int,
    val timeRange: String,
    val acceleration: Double,
    val displacementDelta: Double
)

data class ReverseGraphUiState(
    val controlPoints: List<GraphPoint> = defaultVelocityControlPoints(),
    val netDisplacement: Double = 0.0,
    val totalDistance: Double = 0.0,
    val averageVelocity: Double = 0.0,
    val averageSpeed: Double = 0.0,
    val segments: List<SegmentSummary> = emptyList(),
    val derivedDisplacementDataset: GraphDataset = GraphDataset(
        type = GraphType.DISPLACEMENT_TIME,
        points = emptyList(),
        minTime = 0.0,
        maxTime = 10.0,
        minValue = 0.0,
        maxValue = 1.0
    )
)

class ReverseGraphViewModel(
    private val areaCalculator: AreaUnderCurveCalculator = AreaUnderCurveCalculator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReverseGraphUiState())
    val uiState: StateFlow<ReverseGraphUiState> = _uiState.asStateFlow()

    init {
        recomputeFromPoints(_uiState.value.controlPoints)
    }

    fun onPointDragged(index: Int, updatedPoint: GraphPoint) {
        val current = _uiState.value.controlPoints.toMutableList()
        if (index in current.indices) {
            current[index] = updatedPoint
            recomputeFromPoints(current)
        }
    }

    fun resetToTrapezoid() {
        recomputeFromPoints(defaultVelocityControlPoints())
    }

    fun loadReversalWaveform() {
        recomputeFromPoints(
            listOf(
                GraphPoint(0.0, 12.0),
                GraphPoint(3.0, 0.0),
                GraphPoint(6.0, -12.0),
                GraphPoint(10.0, 0.0)
            )
        )
    }

    private fun recomputeFromPoints(points: List<GraphPoint>) {
        val vtDataset = GraphDataset(
            type = GraphType.VELOCITY_TIME,
            points = points,
            minTime = points.first().time,
            maxTime = points.last().time,
            minValue = points.minOf { it.value },
            maxValue = points.maxOf { it.value }
        )
        val area = areaCalculator.computeArea(vtDataset)
        val totalTime = (points.last().time - points.first().time).coerceAtLeast(1e-6)

        val segList = mutableListOf<SegmentSummary>()
        val stPoints = mutableListOf(GraphPoint(0.0, 0.0))
        var cumulativeS = 0.0

        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]
            val dt = (p2.time - p1.time).coerceAtLeast(1e-6)
            val accel = (p2.value - p1.value) / dt
            val segDeltaS = 0.5 * (p1.value + p2.value) * dt

            segList.add(
                SegmentSummary(
                    index = i + 1,
                    timeRange = "${fmt(p1.time)}s → ${fmt(p2.time)}s",
                    acceleration = accel,
                    displacementDelta = segDeltaS
                )
            )

            val subSamples = 16
            for (k in 1..subSamples) {
                val frac = k.toDouble() / subSamples
                val subT = p1.time + frac * dt
                val subDt = frac * dt
                val subS = cumulativeS + p1.value * subDt + 0.5 * accel * subDt * subDt
                stPoints.add(GraphPoint(subT, subS))
            }
            cumulativeS += segDeltaS
        }

        val minS = stPoints.minOf { it.value }
        val maxS = stPoints.maxOf { it.value }

        _uiState.update {
            it.copy(
                controlPoints = points,
                netDisplacement = area.signedArea,
                totalDistance = area.unsignedArea,
                averageVelocity = area.signedArea / totalTime,
                averageSpeed = area.unsignedArea / totalTime,
                segments = segList,
                derivedDisplacementDataset = GraphDataset(
                    type = GraphType.DISPLACEMENT_TIME,
                    points = stPoints,
                    minTime = 0.0,
                    maxTime = totalTime,
                    minValue = minS,
                    maxValue = if (abs(maxS - minS) < 1e-6) minS + 1.0 else maxS
                )
            )
        }
    }

    companion object {
        fun fmt(value: Double): String {
            val clean = if (abs(value) <= 1e-7) 0.0 else value
            return String.format(Locale.US, "%.3g", clean)
        }
    }
}

private fun defaultVelocityControlPoints(): List<GraphPoint> = listOf(
    GraphPoint(0.0, 0.0),
    GraphPoint(3.0, 12.0),
    GraphPoint(7.0, 12.0),
    GraphPoint(10.0, 0.0)
)