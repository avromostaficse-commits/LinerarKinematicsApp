package com.kinematics.linearmotion.domain.model

data class ParticleInitialConfig(
    val name: String,
    val initialPosition: Double,
    val initialVelocity: Double,
    val acceleration: Double,
    val startTime: Double = 0.0
)

data class TwoParticleScenario(
    val particleA: ParticleInitialConfig,
    val particleB: ParticleInitialConfig
)

data class EncounterEvent(
    val time: Double,
    val position: Double,
    val particleAVelocity: Double,
    val particleBVelocity: Double,
    val relativeVelocity: Double
)

data class TwoParticleSolution(
    val scenario: TwoParticleScenario,
    val encounters: List<EncounterEvent>,
    val closestApproachTime: Double? = null,
    val closestApproachDistance: Double = 0.0,
    val steps: List<SolutionStep> = emptyList()
)