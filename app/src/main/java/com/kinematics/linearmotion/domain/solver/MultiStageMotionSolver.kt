package com.kinematics.linearmotion.domain.solver

import com.kinematics.linearmotion.domain.model.DirectionReversalEvent
import com.kinematics.linearmotion.domain.model.MultiStageJourney
import com.kinematics.linearmotion.domain.model.MultiStageJourneySolution
import com.kinematics.linearmotion.domain.model.ResolvedMotionStage
import com.kinematics.linearmotion.domain.model.SolutionStep
import com.kinematics.linearmotion.domain.model.StageMotionType
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.ValidationResult
import com.kinematics.linearmotion.domain.validation.InputConstraintValidator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

sealed interface MultiStageSolveOutcome {
    data class Success(val solution: MultiStageJourneySolution) : MultiStageSolveOutcome
    data class Failure(val error: ValidationResult.Invalid) : MultiStageSolveOutcome
}

class MultiStageMotionSolver(
    private val constraintValidator: InputConstraintValidator = InputConstraintValidator(),
    private val singleStageSolver: SingleStageSuvatSolver = SingleStageSuvatSolver(),
    private val epsilon: Double = 1e-9
) {
    fun solve(journey: MultiStageJourney): MultiStageSolveOutcome {
        val journeyValidation = constraintValidator.validateMultiStageJourney(journey)
        if (journeyValidation is ValidationResult.Invalid) {
            return MultiStageSolveOutcome.Failure(journeyValidation)
        }

        val resolvedStages = mutableListOf<ResolvedMotionStage>()
        val allReversals = mutableListOf<DirectionReversalEvent>()
        val journeySteps = mutableListOf<SolutionStep>()

        var currentTime = 0.0
        var currentDisplacement = journey.initialDisplacement
        var previousVelocity: Double? = null
        var totalDistance = 0.0
        var maxVelocity = Double.NEGATIVE_INFINITY
        var minVelocity = Double.POSITIVE_INFINITY

        for ((index, stage) in journey.stages.withIndex()) {
            val chainedInput = applyStageDefaultsAndContinuity(stage.input, stage.motionType, previousVelocity)
            val stageOutcome = singleStageSolver.solve(chainedInput, allowOverdetermined = true)

            if (stageOutcome is SuvatSolveOutcome.Failure) {
                return MultiStageSolveOutcome.Failure(
                    stageOutcome.error.copy(
                        message = "Stage ${index + 1} (${stage.label}): ${stageOutcome.error.message}"
                    )
                )
            }

            val stageSolution = (stageOutcome as SuvatSolveOutcome.Success).solution
            val r = stageSolution.resolved

            val startTime = currentTime
            val endTime = startTime + r.time
            val startDisp = currentDisplacement
            val endDisp = startDisp + r.displacement

            stageSolution.directionReversal?.let { localRev ->
                allReversals += DirectionReversalEvent(
                    reversalTime = startTime + localRev.reversalTime,
                    displacementAtReversal = startDisp + localRev.displacementAtReversal,
                    distanceBeforeReversal = localRev.distanceBeforeReversal,
                    distanceAfterReversal = localRev.distanceAfterReversal
                )
            }

            resolvedStages += ResolvedMotionStage(
                stage = stage,
                startTime = startTime,
                endTime = endTime,
                startDisplacement = startDisp,
                endDisplacement = endDisp,
                solution = stageSolution
            )

            journeySteps += SolutionStep(
                stepNumber = index + 1,
                title = "Stage ${index + 1}: ${stage.label} (${stage.motionType.displayName})",
                formula = "u = ${fmt(r.initialVelocity)} m/s, v = ${fmt(r.finalVelocity)} m/s, a = ${fmt(r.acceleration)} m/s², Δt = ${fmt(r.time)} s",
                substitution = "s_end = ${fmt(startDisp)} + (${fmt(r.displacement)})",
                result = "s = ${fmt(endDisp)} m at t = ${fmt(endTime)} s (stage distance = ${fmt(stageSolution.totalDistance)} m)"
            )

            totalDistance += stageSolution.totalDistance
            maxVelocity = max(maxVelocity, max(r.initialVelocity, r.finalVelocity))
            minVelocity = min(minVelocity, min(r.initialVelocity, r.finalVelocity))

            currentTime = endTime
            currentDisplacement = endDisp
            previousVelocity = r.finalVelocity
        }

        val netDisplacement = currentDisplacement - journey.initialDisplacement
        val avgSpeed = if (currentTime > epsilon) totalDistance / currentTime else abs(maxVelocity)
        val avgVelocity = if (currentTime > epsilon) netDisplacement / currentTime else (previousVelocity ?: 0.0)

        return MultiStageSolveOutcome.Success(
            MultiStageJourneySolution(
                journey = journey,
                resolvedStages = resolvedStages,
                totalTime = cleanZero(currentTime),
                netDisplacement = cleanZero(netDisplacement),
                totalDistance = cleanZero(totalDistance),
                maxVelocity = cleanZero(maxVelocity),
                minVelocity = cleanZero(minVelocity),
                averageSpeed = cleanZero(avgSpeed),
                averageVelocity = cleanZero(avgVelocity),
                reversalEvents = allReversals,
                steps = journeySteps
            )
        )
    }

    private fun applyStageDefaultsAndContinuity(
        raw: SuvatInput,
        motionType: StageMotionType,
        previousFinalVelocity: Double?
    ): SuvatInput {
        val inheritedU = raw.initialVelocity ?: previousFinalVelocity
        return when (motionType) {
            StageMotionType.REST -> SuvatInput(
                displacement = raw.displacement ?: 0.0,
                initialVelocity = raw.initialVelocity ?: 0.0,
                finalVelocity = raw.finalVelocity ?: 0.0,
                acceleration = raw.acceleration ?: 0.0,
                time = raw.time
            )
            StageMotionType.CONSTANT_VELOCITY -> SuvatInput(
                displacement = raw.displacement,
                initialVelocity = inheritedU ?: raw.finalVelocity,
                finalVelocity = raw.finalVelocity ?: inheritedU,
                acceleration = raw.acceleration ?: 0.0,
                time = raw.time
            )
            StageMotionType.CONSTANT_ACCELERATION,
            StageMotionType.FREE_FALL -> raw.copy(
                initialVelocity = inheritedU
            )
        }
    }

    private fun cleanZero(value: Double): Double =
        if (abs(value) <= epsilon) 0.0 else value

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.4g", cleanZero(value))
}