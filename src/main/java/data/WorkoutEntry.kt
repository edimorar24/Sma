package com.example.gymtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workouts")
data class WorkoutEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    val exercise: String,          // numele exercițiului
    val sets: Int,                 // număr de serii
    val reps: Int,                 // număr repetări pe serie
    val weightKg: Float,           // greutatea
    val timestamp: Long,           // când a fost făcut

    val location: String? = null,  // 🆕 ADRESĂ (nu coordonate)
    val photoPath: String? = null, // poza
    val observations: String? = null // 🆕 observații scurte
)
