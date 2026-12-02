package com.kinematics.linearmotion.domain.model

enum class GraphType(
    val shortCode: String,
    val title: String,
    val yAxisLabel: String
) {
    DISPLACEMENT_TIME("s-t", "Displacement vs. Time", "s (m)"),
    VELOCITY_TIME("v-t", "Velocity vs. Time", "v (m/s)"),
    SPEED_TIME("|v|-t", "Speed vs. Time", "|v| (m/s)"),
    ACCELERATION_TIME("a-t", "Acceleration vs. Time", "a (m/s²)")
}