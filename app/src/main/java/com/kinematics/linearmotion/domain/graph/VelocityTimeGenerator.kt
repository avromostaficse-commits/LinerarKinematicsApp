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

class VelocityTimeGenerator(
    private val epsilon: Double = 1e-9
) {
    fun generate(
        solution: SuvatSolution,
        samplesPerStage: Int = 40
    ): GraphDataset {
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
        return buildDataset(listOf(singleStage), samplesPerStage)
    }

    fun generate(
        journeySolution: MultiStageJourneySolution,
        samplesPerStage: Int = 30
    ): GraphDataset {
        return buildDataset(journeySolution.resolvedStages, samplesPerStage)
    }

    private fun buildDataset(
        stages: List<ResolvedMotionStage>,
        samplesPerStage: Int
    ): GraphDataset {
        if (stages.isEmpty()) {
            return GraphDataset(
                type = GraphType.VELOCITY_TIME,
                points = listOf(GraphPoint(0.0, 0.0)),
                minTime = 0.0,
                maxTime = 1.0,
                minValue = -1.0,
                maxValue = 1.0
            )
        }

        val points = mutableListOf<GraphPoint>()
        val annotations = mutableListOf<GraphAnnotation>()

        val firstResolved = stages.first().solution.resolved
        annotations += GraphAnnotation.KeyPoint(
            time = stages.first().startTime,
            value = firstResolved.initialVelocity,
            label = "u = ${fmt(firstResolved.initialVelocity)} m/s"
        )

        stages.forEachIndexed { stageIdx, resolvedStage ->
            val r = resolvedStage.solution.resolved
            val duration = resolvedStage.duration
            val reversal = resolvedStage.solution.directionReversal

            if (duration <= epsilon) {
                points += GraphPoint(resolvedStage.startTime, r.initialVelocity, stageIdx)
            } else {
                val count = samplesPerStage.coerceAtLeast(8)
                val timeSamples = sortedSetOf<Double>()
                for (i in 0..count) {
                    timeSamples += (duration * i) / count
                }
                if (reversal != null && reversal.reversalTime > epsilon && reversal.reversalTime < duration - epsilon) {
                    timeSamples += reversal.reversalTime
                }

                for (dt in timeSamples) {
                    val v = r.initialVelocity + r.acceleration * dt
                    points += GraphPoint(
                        time = resolvedStage.startTime + dt,
                        value = cleanZero(v),
                        stageIndex = stageIdx
                    )
                }

                if (reversal != null) {
                    val revGlobalT = resolvedStage.startTime + reversal.reversalTime
                    annotations += GraphAnnotation.KeyPoint(
                        time = revGlobalT,
                        value = 0.0,
                        label = "v = 0 @ ${fmt(revGlobalT)} s"
                    )
                }

                annotations += GraphAnnotation.ShadedArea(
                    startTime = resolvedStage.startTime,
                    endTime = resolvedStage.endTime,
                    areaValue = r.displacement,
                    label = "Δs = ${fmt(r.displacement)} m"
                )
            }
        }

        val lastResolved = stages.last().solution.resolved
        annotations += GraphAnnotation.KeyPoint(
            time = stages.last().endTime,
            value = lastResolved.finalVelocity,
            label = "v = ${fmt(lastResolved.finalVelocity)} m/s"
        )

        val minT = points.minOf { it.time }
        val maxT = points.maxOf { it.time }.let { if (it <= minT + epsilon) minT + 1.0 else it }
        val rawMinV = points.minOf { it.value }
        val rawMaxV = points.maxOf { it.value }
        val (minV, maxV) = ensureNonZeroSpan(rawMinV, rawMaxV)

        return GraphDataset(
            type = GraphType.VELOCITY_TIME,
            points = points,
            minTime = minT,
            maxTime = maxT,
            minValue = minV,
            maxValue = maxV,
            annotations = annotations
        )
    }

    private fun ensureNonZeroSpan(minVal: Double, maxVal: Double): Pair<Double, Double> {
        return if (abs(maxVal - minVal) <= epsilon) {
            (minVal - 1.0) to (maxVal + 1.0)
        } else {
            minVal to maxVal
        }
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", cleanZero(value))
}