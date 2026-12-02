package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.DirectionReversalEvent
import com.kinematics.linearmotion.domain.model.ResolvedSuvatValues
import kotlin.math.abs

class DirectionReversalAnalyzer(
    private val epsilon: Double = 1e-9
) {
    fun analyze(values: ResolvedSuvatValues): DirectionReversalEvent? {
        val u = values.initialVelocity
        val v = values.finalVelocity
        val a = values.acceleration
        val t = values.time

        if (t <= epsilon || abs(a) <= epsilon) return null

        val oppositeSigns = (u > epsilon && v < -epsilon) || (u < -epsilon && v > epsilon)
        if (!oppositeSigns) return null

        val reversalTime = -u / a
        if (reversalTime <= epsilon || reversalTime >= t - epsilon) return null

        val displacementAtReversal = u * reversalTime + 0.5 * a * reversalTime * reversalTime
        val distanceBefore = abs(displacementAtReversal)
        val distanceAfter = abs(values.displacement - displacementAtReversal)

        return DirectionReversalEvent(
            reversalTime = reversalTime,
            displacementAtReversal = displacementAtReversal,
            distanceBeforeReversal = distanceBefore,
            distanceAfterReversal = distanceAfter
        )
    }

    fun computeTotalDistance(
        values: ResolvedSuvatValues,
        reversalEvent: DirectionReversalEvent? = analyze(values)
    ): Double {
        return if (reversalEvent != null) {
            reversalEvent.distanceBeforeReversal + reversalEvent.distanceAfterReversal
        } else {
            abs(values.displacement)
        }
    }
}