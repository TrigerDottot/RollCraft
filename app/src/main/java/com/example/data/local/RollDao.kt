package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RollDao {
    @Query("SELECT * FROM roll_history WHERE sessionId = :sessionId ORDER BY timestamp DESC, id DESC")
    fun observeSessionHistory(sessionId: Long): Flow<List<RollHistoryEntity>>

    @Query("SELECT * FROM roll_history ORDER BY timestamp DESC, id DESC LIMIT 100")
    fun observeAllRecentHistory(): Flow<List<RollHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoll(roll: RollHistoryEntity)

    @Query("DELETE FROM roll_history WHERE sessionId = :sessionId")
    suspend fun clearSessionHistory(sessionId: Long)

    @Query("DELETE FROM roll_history")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM weight_profiles ORDER BY dieSides ASC")
    fun observeWeightProfiles(): Flow<List<WeightProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeightProfile(profile: WeightProfileEntity)
}
