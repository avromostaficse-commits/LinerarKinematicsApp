package com.kinematics.linearmotion.domain.validation

import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatVariable
import com.kinematics.linearmotion.domain.model.ValidationResult
import kotlin.math.abs

class PhysicalFeasibilityChecker(
    private val epsilon: Double = 1e-9
) {

    fun checkSuvatFeasibility(input: SuvatInput): ValidationResult {
        val s = input.displacement
        val u = input.initialVelocity
        val v = input.finalVelocity
        val a = input.acceleration
        val t = input.time

        // 1. Zero-duration interval checks (t == 0)
        if (t != null && abs(t) <= epsilon) {
            if (s != null && abs(s) > epsilon) {
                return ValidationResult.Invalid(
                    message = "Displacement (s) must be 0 when time interval t = 0.",
                    targetVariable = SuvatVariable.DISPLACEMENT
                )
            }
            if (u != null && v != null && abs(v - u) > epsilon) {
                return ValidationResult.Invalid(
                    message = "Initial velocity (u) and final velocity (v) must match when t = 0.",
                    targetVariable = SuvatVariable.FINAL_VELOCITY
                )
            }
        }

        // 2. Zero acceleration checks (a == 0)
        if (a != null && abs(a) <= epsilon) {
            if (u != null && v != null && abs(v - u) > epsilon) {
                return ValidationResult.Invalid(
                    message = "Velocity cannot change (u ≠ v) when acceleration a = 0.",
                    targetVariable = SuvatVariable.ACCELERATION
                )
            }
            val knownVel = u ?: v
            if (knownVel != null && abs(knownVel) <= epsilon && s != null && abs(s) > epsilon) {
                return ValidationResult.Invalid(
                    message = "An object at rest with a = 0 cannot achieve non-zero displacement.",
                    targetVariable = SuvatVariable.DISPLACEMENT
                )
            }
            if (knownVel != null && s != null && abs(knownVel) > epsilon && abs(s) > epsilon) {
                val impliedTime = s / knownVel
                if (impliedTime < -epsilon) {
                    return ValidationResult.Invalid(
                        message = "Displacement and velocity have opposite signs with zero acceleration (requires t < 0).",
                        targetVariable = SuvatVariable.DISPLACEMENT
                    )
                }
            }
        }

        // 3. Zero displacement with both velocities given: v^2 = u^2 + 2a(0) => |v| == |u|
        if (s != null && abs(s) <= epsilon && u != null && v != null) {
            if (abs(abs(v) - abs(u)) > epsilon) {
                return ValidationResult.Invalid(
                    message = "When net displacement s = 0 under constant acceleration, final speed |v| must equal initial speed |u|.",
                    targetVariable = SuvatVariable.FINAL_VELOCITY
                )
            }
            if (abs(v - u) <= epsilon && abs(u) > epsilon && a != null && abs(a) > epsilon) {
                return ValidationResult.Invalid(
                    message = "If v = u ≠ 0 and s = 0, acceleration must be zero (or t = 0).",
                    targetVariable = SuvatVariable.ACCELERATION
                )
            }
        }

        // 4. Discriminant check for v^2 = u^2 + 2as >= 0 when {s, u, a} are known
        if (s != null && u != null && a != null) {
            val vSquared = u * u + 2.0 * a * s
            if (vSquared < -epsilon) {
                return ValidationResult.Invalid(
                    message = "Target displacement s = $s m is unreachable with u = $u m/s and a = $a m/s² (v² < 0).",
                    targetVariable = SuvatVariable.DISPLACEMENT
                )
            }
        }

        // 5. Discriminant check for u^2 = v^2 - 2as >= 0 when {s, v, a} are known
        if (s != null && v != null && a != null) {
            val uSquared = v * v - 2.0 * a * s
            if (uSquared < -epsilon) {
                return ValidationResult.Invalid(
                    message = "No real initial velocity u can produce s = $s m, v = $v m/s, and a = $a m/s² (u² < 0).",
                    targetVariable = SuvatVariable.DISPLACEMENT
                )
            }
        }

        // 6. Implied time sign check when {u, v, a} are known and a != 0
        if (u != null && v != null && a != null && abs(a) > epsilon) {
            val impliedTime = (v - u) / a
            if (impliedTime < -epsilon) {
                return ValidationResult.Invalid(
                    message = "Changing velocity from u = $u m/s to v = $v m/s with a = $a m/s² requires negative time.",
                    targetVariable = SuvatVariable.ACCELERATION
                )
            }
        }

        // 7. Over-constrained consistency check (if 4 or 5 variables are populated)
        if (input.knownCount >= 4) {
            return verifyOverdeterminedConsistency(input)
        }

        return ValidationResult.Valid
    }

    private fun verifyOverdeterminedConsistency(input: SuvatInput): ValidationResult {
        val s = input.displacement
        val u = input.initialVelocity
        val v = input.finalVelocity
        val a = input.acceleration
        val t = input.time
        val tol = 1e-5

        if (u != null && v != null && a != null && t != null) {
            if (abs(v - (u + a * t)) > tol) {
                return ValidationResult.Invalid("Inconsistent inputs: v ≠ u + at.")
            }
        }
        if (s != null && u != null && a != null && t != null) {
            if (abs(s - (u * t + 0.5 * a * t * t)) > tol) {
                return ValidationResult.Invalid("Inconsistent inputs: s ≠ ut + ½at².")
            }
        }
        if (s != null && u != null && v != null && t != null) {
            if (abs(s - (0.5 * (u + v) * t)) > tol) {
                return ValidationResult.Invalid("Inconsistent inputs: s ≠ ½(u + v)t.")
            }
        }
        if (s != null && u != null && v != null && a != null) {
            if (abs((v * v) - (u * u + 2.0 * a * s)) > tol) {
                return ValidationResult.Invalid("Inconsistent inputs: v² ≠ u² + 2as.")
            }
        }
        return ValidationResult.Valid
    }
}