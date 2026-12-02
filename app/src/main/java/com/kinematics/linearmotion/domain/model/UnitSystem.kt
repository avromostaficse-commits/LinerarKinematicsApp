package com.kinematics.linearmotion.domain.model

enum class DisplacementUnit(val symbol: String, val toMetersFactor: Double) {
    METERS("m", 1.0),
    KILOMETERS("km", 1000.0),
    CENTIMETERS("cm", 0.01),
    FEET("ft", 0.3048),
    MILES("mi", 1609.344);

    fun toSi(value: Double): Double = value * toMetersFactor
    fun fromSi(siValue: Double): Double = siValue / toMetersFactor
}

enum class VelocityUnit(val symbol: String, val toMetersPerSecondFactor: Double) {
    METERS_PER_SECOND("m/s", 1.0),
    KILOMETERS_PER_HOUR("km/h", 1.0 / 3.6),
    MILES_PER_HOUR("mph", 0.44704),
    FEET_PER_SECOND("ft/s", 0.3048);

    fun toSi(value: Double): Double = value * toMetersPerSecondFactor
    fun fromSi(siValue: Double): Double = siValue / toMetersPerSecondFactor
}

enum class AccelerationUnit(val symbol: String, val toMetersPerSecondSquaredFactor: Double) {
    METERS_PER_SECOND_SQUARED("m/s²", 1.0),
    FEET_PER_SECOND_SQUARED("ft/s²", 0.3048),
    STANDARD_GRAVITY("g", 9.80665);

    fun toSi(value: Double): Double = value * toMetersPerSecondSquaredFactor
    fun fromSi(siValue: Double): Double = siValue / toMetersPerSecondSquaredFactor
}

enum class TimeUnit(val symbol: String, val toSecondsFactor: Double) {
    SECONDS("s", 1.0),
    MINUTES("min", 60.0),
    HOURS("h", 3600.0);

    fun toSi(value: Double): Double = value * toSecondsFactor
    fun fromSi(siValue: Double): Double = siValue / toSecondsFactor
}

data class UnitSystem(
    val displacementUnit: DisplacementUnit = DisplacementUnit.METERS,
    val velocityUnit: VelocityUnit = VelocityUnit.METERS_PER_SECOND,
    val accelerationUnit: AccelerationUnit = AccelerationUnit.METERS_PER_SECOND_SQUARED,
    val timeUnit: TimeUnit = TimeUnit.SECONDS
)