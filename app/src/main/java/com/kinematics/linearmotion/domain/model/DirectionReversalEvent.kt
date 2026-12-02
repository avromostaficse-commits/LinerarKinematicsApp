package com.kinematics.linearmotion.domain.model

data class DirectionReversalEvent(
    val reversalTime: Double,
    val displacementAtReversal: Double,
    val distanceBeforeReversal: Double,
    val distanceAfterReversal: Double
)