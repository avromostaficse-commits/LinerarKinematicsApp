package com.kinematics.linearmotion.domain.usecase

import com.kinematics.linearmotion.domain.model.GraphAnnotation
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphPoint
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.model.ParticleInitialConfig
import com.kinematics.linearmotion.domain.model.TwoParticleScenario
import com.kinematics.linearmotion.domain.model.TwoParticleSolution
import com.kinematics.linearmotion.domain.model.ValidationResult
import com.kinematics.linearmotion.domain.solver.TwoParticleEncounterSolver
import com.kinematics.linearmotion.domain.solver.TwoParticleSolveOutcome
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class TwoParticleResult(
    val solution: TwoParticleSolution,
    val particleAPositionGraph: GraphDataset,
    val particleBPositionGraph: GraphDataset
)

sealed interface TwoParticleUseCaseResult {
    data class Success(val result: TwoParticleResult) : TwoParticleUseCaseResult
    data class Error(val validationError: ValidationResult.Invalid) : TwoParticleUseCaseResult
}

class SolveTwoParticleUseCase(
    private val solver: TwoParticleEncounterSolver = TwoParticleEncounterSolver()
) {
    operator fun invoke(
        scenario: TwoParticleScenario,
        previewHorizonSeconds: Double? = null,
        samples: Int = 80
    ): TwoParticleUseCaseResult {
        return when (val outcome = solver.solve(scenario)) {
            is TwoParticleSolveOutcome.Failure -> TwoParticleUseCaseResult.Error(outcome.error)
            is TwoParticleSolveOutcome.Success -> {
                val sol = outcome.solution
                val latestEventTime = listOfNotNull(
                    sol.encounters.maxOfOrNull { it.time },
                    sol.closestApproachTime,
                    scenario.particleA.startTime,
                    scenario.particleB.startTime
                ).maxOrNull() ?: 0.0

                val endTime = previewHorizonSeconds
                    ?: max(10.0, latestEventTime * 1.25 + 1.0)

                val encounterAnnotations = sol.encounters.mapIndexed { idx, ev ->
                    GraphAnnotation.KeyPoint(
                        time = ev.time,
                        value = ev.position,
                        label = "Meet #${idx + 1} (${fmt(ev.position)} m @ ${fmt(ev.time)} s)"
                    )
                }

                val graphA = samplePositionCurve(scenario.particleA, endTime, samples, encounterAnnotations)
                val graphB = samplePositionCurve(scenario.particleB, endTime, samples, emptyList())

                TwoParticleUseCaseResult.Success(
                    TwoParticleResult(
                        solution = sol,
                        particleAPositionGraph = graphA,
                        particleBPositionGraph = graphB
                    )
                )
            }
        }
    }

    private fun samplePositionCurve(
        particle: ParticleInitialConfig,
        endTime: Double,
        samples: Int,
        annotations: List<GraphAnnotation>
    ): GraphDataset {
        val count = samples.coerceAtLeast(16)
        val points = (0..count).map { i ->
            val t = (endTime * i) / count
            val pos = if (t <= particle.startTime) {
                particle.initialPosition
            } else {
                val dt = t - particle.startTime
                particle.initialPosition + particle.initialVelocity * dt + 0.5 * particle.acceleration * dt * dt
            }
            GraphPoint(time = t, value = pos)
        }

        val minV = points.minOf { it.value }
        val maxV = points.maxOf { it.value }
        val (safeMinV, safeMaxV) = if (abs(maxV - minV) <= 1e-9) {
            (minV - 1.0) to (maxV + 1.0)
        } else {
            minV to maxV
        }

        return GraphDataset(
            type = GraphType.DISPLACEMENT_TIME,
            points = points,
            minTime = 0.0,
            maxTime = endTime,
            minValue = safeMinV,
            maxValue = safeMaxV,
            annotations = annotations
        )
    }

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", if (abs(value) <= 1e-9) 0.0 else value)
}