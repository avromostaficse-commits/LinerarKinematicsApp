package com.kinematics.linearmotion.domain.model

enum class SuvatVariable(val symbol: String, val displayName: String) {
    DISPLACEMENT("s", "Displacement"),
    INITIAL_VELOCITY("u", "Initial Velocity"),
    FINAL_VELOCITY("v", "Final Velocity"),
    ACCELERATION("a", "Acceleration"),
    TIME("t", "Time")
}

data class SuvatInput(
    val displacement: Double? = null,
    val initialVelocity: Double? = null,
    val finalVelocity: Double? = null,
    val acceleration: Double? = null,
    val time: Double? = null
) {
    val knownVariables: Set<SuvatVariable>
        get() = buildSet {
            if (displacement != null) add(SuvatVariable.DISPLACEMENT)
            if (initialVelocity != null) add(SuvatVariable.INITIAL_VELOCITY)
            if (finalVelocity != null) add(SuvatVariable.FINAL_VELOCITY)
            if (acceleration != null) add(SuvatVariable.ACCELERATION)
            if (time != null) add(SuvatVariable.TIME)
        }

    val unknownVariables: Set<SuvatVariable>
        get() = SuvatVariable.entries.toSet() - knownVariables

    val knownCount: Int
        get() = knownVariables.size
}