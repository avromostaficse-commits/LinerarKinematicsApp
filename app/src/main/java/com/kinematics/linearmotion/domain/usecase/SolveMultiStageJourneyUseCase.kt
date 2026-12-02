package com.kinematics.linearmotion.domain.usecase

import com.kinematics.linearmotion.domain.model.MultiStageJourney
import com.kinematics.linearmotion.domain.model.MultiStageJourneySolution
import com.kinematics.linearmotion.domain.model.ValidationResult
import com.kinematics.linearmotion.domain.solver.MultiStageMotionSolver
import com.kinematics.linearmotion.domain.solver.MultiStageSolveOutcome

data class MultiStageJourneyResult(
    val solution: MultiStageJourneySolution,
    val graphs: KinematicGraphBundle
)

sealed interface MultiStageUseCaseResult {
    data class Success(val result: MultiStageJourneyResult) : MultiStageUseCaseResult
    data class Error(val validationError: ValidationResult.Invalid) : MultiStageUseCaseResult
}

class SolveMultiStageJourneyUseCase(
    private val solver: MultiStageMotionSolver = MultiStageMotionSolver(),
    private val generateGraphs: GenerateAllKinematicGraphsUseCase = GenerateAllKinematicGraphsUseCase()
) {
    operator fun invoke(
        journey: MultiStageJourney,
        samplesPerStage: Int = 40
    ): MultiStageUseCaseResult {
        return when (val outcome = solver.solve(journey)) {
            is MultiStageSolveOutcome.Failure -> MultiStageUseCaseResult.Error(outcome.error)
            is MultiStageSolveOutcome.Success -> {
                val graphs = generateGraphs(outcome.solution, samplesPerStage)
                MultiStageUseCaseResult.Success(
                    MultiStageJourneyResult(
                        solution = outcome.solution,
                        graphs = graphs
                    )
                )
            }
        }
    }
}