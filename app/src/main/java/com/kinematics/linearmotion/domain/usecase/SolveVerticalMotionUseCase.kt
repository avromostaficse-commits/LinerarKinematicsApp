package com.kinematics.linearmotion.domain.usecase

import com.kinematics.linearmotion.domain.model.UnitSystem
import com.kinematics.linearmotion.domain.model.ValidationResult
import com.kinematics.linearmotion.domain.solver.VerticalGravitySolver
import com.kinematics.linearmotion.domain.solver.VerticalGravitySolution
import com.kinematics.linearmotion.domain.solver.VerticalMotionInput
import com.kinematics.linearmotion.domain.solver.VerticalSolveOutcome

data class VerticalMotionResult(
    val solution: VerticalGravitySolution,
    val graphs: KinematicGraphBundle,
    val unitSystem: UnitSystem
)

sealed interface VerticalMotionUseCaseResult {
    data class Success(val result: VerticalMotionResult) : VerticalMotionUseCaseResult
    data class Error(val validationError: ValidationResult.Invalid) : VerticalMotionUseCaseResult
}

class SolveVerticalMotionUseCase(
    private val solver: VerticalGravitySolver = VerticalGravitySolver(),
    private val generateGraphs: GenerateAllKinematicGraphsUseCase = GenerateAllKinematicGraphsUseCase()
) {
    operator fun invoke(
        rawInput: VerticalMotionInput,
        unitSystem: UnitSystem = UnitSystem()
    ): VerticalMotionUseCaseResult {
        val siInput = VerticalMotionInput(
            initialHeight = unitSystem.displacementUnit.toSi(rawInput.initialHeight),
            targetHeight = rawInput.targetHeight?.let { unitSystem.displacementUnit.toSi(it) },
            initialVelocity = rawInput.initialVelocity?.let { unitSystem.velocityUnit.toSi(it) },
            finalVelocity = rawInput.finalVelocity?.let { unitSystem.velocityUnit.toSi(it) },
            time = rawInput.time?.let { unitSystem.timeUnit.toSi(it) },
            gravity = unitSystem.accelerationUnit.toSi(rawInput.gravity),
            upwardPositive = rawInput.upwardPositive
        )

        return when (val outcome = solver.solve(siInput)) {
            is VerticalSolveOutcome.Failure -> VerticalMotionUseCaseResult.Error(outcome.error)
            is VerticalSolveOutcome.Success -> {
                val sol = outcome.solution
                val graphs = generateGraphs(
                    solution = sol.suvatSolution,
                    initialDisplacement = sol.initialHeight
                )
                VerticalMotionUseCaseResult.Success(
                    VerticalMotionResult(
                        solution = sol,
                        graphs = graphs,
                        unitSystem = unitSystem
                    )
                )
            }
        }
    }
}