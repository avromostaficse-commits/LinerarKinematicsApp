package com.kinematics.linearmotion.domain.graph

import com.kinematics.linearmotion.domain.model.GraphAnnotation
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphPoint
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.model.MultiStageJourneySolution
import com.kinematics.linearmotion.domain.model.ResolvedMotionStage
import com.kinematics.linearmotion.domain.model.StageMotionType
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatSolution
import java.util.Locale
import kotlin.math.abs

class DisplacementTimeGenerator(
    private val epsilon: Double = 1e-9
) {
    fun generate(
        solution: SuvatSolution,
        initialDisplacement: Double = 0.0,
        samplesPerStage: Int = 60
    ): GraphDataset {
        val singleStage = ResolvedMotionStage(
            stage = com.kinematics.linearmotion.domain.model.MotionStage(
                id = 1,
                label = "Stage 1",
                motionType = StageMotionType.CONSTANT_ACCELERATION,
                input = SuvatInput()
            ),
            startTime = 0.0,
            endTime = solution.resolved.time,
            startDisplacement = initialDisplacement,
            endDisplacement = initialDisplacement + solution.resolved.displacement,
            solution = solution
        )
        return buildDataset(listOf(singleStage), samplesPerStage)
    }

    fun generate(
        journeySolution: MultiStageJourneySolution,
        samplesPerStage: Int = 40
    ): GraphDataset {
        return buildDataset(journeySolution.resolvedStages, samplesPerStage)
    }

    private fun buildDataset(
        stages: List<ResolvedMotionStage>,
        samplesPerStage: Int
    ): GraphDataset {
        if (stages.isEmpty()) {
            return GraphDataset(
                type = GraphType.DISPLACEMENT_TIME,
                points = listOf(GraphPoint(0.0, 0.0)),
                minTime = 0.0,
                maxTime = 1.0,
                minValue = -1.0,
                maxValue = 1.0
            )
        }

        val points = mutableListOf<GraphPoint>()
        val annotations = mutableListOf<GraphAnnotation>()

        val first = stages.first()
        annotations += GraphAnnotation.KeyPoint(
            time = first.startTime,
            value = first.startDisplacement,
            label = "Start (${fmt(first.startDisplacement)} m)"
        )

        stages.forEachIndexed { stageIdx, resolvedStage ->
            val r = resolvedStage.solution.resolved
            val duration = resolvedStage.duration
            val reversal = resolvedStage.solution.directionReversal

            if (duration <= epsilon) {
                points += GraphPoint(resolvedStage.startTime, resolvedStage.startDisplacement, stageIdx)
            } else {
                val count = samplesPerStage.coerceAtLeast(10)
                val timeSamples = sortedSetOf<Double>()
                for (i in 0..count) {
                    timeSamples += (duration * i) / count
                }
                if (reversal != null && reversal.reversalTime > epsilon && reversal.reversalTime < duration - epsilon) {
                    timeSamples += reversal.reversalTime
                }

                for (dt in timeSamples) {
                    val s = resolvedStage.startDisplacement + r.initialVelocity * dt + 0.5 * r.acceleration * dt * dt
                    points += GraphPoint(
                        time = resolvedStage.startTime + dt,
                        value = cleanZero(s),
                        stageIndex = stageIdx
                    )
                }

                if (reversal != null) {
                    val revGlobalT = resolvedStage.startTime + reversal.reversalTime
                    val revGlobalS = cleanZero(resolvedStage.startDisplacement + reversal.displacementAtReversal)
                    annotations += GraphAnnotation.KeyPoint(
                        time = revGlobalT,
                        value = revGlobalS,
                        label = "Turning point (${fmt(revGlobalS)} m @ ${fmt(revGlobalT)} s)"
                    )
                }
            }
        }

        val last = stages.last()
        annotations += GraphAnnotation.KeyPoint(
            time = last.endTime,
            value = last.endDisplacement,
            label = "End (${fmt(last.endDisplacement)} m)"
        )

        val minT = points.minOf { it.time }
        val maxT = points.maxOf { it.time }.let { if (it <= minT + epsilon) minT + 1.0 else it }
        val rawMinV = points.minOf { it.value }
        val rawMaxV = points.maxOf { it.value }
        val (minV, maxV) = ensureNonZeroSpan(rawMinV, rawMaxV)

        return GraphDataset(
            type = GraphType.DISPLACEMENT_TIME,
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