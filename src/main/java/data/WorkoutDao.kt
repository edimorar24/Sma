package com.example.gymtracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insertWorkout(entry: WorkoutEntry)

    @Update
    suspend fun updateWorkout(entry: WorkoutEntry)

    @Delete
    suspend fun deleteWorkout(entry: WorkoutEntry)

    @Query("SELECT * FROM workouts ORDER BY timestamp DESC")
    fun getAllWorkouts(): Flow<List<WorkoutEntry>>
}