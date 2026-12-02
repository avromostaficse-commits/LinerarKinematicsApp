package com.kinematics.linearmotion.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedProblemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KinematicsDatabase : RoomDatabase() {
    abstract fun savedProblemDao(): SavedProblemDao

    companion object {
        @Volatile
        private var INSTANCE: KinematicsDatabase? = null

        fun getInstance(context: Context): KinematicsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KinematicsDatabase::class.java,
                    "kinematics_solver.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}