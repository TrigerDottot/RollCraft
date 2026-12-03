package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roll_history")
data class RollHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val diceSpecSummary: String,
    val individualResultsCsv: String,
    val totalValue: Int,
    val expectedAverage: Double,
    val deviation: Double,
    val zScore: Double,
    val wasCooked: Boolean,
    val personaName: String,
    val narratorMessage: String
)

@Entity(tableName = "weight_profiles")
data class WeightProfileEntity(
    @PrimaryKey val dieSides: Int,
    val massMultiplier: Float,
    val biasMode: String,
    val biasStrength: Float
)
