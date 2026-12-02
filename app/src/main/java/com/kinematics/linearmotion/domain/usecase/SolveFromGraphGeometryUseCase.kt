package com.kinematics.linearmotion.domain.usecase

import com.kinematics.linearmotion.domain.solver.ReverseGraphProblemSolver
import com.kinematics.linearmotion.domain.solver.ReverseGraphSolveOutcome
import com.kinematics.linearmotion.domain.solver.SuvatSolveOutcome

sealed interface GraphGeometryQuery {
    data class VelocityFromDisplacementSlope(
        val deltaDisplacement: Double,
        val deltaTime: Double
    ) : GraphGeometryQuery

    data class AccelerationFromVelocitySlope(
        val deltaVelocity: Double,
        val deltaTime: Double
    ) : GraphGeometryQuery

    data class DisplacementFromVelocityArea(
        val positiveAreaAboveAxis: Double,
        val negativeAreaMagnitudeBelowAxis: Double = 0.0
    ) : GraphGeometryQuery

    data class FinalVelocityFromAccelerationArea(
        val initialVelocity: Double,
        val signedAccelerationArea: Double
    ) : GraphGeometryQuery
}

class SolveFromGraphGeometryUseCase(
    private val solver: ReverseGraphProblemSolver = ReverseGraphProblemSolver()
) {
    operator fun invoke(query: GraphGeometryQuery): ReverseGraphSolveOutcome {
        return when (query) {
            is GraphGeometryQuery.VelocityFromDisplacementSlope ->
                solver.solveVelocityFromDisplacementSlope(query.deltaDisplacement, query.deltaTime)

            is GraphGeometryQuery.AccelerationFromVelocitySlope ->
                solver.solveAccelerationFromVelocitySlope(query.deltaVelocity, query.deltaTime)

            is GraphGeometryQuery.DisplacementFromVelocityArea ->
                solver.solveDisplacementFromVelocityGraphArea(
                    query.positiveAreaAboveAxis,
                    query.negativeAreaMagnitudeBelowAxis
                )

            is GraphGeometryQuery.FinalVelocityFromAccelerationArea ->
                solver.solveFinalVelocityFromAccelerationGraphArea(
                    query.initialVelocity,
                    query.signedAccelerationArea
                )
        }
    }

    fun solveLinearVelocitySegment(
        initialVelocity: Double,
        finalVelocity: Double,
        duration: Double
    ): SuvatSolveOutcome {
        return solver.solveLinearSegmentFromVelocityGraph(initialVelocity, finalVelocity, duration)
    }
}