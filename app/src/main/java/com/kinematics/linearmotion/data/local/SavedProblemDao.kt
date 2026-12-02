package com.kinematics.linearmotion.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedProblemDao {
    @Query("SELECT * FROM saved_problems ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SavedProblemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(problem: SavedProblemEntity): Long

    @Query("DELETE FROM saved_problems WHERE id = :id")
    suspend fun deleteById(id: Long)
}