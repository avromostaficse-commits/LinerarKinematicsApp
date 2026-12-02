package com.kinematics.linearmotion.domain.model

data class GraphDataset(
    val type: GraphType,
    val points: List<GraphPoint>,
    val minTime: Double,
    val maxTime: Double,
    val minValue: Double,
    val maxValue: Double,
    val annotations: List<GraphAnnotation> = emptyList()
)