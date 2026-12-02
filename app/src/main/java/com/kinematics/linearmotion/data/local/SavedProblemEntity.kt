package com.kinematics.linearmotion.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_problems")
data class SavedProblemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val displacementText: String,
    val initialVelocityText: String,
    val finalVelocityText: String,
    val accelerationText: String,
    val timeText: String,
    val displacementUnitName: String,
    val velocityUnitName: String,
    val accelerationUnitName: String,
    val timeUnitName: String,
    val summaryLine: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)