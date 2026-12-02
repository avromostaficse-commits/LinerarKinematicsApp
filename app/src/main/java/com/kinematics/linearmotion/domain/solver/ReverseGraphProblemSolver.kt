package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.SolutionStep
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatSolution
import com.kinematics.linearmotion.domain.model.SuvatVariable
import com.kinematics.linearmotion.domain.model.ValidationResult
import java.util.Locale
import kotlin.math.abs

data class GraphGeometrySolution(
    val derivedValue: Double,
    val derivedQuantityLabel: String,
    val unitSymbol: String,
    val totalDistanceIfApplicable: Double? = null,
    val steps: List<SolutionStep>
)

sealed interface ReverseGraphSolveOutcome {
    data class Success(val result: GraphGeometrySolution) : ReverseGraphSolveOutcome
    data class Failure(val error: ValidationResult.Invalid) : ReverseGraphSolveOutcome
}

class ReverseGraphProblemSolver(
    private val singleStageSolver: SingleStageSuvatSolver = SingleStageSuvatSolver(),
    private val epsilon: Double = 1e-9
) {
    /**
     * Derives instantaneous or average velocity from the slope (gradient) of an s-t graph: v = Δs / Δt.
     */
    fun solveVelocityFromDisplacementSlope(
        deltaDisplacement: Double,
        deltaTime: Double
    ): ReverseGraphSolveOutcome {
        if (!deltaDisplacement.isFinite() || !deltaTime.isFinite() || deltaTime <= epsilon) {
            return ReverseGraphSolveOutcome.Failure(
                ValidationResult.Invalid(
                    message = "Time interval Δt on the s-t graph must be positive.",
                    targetVariable = SuvatVariable.TIME
                )
            )
        }
        val velocity = cleanZero(deltaDisplacement / deltaTime)
        val steps = listOf(
            SolutionStep(
                stepNumber = 1,
                title = "Gradient of Displacement-Time (s-t) Graph",
                formula = "v = Δs / Δt",
                substitution = "v = ${fmt(deltaDisplacement)} / ${fmt(deltaTime)}",
                result = "v = ${fmt(velocity)} m/s"
            )
        )
        return ReverseGraphSolveOutcome.Success(
            GraphGeometrySolution(
                derivedValue = velocity,
                derivedQuantityLabel = "Velocity (v)",
                unitSymbol = "m/s",
                steps = steps
            )
        )
    }

    /**
     * Derives acceleration from the slope (gradient) of a v-t graph: a = Δv / Δt.
     */
    fun solveAccelerationFromVelocitySlope(
        deltaVelocity: Double,
        deltaTime: Double
    ): ReverseGraphSolveOutcome {
        if (!deltaVelocity.isFinite() || !deltaTime.isFinite() || deltaTime <= epsilon) {
            return ReverseGraphSolveOutcome.Failure(
                ValidationResult.Invalid(
                    message = "Time interval Δt on the v-t graph must be positive.",
                    targetVariable = SuvatVariable.TIME
                )
            )
        }
        val acceleration = cleanZero(deltaVelocity / deltaTime)
        val steps = listOf(
            SolutionStep(
                stepNumber = 1,
                title = "Gradient of Velocity-Time (v-t) Graph",
                formula = "a = Δv / Δt",
                substitution = "a = ${fmt(deltaVelocity)} / ${fmt(deltaTime)}",
                result = "a = ${fmt(acceleration)} m/s²"
            )
        )
        return ReverseGraphSolveOutcome.Success(
            GraphGeometrySolution(
                derivedValue = acceleration,
                derivedQuantityLabel = "Acceleration (a)",
                unitSymbol = "m/s²",
                steps = steps
            )
        )
    }

    /**
     * Derives net displacement (signed area) and total distance (unsigned area) from a v-t graph.
     */
    fun solveDisplacementFromVelocityGraphArea(
        positiveAreaAboveAxis: Double,
        negativeAreaMagnitudeBelowAxis: Double = 0.0
    ): ReverseGraphSolveOutcome {
        if (!positiveAreaAboveAxis.isFinite() || !negativeAreaMagnitudeBelowAxis.isFinite() ||
            positiveAreaAboveAxis < -epsilon || negativeAreaMagnitudeBelowAxis < -epsilon
        ) {
            return ReverseGraphSolveOutcome.Failure(
                ValidationResult.Invalid("Area magnitudes on the v-t graph must be non-negative.")
            )
        }
        val netDisplacement = cleanZero(positiveAreaAboveAxis - negativeAreaMagnitudeBelowAxis)
        val totalDistance = cleanZero(positiveAreaAboveAxis + negativeAreaMagnitudeBelowAxis)
        val steps = listOf(
            SolutionStep(
                stepNumber = 1,
                title = "Signed & Unsigned Area Under v-t Graph",
                formula = "s = A_above - A_below,  d = A_above + A_below",
                substitution = "s = ${fmt(positiveAreaAboveAxis)} - ${fmt(negativeAreaMagnitudeBelowAxis)},  d = ${fmt(positiveAreaAboveAxis)} + ${fmt(negativeAreaMagnitudeBelowAxis)}",
                result = "Net displacement s = ${fmt(netDisplacement)} m, Total distance d = ${fmt(totalDistance)} m"
            )
        )
        return ReverseGraphSolveOutcome.Success(
            GraphGeometrySolution(
                derivedValue = netDisplacement,
                derivedQuantityLabel = "Net Displacement (s)",
                unitSymbol = "m",
                totalDistanceIfApplicable = totalDistance,
                steps = steps
            )
        )
    }

    /**
     * Derives final velocity from initial velocity plus the signed area under an a-t graph: v = u + ∫a dt.
     */
    fun solveFinalVelocityFromAccelerationGraphArea(
        initialVelocity: Double,
        signedAccelerationArea: Double
    ): ReverseGraphSolveOutcome {
        if (!initialVelocity.isFinite() || !signedAccelerationArea.isFinite()) {
            return ReverseGraphSolveOutcome.Failure(
                ValidationResult.Invalid("Initial velocity and a-t graph area must be finite numbers.")
            )
        }
        val finalVelocity = cleanZero(initialVelocity + signedAccelerationArea)
        val steps = listOf(
            SolutionStep(
                stepNumber = 1,
                title = "Area Under Acceleration-Time (a-t) Graph",
                formula = "Δv = Area(a-t)  ⇒  v = u + Δv",
                substitution = "v = ${fmt(initialVelocity)} + (${fmt(signedAccelerationArea)})",
                result = "v = ${fmt(finalVelocity)} m/s"
            )
        )
        return ReverseGraphSolveOutcome.Success(
            GraphGeometrySolution(
                derivedValue = finalVelocity,
                derivedQuantityLabel = "Final Velocity (v)",
                unitSymbol = "m/s",
                steps = steps
            )
        )
    }

    /**
     * Converts a single linear v-t trapezoid segment (u, v, Δt) into a full SuvatSolution.
     */
    fun solveLinearSegmentFromVelocityGraph(
        initialVelocity: Double,
        finalVelocity: Double,
        duration: Double
    ): SuvatSolveOutcome {
        return singleStageSolver.solve(
            SuvatInput(
                initialVelocity = initialVelocity,
                finalVelocity = finalVelocity,
                time = duration
            )
        )
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", cleanZero(value))
}