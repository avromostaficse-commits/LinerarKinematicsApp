package com.kinematics.linearmotion.domain.usecase

import com.kinematics.linearmotion.domain.graph.AccelerationTimeGenerator
import com.kinematics.linearmotion.domain.graph.DisplacementTimeGenerator
import com.kinematics.linearmotion.domain.graph.SpeedTimeGenerator
import com.kinematics.linearmotion.domain.graph.VelocityTimeGenerator
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.model.MultiStageJourneySolution
import com.kinematics.linearmotion.domain.model.SuvatSolution

data class KinematicGraphBundle(
    val displacementTime: GraphDataset,
    val velocityTime: GraphDataset,
    val speedTime: GraphDataset,
    val accelerationTime: GraphDataset
) {
    fun datasetFor(type: GraphType): GraphDataset = when (type) {
        GraphType.DISPLACEMENT_TIME -> displacementTime
        GraphType.VELOCITY_TIME -> velocityTime
        GraphType.SPEED_TIME -> speedTime
        GraphType.ACCELERATION_TIME -> accelerationTime
    }

    val allDatasets: List<GraphDataset>
        get() = listOf(displacementTime, velocityTime, speedTime, accelerationTime)
}

class GenerateAllKinematicGraphsUseCase(
    private val displacementGenerator: DisplacementTimeGenerator = DisplacementTimeGenerator(),
    private val velocityGenerator: VelocityTimeGenerator = VelocityTimeGenerator(),
    private val speedGenerator: SpeedTimeGenerator = SpeedTimeGenerator(),
    private val accelerationGenerator: AccelerationTimeGenerator = AccelerationTimeGenerator()
) {
    operator fun invoke(
        solution: SuvatSolution,
        initialDisplacement: Double = 0.0,
        samplesPerStage: Int = 60
    ): KinematicGraphBundle {
        return KinematicGraphBundle(
            displacementTime = displacementGenerator.generate(solution, initialDisplacement, samplesPerStage),
            velocityTime = velocityGenerator.generate(solution, samplesPerStage),
            speedTime = speedGenerator.generate(solution, samplesPerStage),
            accelerationTime = accelerationGenerator.generate(solution)
        )
    }

    operator fun invoke(
        journeySolution: MultiStageJourneySolution,
        samplesPerStage: Int = 40
    ): KinematicGraphBundle {
        return KinematicGraphBundle(
            displacementTime = displacementGenerator.generate(journeySolution, samplesPerStage),
            velocityTime = velocityGenerator.generate(journeySolution, samplesPerStage),
            speedTime = speedGenerator.generate(journeySolution, samplesPerStage),
            accelerationTime = accelerationGenerator.generate(journeySolution)
        )
    }
}