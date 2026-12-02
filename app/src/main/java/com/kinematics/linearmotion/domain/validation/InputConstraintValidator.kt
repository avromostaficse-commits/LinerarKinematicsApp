package com.kinematics.linearmotion.domain.validation

import com.kinematics.linearmotion.domain.model.MultiStageJourney
import com.kinematics.linearmotion.domain.model.ParticleInitialConfig
import com.kinematics.linearmotion.domain.model.SuvatInput
import com.kinematics.linearmotion.domain.model.SuvatVariable
import com.kinematics.linearmotion.domain.model.TwoParticleScenario
import com.kinematics.linearmotion.domain.model.ValidationResult

class InputConstraintValidator {

    fun validateSuvatInput(
        input: SuvatInput,
        allowOverdetermined: Boolean = false
    ): ValidationResult {
        val entries = listOf(
            SuvatVariable.DISPLACEMENT to input.displacement,
            SuvatVariable.INITIAL_VELOCITY to input.initialVelocity,
            SuvatVariable.FINAL_VELOCITY to input.finalVelocity,
            SuvatVariable.ACCELERATION to input.acceleration,
            SuvatVariable.TIME to input.time
        )

        for ((variable, value) in entries) {
            if (value != null && !value.isFinite()) {
                return ValidationResult.Invalid(
                    message = "${variable.displayName} (${variable.symbol}) must be a finite number.",
                    targetVariable = variable
                )
            }
        }

        val t = input.time
        if (t != null && t < 0.0) {
            return ValidationResult.Invalid(
                message = "Time (t) cannot be negative.",
                targetVariable = SuvatVariable.TIME
            )
        }

        val count = input.knownCount
        if (count < 3) {
            val missing = 3 - count
            return ValidationResult.Invalid(
                message = "Enter at least 3 known SUVAT variables ($missing more required)."
            )
        }

        if (!allowOverdetermined && count > 3) {
            return ValidationResult.Invalid(
                message = "Too many variables entered ($count). Leave ${count - 3} field(s) blank to solve."
            )
        }

        return ValidationResult.Valid
    }

    fun validateMultiStageJourney(journey: MultiStageJourney): ValidationResult {
        if (!journey.initialDisplacement.isFinite()) {
            return ValidationResult.Invalid("Initial displacement must be a finite number.")
        }
        if (journey.stages.isEmpty()) {
            return ValidationResult.Invalid("Add at least one motion stage to analyze the journey.")
        }

        for (stage in journey.stages) {
            val stageTime = stage.input.time
            if (stageTime != null && stageTime < 0.0) {
                return ValidationResult.Invalid(
                    message = "Stage '${stage.label}': duration cannot be negative.",
                    targetVariable = SuvatVariable.TIME
                )
            }
            val allValues = listOfNotNull(
                stage.input.displacement,
                stage.input.initialVelocity,
                stage.input.finalVelocity,
                stage.input.acceleration,
                stage.input.time
            )
            if (allValues.any { !it.isFinite() }) {
                return ValidationResult.Invalid("Stage '${stage.label}' contains a non-finite value.")
            }
        }

        return ValidationResult.Valid
    }

    fun validateTwoParticleScenario(scenario: TwoParticleScenario): ValidationResult {
        validateParticle(scenario.particleA)?.let { return it }
        validateParticle(scenario.particleB)?.let { return it }
        return ValidationResult.Valid
    }

    private fun validateParticle(config: ParticleInitialConfig): ValidationResult.Invalid? {
        if (!config.initialPosition.isFinite() ||
            !config.initialVelocity.isFinite() ||
            !config.acceleration.isFinite() ||
            !config.startTime.isFinite()
        ) {
            return ValidationResult.Invalid("${config.name} contains invalid non-finite parameters.")
        }
        if (config.startTime < 0.0) {
            return ValidationResult.Invalid(
                message = "${config.name} start time cannot be negative.",
                targetVariable = SuvatVariable.TIME
            )
        }
        return null
    }
}