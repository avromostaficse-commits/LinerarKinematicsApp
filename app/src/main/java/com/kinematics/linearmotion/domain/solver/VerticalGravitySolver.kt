package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.SolutionStep
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatSolution
import com.kinematics.linearmotion.domain.model.SuvatVariable
import com.kinematics.linearmotion.domain.model.ValidationResult
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class VerticalMotionInput(
    val initialHeight: Double = 0.0,
    val targetHeight: Double? = null,
    val initialVelocity: Double? = null,
    val finalVelocity: Double? = null,
    val time: Double? = null,
    val gravity: Double = 9.80665,
    val upwardPositive: Boolean = true
)

data class VerticalGravitySolution(
    val suvatSolution: SuvatSolution,
    val initialHeight: Double,
    val finalHeight: Double,
    val maxHeight: Double,
    val timeToApex: Double?,
    val impactVelocity: Double?,
    val totalFlightTimeToGround: Double?
)

sealed interface VerticalSolveOutcome {
    data class Success(val solution: VerticalGravitySolution) : VerticalSolveOutcome
    data class Failure(val error: ValidationResult.Invalid) : VerticalSolveOutcome
}

class VerticalGravitySolver(
    private val singleStageSolver: SingleStageSuvatSolver = SingleStageSuvatSolver(),
    private val quadraticTimeResolver: QuadraticTimeResolver = QuadraticTimeResolver(),
    private val epsilon: Double = 1e-9
) {
    fun solve(input: VerticalMotionInput): VerticalSolveOutcome {
        if (!input.gravity.isFinite() || input.gravity <= epsilon) {
            return VerticalSolveOutcome.Failure(
                ValidationResult.Invalid(
                    message = "Gravitational acceleration magnitude (g) must be positive.",
                    targetVariable = SuvatVariable.ACCELERATION
                )
            )
        }
        if (!input.initialHeight.isFinite()) {
            return VerticalSolveOutcome.Failure(
                ValidationResult.Invalid(
                    message = "Initial height must be a finite number.",
                    targetVariable = SuvatVariable.DISPLACEMENT
                )
            )
        }
        if (input.targetHeight != null && !input.targetHeight.isFinite()) {
            return VerticalSolveOutcome.Failure(
                ValidationResult.Invalid(
                    message = "Target height must be a finite number.",
                    targetVariable = SuvatVariable.DISPLACEMENT
                )
            )
        }

        val signedAcceleration = if (input.upwardPositive) -input.gravity else input.gravity
        val displacement = input.targetHeight?.let { it - input.initialHeight }

        val suvatInput = SuvatInput(
            displacement = displacement,
            initialVelocity = input.initialVelocity,
            finalVelocity = input.finalVelocity,
            acceleration = signedAcceleration,
            time = input.time
        )

        val baseOutcome = singleStageSolver.solve(suvatInput)
        if (baseOutcome is SuvatSolveOutcome.Failure) {
            return VerticalSolveOutcome.Failure(baseOutcome.error)
        }

        val baseSolution = (baseOutcome as SuvatSolveOutcome.Success).solution
        val resolved = baseSolution.resolved
        val finalHeight = input.initialHeight + resolved.displacement

        // Apex calculation (only occurs when moving upward against gravity)
        val movesUpwardInitially = if (input.upwardPositive) {
            resolved.initialVelocity > epsilon
        } else {
            resolved.initialVelocity < -epsilon
        }

        val timeToApex: Double?
        val maxHeight: Double
        if (movesUpwardInitially) {
            val tApex = abs(resolved.initialVelocity) / input.gravity
            val rise = (resolved.initialVelocity * resolved.initialVelocity) / (2.0 * input.gravity)
            timeToApex = tApex
            maxHeight = input.initialHeight + rise
        } else {
            timeToApex = null
            maxHeight = max(input.initialHeight, finalHeight)
        }

        // Ground impact (y = 0 => displacement from initialHeight is -initialHeight)
        val groundDisplacement = -input.initialHeight
        val groundRoots = quadraticTimeResolver.resolveNonNegativeTimes(
            displacement = groundDisplacement,
            initialVelocity = resolved.initialVelocity,
            acceleration = signedAcceleration
        )
        val flightTime = groundRoots.lastOrNull { it > epsilon }
            ?: if (abs(input.initialHeight) <= epsilon) 0.0 else null
        val impactVel = flightTime?.let { resolved.initialVelocity + signedAcceleration * it }

        val extraSteps = baseSolution.steps.toMutableList()
        if (timeToApex != null) {
            extraSteps += SolutionStep(
                stepNumber = extraSteps.size + 1,
                title = "Maximum Height (Apex)",
                formula = "t_apex = |u| / g,  y_max = y₀ + u² / (2g)",
                substitution = "t_apex = ${fmt(timeToApex)} s, y_max = ${fmt(input.initialHeight)} + (${fmt(resolved.initialVelocity)})² / (2 × ${fmt(input.gravity)})",
                result = "y_max = ${fmt(maxHeight)} m at t = ${fmt(timeToApex)} s"
            )
        }

        val enrichedSuvat = baseSolution.copy(steps = extraSteps)

        return VerticalSolveOutcome.Success(
            VerticalGravitySolution(
                suvatSolution = enrichedSuvat,
                initialHeight = input.initialHeight,
                finalHeight = finalHeight,
                maxHeight = maxHeight,
                timeToApex = timeToApex,
                impactVelocity = impactVel,
                totalFlightTimeToGround = flightTime
            )
        )
    }

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", if (abs(value) <= epsilon) 0.0 else value)
}