package com.kinematics.linearmotion.domain.model

data class ResolvedSuvatValues(
    val displacement: Double,
    val initialVelocity: Double,
    val finalVelocity: Double,
    val acceleration: Double,
    val time: Double
)

data class SuvatSolution(
    val inputs: SuvatInput,
    val resolved: ResolvedSuvatValues,
    val totalDistance: Double,
    val averageSpeed: Double,
    val averageVelocity: Double,
    val directionReversal: DirectionReversalEvent? = null,
    val alternateSolution: ResolvedSuvatValues? = null,
    val steps: List<SolutionStep> = emptyList()
)