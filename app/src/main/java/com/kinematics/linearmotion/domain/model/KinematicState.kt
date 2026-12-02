package com.kinematics.linearmotion.domain.model

import kotlin.math.abs

data class KinematicState(
    val time: Double,
    val displacement: Double,
    val distanceTraveled: Double,
    val velocity: Double,
    val acceleration: Double
) {
    val speed: Double
        get() = abs(velocity)
}