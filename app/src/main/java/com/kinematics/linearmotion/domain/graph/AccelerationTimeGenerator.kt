package com.kinematics.linearmotion.domain.graph

import com.kinematics.linearmotion.domain.model.GraphAnnotation
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphPoint
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.model.MotionStage
import com.kinematics.linearmotion.domain.model.MultiStageJourneySolution
import com.kinematics.linearmotion.domain.model.ResolvedMotionStage
import com.kinematics.linearmotion.domain.model.StageMotionType
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatSolution
import java.util.Locale
import kotlin.math.abs

class AccelerationTimeGenerator(
    private val epsilon: Double = 1e-9
) {
    fun generate(solution: SuvatSolution): GraphDataset {
        val singleStage = ResolvedMotionStage(
            stage = MotionStage(
                id = 1,
                label = "Stage 1",
                motionType = StageMotionType.CONSTANT_ACCELERATION,
                input = SuvatInput()
            ),
            startTime = 0.0,
            endTime = solution.resolved.time,
            startDisplacement = 0.0,
            endDisplacement = solution.resolved.displacement,
            solution = solution
        )
        return buildDataset(listOf(singleStage))
    }

    fun generate(journeySolution: MultiStageJourneySolution): GraphDataset {
        return buildDataset(journeySolution.resolvedStages)
    }

    private fun buildDataset(stages: List<ResolvedMotionStage>): GraphDataset {
        if (stages.isEmpty()) {
            return GraphDataset(
                type = GraphType.ACCELERATION_TIME,
                points = listOf(GraphPoint(0.0, 0.0)),
                minTime = 0.0,
                maxTime = 1.0,
                minValue = -1.0,
                maxValue = 1.0
            )
        }

        val points = mutableListOf<GraphPoint>()
        val annotations = mutableListOf<GraphAnnotation>()

        stages.forEachIndexed { stageIdx, resolvedStage ->
            val r = resolvedStage.solution.resolved
            val a = cleanZero(r.acceleration)
            points += GraphPoint(resolvedStage.startTime, a, stageIdx)
            if (resolvedStage.duration > epsilon) {
                points += GraphPoint(resolvedStage.endTime, a, stageIdx)
                val deltaV = cleanZero(r.finalVelocity - r.initialVelocity)
                annotations += GraphAnnotation.ShadedArea(
                    startTime = resolvedStage.startTime,
                    endTime = resolvedStage.endTime,
                    areaValue = deltaV,
                    label = "Δv = ${fmt(deltaV)} m/s"
                )
            }
        }

        val minT = points.minOf { it.time }
        val maxT = points.maxOf { it.time }.let { if (it <= minT + epsilon) minT + 1.0 else it }
        val rawMinA = points.minOf { it.value }
        val rawMaxA = points.maxOf { it.value }
        val (minA, maxA) = if (abs(rawMaxA - rawMinA) <= epsilon) {
            (rawMinA - 1.0) to (rawMaxA + 1.0)
        } else {
            rawMinA to rawMaxA
        }

        return GraphDataset(
            type = GraphType.ACCELERATION_TIME,
            points = points,
            minTime = minT,
            maxTime = maxT,
            minValue = minA,
            maxValue = maxA,
            annotations = annotations
        )
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", cleanZero(value))
}