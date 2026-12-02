package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.ResolvedSuvatValues
import com.kinematics.linearmotion.domain.model.SolutionStep
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatSolution
import com.kinematics.linearmotion.domain.model.SuvatVariable
import com.kinematics.linearmotion.domain.model.ValidationResult
import com.kinematics.linearmotion.domain.validation.InputConstraintValidator
import com.kinematics.linearmotion.domain.validation.PhysicalFeasibilityChecker
import java.util.Locale
import kotlin.math.abs

sealed interface SuvatSolveOutcome {
    data class Success(val solution: SuvatSolution) : SuvatSolveOutcome
    data class Failure(val error: ValidationResult.Invalid) : SuvatSolveOutcome
}

class SingleStageSuvatSolver(
    private val constraintValidator: InputConstraintValidator = InputConstraintValidator(),
    private val feasibilityChecker: PhysicalFeasibilityChecker = PhysicalFeasibilityChecker(),
    private val quadraticTimeResolver: QuadraticTimeResolver = QuadraticTimeResolver(),
    private val reversalAnalyzer: DirectionReversalAnalyzer = DirectionReversalAnalyzer(),
    private val epsilon: Double = 1e-9
) {
    fun solve(
        input: SuvatInput,
        allowOverdetermined: Boolean = false
    ): SuvatSolveOutcome {
        val constraintResult = constraintValidator.validateSuvatInput(input, allowOverdetermined)
        if (constraintResult is ValidationResult.Invalid) {
            return SuvatSolveOutcome.Failure(constraintResult)
        }

        val feasibilityResult = feasibilityChecker.checkSuvatFeasibility(input)
        if (feasibilityResult is ValidationResult.Invalid) {
            return SuvatSolveOutcome.Failure(feasibilityResult)
        }

        val normalizedInput = if (input.knownCount > 3) {
            reduceToThreeKnowns(input)
        } else {
            input
        }

        return solveThreeKnowns(normalizedInput, input)
    }

    private fun reduceToThreeKnowns(input: SuvatInput): SuvatInput {
        val priority = listOf(
            SuvatVariable.INITIAL_VELOCITY,
            SuvatVariable.ACCELERATION,
            SuvatVariable.TIME,
            SuvatVariable.DISPLACEMENT,
            SuvatVariable.FINAL_VELOCITY
        )
        val chosen = priority.filter { it in input.knownVariables }.take(3).toSet()
        return SuvatInput(
            displacement = if (SuvatVariable.DISPLACEMENT in chosen) input.displacement else null,
            initialVelocity = if (SuvatVariable.INITIAL_VELOCITY in chosen) input.initialVelocity else null,
            finalVelocity = if (SuvatVariable.FINAL_VELOCITY in chosen) input.finalVelocity else null,
            acceleration = if (SuvatVariable.ACCELERATION in chosen) input.acceleration else null,
            time = if (SuvatVariable.TIME in chosen) input.time else null
        )
    }

    private fun solveThreeKnowns(
        threeInput: SuvatInput,
        originalInput: SuvatInput
    ): SuvatSolveOutcome {
        val unknowns = threeInput.unknownVariables
        val steps = mutableListOf<SolutionStep>()
        var alternateValues: ResolvedSuvatValues? = null

        val primaryValues: ResolvedSuvatValues = when (unknowns) {
            // 1. Known: {s, u, v} -> Solve for t, a
            setOf(SuvatVariable.ACCELERATION, SuvatVariable.TIME) -> {
                val s = threeInput.displacement!!
                val u = threeInput.initialVelocity!!
                val v = threeInput.finalVelocity!!
                val sumVel = u + v
                if (abs(sumVel) <= epsilon) {
                    return SuvatSolveOutcome.Failure(
                        ValidationResult.Invalid(
                            message = "Time (t) and acceleration (a) are indeterminate when u = -v and s = 0.",
                            targetVariable = SuvatVariable.TIME
                        )
                    )
                }
                val t = (2.0 * s) / sumVel
                if (t < -epsilon) {
                    return SuvatSolveOutcome.Failure(
                        ValidationResult.Invalid(
                            message = "Given s, u, and v require negative time (t = ${fmt(t)} s).",
                            targetVariable = SuvatVariable.DISPLACEMENT
                        )
                    )
                }
                val cleanT = cleanZero(t)
                val a = if (cleanT > epsilon) (v - u) / cleanT else 0.0
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Time (t)",
                    formula = "s = ½(u + v)t  ⇒  t = 2s / (u + v)",
                    substitution = "t = 2(${fmt(s)}) / (${fmt(u)} + ${fmt(v)})",
                    result = "t = ${fmt(cleanT)} s"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Acceleration (a)",
                    formula = "v = u + at  ⇒  a = (v - u) / t",
                    substitution = if (cleanT > epsilon) "a = (${fmt(v)} - ${fmt(u)}) / ${fmt(cleanT)}" else "t = 0 ⇒ a = 0",
                    result = "a = ${fmt(a)} m/s²"
                )
                ResolvedSuvatValues(s, u, v, cleanZero(a), cleanT)
            }

            // 2. Known: {s, u, a} -> Solve for t, v (quadratic)
            setOf(SuvatVariable.FINAL_VELOCITY, SuvatVariable.TIME) -> {
                val s = threeInput.displacement!!
                val u = threeInput.initialVelocity!!
                val a = threeInput.acceleration!!
                val roots = quadraticTimeResolver.resolveNonNegativeTimes(s, u, a)
                if (roots.isEmpty()) {
                    return SuvatSolveOutcome.Failure(
                        ValidationResult.Invalid(
                            message = "No non-negative time t satisfies s = ut + ½at² for these inputs.",
                            targetVariable = SuvatVariable.DISPLACEMENT
                        )
                    )
                }
                val orderedRoots = prioritizeNonTrivialRootIfReturnToOrigin(s, roots)
                val tPrimary = orderedRoots.first()
                val vPrimary = cleanZero(u + a * tPrimary)

                if (orderedRoots.size > 1) {
                    val tAlt = orderedRoots[1]
                    val vAlt = cleanZero(u + a * tAlt)
                    alternateValues = ResolvedSuvatValues(s, u, vAlt, a, tAlt)
                }

                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Time (t)",
                    formula = "s = ut + ½at²  ⇒  ½at² + ut - s = 0",
                    substitution = "0.5(${fmt(a)})t² + (${fmt(u)})t - (${fmt(s)}) = 0",
                    result = if (alternateValues != null) {
                        "t = ${fmt(tPrimary)} s (alternate: t = ${fmt(alternateValues.time)} s)"
                    } else {
                        "t = ${fmt(tPrimary)} s"
                    }
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Final Velocity (v)",
                    formula = "v = u + at",
                    substitution = "v = ${fmt(u)} + (${fmt(a)})(${fmt(tPrimary)})",
                    result = "v = ${fmt(vPrimary)} m/s"
                )
                ResolvedSuvatValues(s, u, vPrimary, a, tPrimary)
            }

            // 3. Known: {s, u, t} -> Solve for a, v
            setOf(SuvatVariable.FINAL_VELOCITY, SuvatVariable.ACCELERATION) -> {
                val s = threeInput.displacement!!
                val u = threeInput.initialVelocity!!
                val t = threeInput.time!!
                val a = if (t > epsilon) cleanZero((2.0 * (s - u * t)) / (t * t)) else 0.0
                val v = cleanZero(u + a * t)
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Acceleration (a)",
                    formula = "s = ut + ½at²  ⇒  a = 2(s - ut) / t²",
                    substitution = if (t > epsilon) "a = 2(${fmt(s)} - (${fmt(u)})(${fmt(t)})) / (${fmt(t)})²" else "t = 0 ⇒ a = 0",
                    result = "a = ${fmt(a)} m/s²"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Final Velocity (v)",
                    formula = "v = u + at",
                    substitution = "v = ${fmt(u)} + (${fmt(a)})(${fmt(t)})",
                    result = "v = ${fmt(v)} m/s"
                )
                ResolvedSuvatValues(s, u, v, a, t)
            }

            // 4. Known: {s, v, a} -> Solve for t, u (quadratic in t: 0.5*a*t^2 - v*t + s = 0)
            setOf(SuvatVariable.INITIAL_VELOCITY, SuvatVariable.TIME) -> {
                val s = threeInput.displacement!!
                val v = threeInput.finalVelocity!!
                val a = threeInput.acceleration!!
                val roots = quadraticTimeResolver.resolveNonNegativeTimes(-s, -v, a)
                if (roots.isEmpty()) {
                    return SuvatSolveOutcome.Failure(
                        ValidationResult.Invalid(
                            message = "No non-negative time t satisfies s = vt - ½at² for these inputs.",
                            targetVariable = SuvatVariable.DISPLACEMENT
                        )
                    )
                }
                val orderedRoots = prioritizeNonTrivialRootIfReturnToOrigin(s, roots)
                val tPrimary = orderedRoots.first()
                val uPrimary = cleanZero(v - a * tPrimary)

                if (orderedRoots.size > 1) {
                    val tAlt = orderedRoots[1]
                    val uAlt = cleanZero(v - a * tAlt)
                    alternateValues = ResolvedSuvatValues(s, uAlt, v, a, tAlt)
                }

                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Time (t)",
                    formula = "s = vt - ½at²  ⇒  ½at² - vt + s = 0",
                    substitution = "0.5(${fmt(a)})t² - (${fmt(v)})t + (${fmt(s)}) = 0",
                    result = if (alternateValues != null) {
                        "t = ${fmt(tPrimary)} s (alternate: t = ${fmt(alternateValues.time)} s)"
                    } else {
                        "t = ${fmt(tPrimary)} s"
                    }
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Initial Velocity (u)",
                    formula = "u = v - at",
                    substitution = "u = ${fmt(v)} - (${fmt(a)})(${fmt(tPrimary)})",
                    result = "u = ${fmt(uPrimary)} m/s"
                )
                ResolvedSuvatValues(s, uPrimary, v, a, tPrimary)
            }

            // 5. Known: {s, v, t} -> Solve for u, a
            setOf(SuvatVariable.INITIAL_VELOCITY, SuvatVariable.ACCELERATION) -> {
                val s = threeInput.displacement!!
                val v = threeInput.finalVelocity!!
                val t = threeInput.time!!
                val u = if (t > epsilon) cleanZero((2.0 * s) / t - v) else v
                val a = if (t > epsilon) cleanZero((v - u) / t) else 0.0
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Initial Velocity (u)",
                    formula = "s = ½(u + v)t  ⇒  u = (2s / t) - v",
                    substitution = if (t > epsilon) "u = (2(${fmt(s)}) / ${fmt(t)}) - ${fmt(v)}" else "t = 0 ⇒ u = v",
                    result = "u = ${fmt(u)} m/s"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Acceleration (a)",
                    formula = "a = (v - u) / t",
                    substitution = if (t > epsilon) "a = (${fmt(v)} - ${fmt(u)}) / ${fmt(t)}" else "t = 0 ⇒ a = 0",
                    result = "a = ${fmt(a)} m/s²"
                )
                ResolvedSuvatValues(s, u, v, a, t)
            }

            // 6. Known: {s, a, t} -> Solve for u, v
            setOf(SuvatVariable.INITIAL_VELOCITY, SuvatVariable.FINAL_VELOCITY) -> {
                val s = threeInput.displacement!!
                val a = threeInput.acceleration!!
                val t = threeInput.time!!
                if (t <= epsilon) {
                    return SuvatSolveOutcome.Failure(
                        ValidationResult.Invalid(
                            message = "Cannot uniquely determine u and v when time interval t = 0.",
                            targetVariable = SuvatVariable.TIME
                        )
                    )
                }
                val u = cleanZero((s - 0.5 * a * t * t) / t)
                val v = cleanZero(u + a * t)
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Initial Velocity (u)",
                    formula = "s = ut + ½at²  ⇒  u = (s - ½at²) / t",
                    substitution = "u = (${fmt(s)} - 0.5(${fmt(a)})(${fmt(t)})²) / ${fmt(t)}",
                    result = "u = ${fmt(u)} m/s"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Final Velocity (v)",
                    formula = "v = u + at",
                    substitution = "v = ${fmt(u)} + (${fmt(a)})(${fmt(t)})",
                    result = "v = ${fmt(v)} m/s"
                )
                ResolvedSuvatValues(s, u, v, a, t)
            }

            // 7. Known: {u, v, a} -> Solve for t, s
            setOf(SuvatVariable.DISPLACEMENT, SuvatVariable.TIME) -> {
                val u = threeInput.initialVelocity!!
                val v = threeInput.finalVelocity!!
                val a = threeInput.acceleration!!
                if (abs(a) <= epsilon) {
                    return SuvatSolveOutcome.Failure(
                        ValidationResult.Invalid(
                            message = "Time (t) and displacement (s) cannot be determined when u = v and a = 0.",
                            targetVariable = SuvatVariable.ACCELERATION
                        )
                    )
                }
                val t = cleanZero((v - u) / a)
                val s = cleanZero(0.5 * (u + v) * t)
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Time (t)",
                    formula = "v = u + at  ⇒  t = (v - u) / a",
                    substitution = "t = (${fmt(v)} - ${fmt(u)}) / ${fmt(a)}",
                    result = "t = ${fmt(t)} s"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Displacement (s)",
                    formula = "s = ½(u + v)t",
                    substitution = "s = 0.5(${fmt(u)} + ${fmt(v)})(${fmt(t)})",
                    result = "s = ${fmt(s)} m"
                )
                ResolvedSuvatValues(s, u, v, a, t)
            }

            // 8. Known: {u, v, t} -> Solve for s, a
            setOf(SuvatVariable.DISPLACEMENT, SuvatVariable.ACCELERATION) -> {
                val u = threeInput.initialVelocity!!
                val v = threeInput.finalVelocity!!
                val t = threeInput.time!!
                val s = cleanZero(0.5 * (u + v) * t)
                val a = if (t > epsilon) cleanZero((v - u) / t) else 0.0
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Displacement (s)",
                    formula = "s = ½(u + v)t",
                    substitution = "s = 0.5(${fmt(u)} + ${fmt(v)})(${fmt(t)})",
                    result = "s = ${fmt(s)} m"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Acceleration (a)",
                    formula = "a = (v - u) / t",
                    substitution = if (t > epsilon) "a = (${fmt(v)} - ${fmt(u)}) / ${fmt(t)}" else "t = 0 ⇒ a = 0",
                    result = "a = ${fmt(a)} m/s²"
                )
                ResolvedSuvatValues(s, u, v, a, t)
            }

            // 9. Known: {u, a, t} -> Solve for v, s
            setOf(SuvatVariable.DISPLACEMENT, SuvatVariable.FINAL_VELOCITY) -> {
                val u = threeInput.initialVelocity!!
                val a = threeInput.acceleration!!
                val t = threeInput.time!!
                val v = cleanZero(u + a * t)
                val s = cleanZero(u * t + 0.5 * a * t * t)
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Final Velocity (v)",
                    formula = "v = u + at",
                    substitution = "v = ${fmt(u)} + (${fmt(a)})(${fmt(t)})",
                    result = "v = ${fmt(v)} m/s"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Displacement (s)",
                    formula = "s = ut + ½at²",
                    substitution = "s = (${fmt(u)})(${fmt(t)}) + 0.5(${fmt(a)})(${fmt(t)})²",
                    result = "s = ${fmt(s)} m"
                )
                ResolvedSuvatValues(s, u, v, a, t)
            }

            // 10. Known: {v, a, t} -> Solve for u, s
            setOf(SuvatVariable.DISPLACEMENT, SuvatVariable.INITIAL_VELOCITY) -> {
                val v = threeInput.finalVelocity!!
                val a = threeInput.acceleration!!
                val t = threeInput.time!!
                val u = cleanZero(v - a * t)
                val s = cleanZero(v * t - 0.5 * a * t * t)
                steps += SolutionStep(
                    stepNumber = 1,
                    title = "Solve for Initial Velocity (u)",
                    formula = "u = v - at",
                    substitution = "u = ${fmt(v)} - (${fmt(a)})(${fmt(t)})",
                    result = "u = ${fmt(u)} m/s"
                )
                steps += SolutionStep(
                    stepNumber = 2,
                    title = "Solve for Displacement (s)",
                    formula = "s = vt - ½at²",
                    substitution = "s = (${fmt(v)})(${fmt(t)}) - 0.5(${fmt(a)})(${fmt(t)})²",
                    result = "s = ${fmt(s)} m"
                )
                ResolvedSuvatValues(s, u, v, a, t)
            }

            else -> {
                return SuvatSolveOutcome.Failure(
                    ValidationResult.Invalid("Unsupported variable combination.")
                )
            }
        }

        val reversal = reversalAnalyzer.analyze(primaryValues)
        val totalDistance = reversalAnalyzer.computeTotalDistance(primaryValues, reversal)
        val avgSpeed = if (primaryValues.time > epsilon) totalDistance / primaryValues.time else abs(primaryValues.initialVelocity)
        val avgVelocity = if (primaryValues.time > epsilon) primaryValues.displacement / primaryValues.time else primaryValues.initialVelocity

        if (reversal != null) {
            steps += SolutionStep(
                stepNumber = steps.size + 1,
                title = "Direction Reversal & Total Distance",
                formula = "t_rev = -u / a,  d_total = |s_rev| + |s - s_rev|",
                substitution = "t_rev = ${fmt(reversal.reversalTime)} s, s_rev = ${fmt(reversal.displacementAtReversal)} m",
                result = "Total distance = ${fmt(totalDistance)} m (net s = ${fmt(primaryValues.displacement)} m)"
            )
        }

        return SuvatSolveOutcome.Success(
            SuvatSolution(
                inputs = originalInput,
                resolved = primaryValues,
                totalDistance = cleanZero(totalDistance),
                averageSpeed = cleanZero(avgSpeed),
                averageVelocity = cleanZero(avgVelocity),
                directionReversal = reversal,
                alternateSolution = alternateValues,
                steps = steps
            )
        )
    }

    private fun prioritizeNonTrivialRootIfReturnToOrigin(
        displacement: Double,
        roots: List<Double>
    ): List<Double> {
        if (abs(displacement) <= epsilon && roots.size == 2 && roots[0] <= epsilon && roots[1] > epsilon) {
            return listOf(roots[1], roots[0])
        }
        return roots
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", cleanZero(value))
}