package com.kinematics.linearmotion.domain.model

sealed interface GraphAnnotation {
    data class KeyPoint(
        val time: Double,
        val value: Double,
        val label: String
    ) : GraphAnnotation

    data class ShadedArea(
        val startTime: Double,
        val endTime: Double,
        val areaValue: Double,
        val label: String
    ) : GraphAnnotation

    data class TangentLine(
        val time: Double,
        val value: Double,
        val slope: Double,
        val label: String
    ) : GraphAnnotation
}