package com.kinematics.linearmotion.domain.model

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(
        val message: String,
        val targetVariable: SuvatVariable? = null
    ) : ValidationResult
}