package com.kinematics.linearmotion.domain.model

data class SolutionStep(
    val stepNumber: Int,
    val title: String,
    val formula: String,
    val substitution: String,
    val result: String,
    val explanation: String? = null
)