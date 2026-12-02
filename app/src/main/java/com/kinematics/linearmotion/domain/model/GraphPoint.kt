package com.kinematics.linearmotion.domain.model

data class GraphPoint(
    val time: Double,
    val value: Double,
    val stageIndex: Int = 0
)