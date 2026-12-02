package com.kinematics.linearmotion.domain.model

data class MultiStageJourney(
    val title: String = "Multi-Stage Motion",
    val initialDisplacement: Double = 0.0,
    val stages: List<MotionStage>
)

data class MultiStageJourneySolution(
    val journey: MultiStageJourney,
    val resolvedStages: List<ResolvedMotionStage>,
    val totalTime: Double,
    val netDisplacement: Double,
    val totalDistance: Double,
    val maxVelocity: Double,
    val minVelocity: Double,
    val averageSpeed: Double,
    val averageVelocity: Double,
    val reversalEvents: List<DirectionReversalEvent> = emptyList(),
    val steps: List<SolutionStep> = emptyList()
)