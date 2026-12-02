package com.kinematics.linearmotion.domain.solver

import kotlin.math.abs
import kotlin.math.sqrt

class QuadraticTimeResolver(
    private val epsilon: Double = 1e-9
) {
    /**
     * Solves 0.5 * a * t^2 + u * t - s = 0 for all physically valid times t >= 0,
     * returned in ascending order.
     */
    fun resolveNonNegativeTimes(
        displacement: Double,
        initialVelocity: Double,
        acceleration: Double
    ): List<Double> {
        if (abs(acceleration) <= epsilon) {
            if (abs(initialVelocity) <= epsilon) {
                return if (abs(displacement) <= epsilon) listOf(0.0) else emptyList()
            }
            val t = displacement / initialVelocity
            return when {
                t < -epsilon -> emptyList()
                abs(t) <= epsilon -> listOf(0.0)
                else -> listOf(t)
            }
        }

        val discriminant = initialVelocity * initialVelocity + 2.0 * acceleration * displacement
        if (discriminant < -epsilon) {
            return emptyList()
        }

        if (abs(discriminant) <= epsilon) {
            val tSingle = normalizeZero(-initialVelocity / acceleration)
            return if (tSingle >= 0.0) listOf(tSingle) else emptyList()
        }

        val sqrtDisc = sqrt(discriminant)
        val rawRoots = listOf(
            (-initialVelocity - sqrtDisc) / acceleration,
            (-initialVelocity + sqrtDisc) / acceleration
        )

        val validRoots = mutableListOf<Double>()
        for (raw in rawRoots) {
            if (raw >= -epsilon) {
                val clean = normalizeZero(raw)
                if (validRoots.none { abs(it - clean) <= epsilon }) {
                    validRoots.add(clean)
                }
            }
        }
        return validRoots.sorted()
    }

    private fun normalizeZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value
}