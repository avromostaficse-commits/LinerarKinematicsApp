package com.kinematics.linearmotion.domain.usecase

import com.kinematics.linearmotion.domain.model.ResolvedSuvatValues
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatSolution
import com.kinematics.linearmotion.domain.model.UnitSystem
import com.kinematics.linearmotion.domain.model.ValidationResult
import com.kinematics.linearmotion.domain.solver.SingleStageSuvatSolver
import com.kinematics.linearmotion.domain.solver.SuvatSolveOutcome

data class SingleStageResult(
    val siSolution: SuvatSolution,
    val displayValues: ResolvedSuvatValues,
    val alternateDisplayValues: ResolvedSuvatValues?,
    val displayTotalDistance: Double,
    val displayAverageSpeed: Double,
    val displayAverageVelocity: Double,
    val unitSystem: UnitSystem,
    val graphs: KinematicGraphBundle
)

sealed interface SingleStageUseCaseResult {
    data class Success(val result: SingleStageResult) : SingleStageUseCaseResult
    data class Error(val validationError: ValidationResult.Invalid) : SingleStageUseCaseResult
}

class SolveSingleStageUseCase(
    private val solver: SingleStageSuvatSolver = SingleStageSuvatSolver(),
    private val generateGraphs: GenerateAllKinematicGraphsUseCase = GenerateAllKinematicGraphsUseCase()
) {
    operator fun invoke(
        rawInput: SuvatInput,
        unitSystem: UnitSystem = UnitSystem(),
        allowOverdetermined: Boolean = false
    ): SingleStageUseCaseResult {
        val siInput = SuvatInput(
            displacement = rawInput.displacement?.let { unitSystem.displacementUnit.toSi(it) },
            initialVelocity = rawInput.initialVelocity?.let { unitSystem.velocityUnit.toSi(it) },
            finalVelocity = rawInput.finalVelocity?.let { unitSystem.velocityUnit.toSi(it) },
            acceleration = rawInput.acceleration?.let { unitSystem.accelerationUnit.toSi(it) },
            time = rawInput.time?.let { unitSystem.timeUnit.toSi(it) }
        )

        return when (val outcome = solver.solve(siInput, allowOverdetermined)) {
            is SuvatSolveOutcome.Failure -> SingleStageUseCaseResult.Error(outcome.error)
            is SuvatSolveOutcome.Success -> {
                val sol = outcome.solution
                val graphs = generateGraphs(sol)
                SingleStageUseCaseResult.Success(
                    SingleStageResult(
                        siSolution = sol,
                        displayValues = toDisplayValues(sol.resolved, unitSystem),
                        alternateDisplayValues = sol.alternateSolution?.let { toDisplayValues(it, unitSystem) },
                        displayTotalDistance = unitSystem.displacementUnit.fromSi(sol.totalDistance),
                        displayAverageSpeed = unitSystem.velocityUnit.fromSi(sol.averageSpeed),
                        displayAverageVelocity = unitSystem.velocityUnit.fromSi(sol.averageVelocity),
                        unitSystem = unitSystem,
                        graphs = graphs
                    )
                )
            }
        }
    }

    private fun toDisplayValues(si: ResolvedSuvatValues, units: UnitSystem): ResolvedSuvatValues {
        return ResolvedSuvatValues(
            displacement = units.displacementUnit.fromSi(si.displacement),
            initialVelocity = units.velocityUnit.fromSi(si.initialVelocity),
            finalVelocity = units.velocityUnit.fromSi(si.finalVelocity),
            acceleration = units.accelerationUnit.fromSi(si.acceleration),
            time = units.timeUnit.fromSi(si.time)
        )
    }
}