package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.EncounterEvent
import com.kinematics.linearmotion.domain.model.ParticleInitialConfig
import com.kinematics.linearmotion.domain.model.SolutionStep
import com.kinematics.linearmotion.domain.model.TwoParticleScenario
import com.kinematics.linearmotion.domain.model.TwoParticleSolution
import com.kinematics.linearmotion.domain.model.ValidationResult
import com.kinematics.linearmotion.domain.validation.InputConstraintValidator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

sealed interface TwoParticleSolveOutcome {
    data class Success(val solution: TwoParticleSolution) : TwoParticleSolveOutcome
    data class Failure(val error: ValidationResult.Invalid) : TwoParticleSolveOutcome
}

class TwoParticleEncounterSolver(
    private val constraintValidator: InputConstraintValidator = InputConstraintValidator(),
    private val epsilon: Double = 1e-9
) {
    fun solve(scenario: TwoParticleScenario): TwoParticleSolveOutcome {
        val validation = constraintValidator.validateTwoParticleScenario(scenario)
        if (validation is ValidationResult.Invalid) {
            return TwoParticleSolveOutcome.Failure(validation)
        }

        val a = scenario.particleA
        val b = scenario.particleB
        val activeStart = max(a.startTime, b.startTime)

        val quadA = 0.5 * (a.acceleration - b.acceleration)
        val linB = (a.initialVelocity - a.acceleration * a.startTime) -
            (b.initialVelocity - b.acceleration * b.startTime)
        val constC = constantTerm(a) - constantTerm(b)

        val steps = mutableListOf(
            SolutionStep(
                stepNumber = 1,
                title = "Form Relative Position Equation",
                formula = "x_A(t) - x_B(t) = A·t² + B·t + C = 0  (for t ≥ ${fmt(activeStart)} s)",
                substitution = "${fmt(quadA)}t² + (${fmt(linB)})t + (${fmt(constC)}) = 0",
                result = "Solving on active domain t ≥ ${fmt(activeStart)} s"
            )
        )

        val encounterTimes = solveQuadraticOnDomain(quadA, linB, constC, activeStart)
        val encounters = encounterTimes.map { t ->
            val pos = positionAt(a, t)
            val vA = velocityAt(a, t)
            val vB = velocityAt(b, t)
            EncounterEvent(
                time = cleanZero(t),
                position = cleanZero(pos),
                particleAVelocity = cleanZero(vA),
                particleBVelocity = cleanZero(vB),
                relativeVelocity = cleanZero(vA - vB)
            )
        }

        if (encounters.isNotEmpty()) {
            encounters.forEachIndexed { idx, event ->
                steps += SolutionStep(
                    stepNumber = steps.size + 1,
                    title = if (encounters.size == 1) "Meeting Point" else "Meeting Point #${idx + 1}",
                    formula = "x_A(t) = x_B(t),  v_rel = v_A(t) - v_B(t)",
                    substitution = "t = ${fmt(event.time)} s ⇒ x = ${fmt(event.position)} m",
                    result = "v_A = ${fmt(event.particleAVelocity)} m/s, v_B = ${fmt(event.particleBVelocity)} m/s (v_rel = ${fmt(event.relativeVelocity)} m/s)"
                )
            }

            return TwoParticleSolveOutcome.Success(
                TwoParticleSolution(
                    scenario = scenario,
                    encounters = encounters,
                    closestApproachTime = encounters.first().time,
                    closestApproachDistance = 0.0,
                    steps = steps
                )
            )
        }

        val candidateTimes = mutableListOf(activeStart)
        if (abs(quadA) > epsilon) {
            val tVertex = -linB / (2.0 * quadA)
            if (tVertex > activeStart + epsilon) {
                candidateTimes.add(tVertex)
            }
        }

        var bestTime = activeStart
        var minSeparation = abs(positionAt(a, activeStart) - positionAt(b, activeStart))
        for (tCandidate in candidateTimes) {
            val sep = abs(positionAt(a, tCandidate) - positionAt(b, tCandidate))
            if (sep < minSeparation) {
                minSeparation = sep
                bestTime = tCandidate
            }
        }

        steps += SolutionStep(
            stepNumber = steps.size + 1,
            title = "Closest Approach Analysis",
            formula = "d(t) = |x_A(t) - x_B(t)| minimized for t ≥ ${fmt(activeStart)} s",
            substitution = "Evaluated at t = ${fmt(bestTime)} s",
            result = "No collision; minimum separation = ${fmt(minSeparation)} m at t = ${fmt(bestTime)} s"
        )

        return TwoParticleSolveOutcome.Success(
            TwoParticleSolution(
                scenario = scenario,
                encounters = emptyList(),
                closestApproachTime = cleanZero(bestTime),
                closestApproachDistance = cleanZero(minSeparation),
                steps = steps
            )
        )
    }

    private fun constantTerm(p: ParticleInitialConfig): Double =
        p.initialPosition - p.initialVelocity * p.startTime + 0.5 * p.acceleration * p.startTime * p.startTime

    private fun positionAt(p: ParticleInitialConfig, t: Double): Double {
        val dt = t - p.startTime
        return p.initialPosition + p.initialVelocity * dt + 0.5 * p.acceleration * dt * dt
    }

    private fun velocityAt(p: ParticleInitialConfig, t: Double): Double =
        p.initialVelocity + p.acceleration * (t - p.startTime)

    private fun solveQuadraticOnDomain(
        a: Double,
        b: Double,
        c: Double,
        minTime: Double
    ): List<Double> {
        if (abs(a) <= epsilon) {
            if (abs(b) <= epsilon) {
                return if (abs(c) <= epsilon) listOf(minTime) else emptyList()
            }
            val t = -c / b
            return if (t >= minTime - epsilon) listOf(max(minTime, t)) else emptyList()
        }

        val disc = b * b - 4.0 * a * c
        if (disc < -epsilon) return emptyList()
        if (abs(disc) <= epsilon) {
            val t0 = -b / (2.0 * a)
            return if (t0 >= minTime - epsilon) listOf(max(minTime, t0)) else emptyList()
        }

        val sqrtDisc = sqrt(disc)
        val roots = listOf(
            (-b - sqrtDisc) / (2.0 * a),
            (-b + sqrtDisc) / (2.0 * a)
        )
        val valid = mutableListOf<Double>()
        for (r in roots) {
            if (r >= minTime - epsilon) {
                val clamped = max(minTime, cleanZero(r))
                if (valid.none { abs(it - clamped) <= epsilon }) {
                    valid.add(clamped)
                }
            }
        }
        return valid.sorted()
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", cleanZero(value))
}