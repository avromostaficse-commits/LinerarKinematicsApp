package com.kinematics.linearmotion.domain.model

enum class StageMotionType(val displayName: String) {
    REST("At Rest"),
    CONSTANT_VELOCITY("Constant Velocity"),
    CONSTANT_ACCELERATION("Constant Acceleration"),
    FREE_FALL("Free Fall")
}

data class MotionStage(
    val id: Int,
    val label: String,
    val motionType: StageMotionType = StageMotionType.CONSTANT_ACCELERATION,
    val input: SuvatInput
)

data class ResolvedMotionStage(
    val stage: MotionStage,
    val startTime: Double,
    val endTime: Double,
    val startDisplacement: Double,
    val endDisplacement: Double,
    val solution: SuvatSolution
) {
    val duration: Double
        get() = endTime - startTime
}