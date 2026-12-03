package com.example.data.local

import com.example.domain.model.DieRollOutcome
import com.example.domain.model.DieType
import com.example.domain.model.DieWeightProfile
import com.example.domain.model.SessionStats
import com.example.domain.model.WeightBiasMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.pow
import kotlin.random.Random

class RollRepository(private val rollDao: RollDao) {

    val weightProfilesFlow: Flow<Map<DieType, DieWeightProfile>> =
        rollDao.observeWeightProfiles().map { entities ->
            val entityMap = entities.associateBy { it.dieSides }
            DieType.entries.associateWith { type ->
                val saved = entityMap[type.sides]
                if (saved != null) {
                    DieWeightProfile(
                        dieType = type,
                        massMultiplier = saved.massMultiplier.coerceIn(0.5f, 2.0f),
                        biasMode = WeightBiasMode.fromName(saved.biasMode),
                        biasStrength = saved.biasStrength.coerceIn(0f, 1f)
                    )
                } else {
                    DieWeightProfile(dieType = type)
                }
            }
        }

    fun observeSessionHistory(sessionId: Long): Flow<List<RollHistoryEntity>> =
        rollDao.observeSessionHistory(sessionId)

    suspend fun saveRoll(roll: RollHistoryEntity) {
        rollDao.insertRoll(roll)
    }

    suspend fun clearSession(sessionId: Long) {
        rollDao.clearSessionHistory(sessionId)
    }

    suspend fun saveWeightProfile(profile: DieWeightProfile) {
        rollDao.upsertWeightProfile(
            WeightProfileEntity(
                dieSides = profile.dieType.sides,
                massMultiplier = profile.massMultiplier,
                biasMode = profile.biasMode.name,
                biasStrength = profile.biasStrength
            )
        )
    }

    suspend fun resetAllWeightProfiles() {
        DieType.entries.forEach { type ->
            saveWeightProfile(DieWeightProfile(dieType = type))
        }
    }

    fun sampleFaceValue(dieType: DieType, profile: DieWeightProfile, random: Random = Random.Default): Int {
        val sides = dieType.sides
        if (profile.biasMode == WeightBiasMode.BALANCED || profile.biasStrength <= 0.01f) {
            return random.nextInt(1, sides + 1)
        }

        val strength = profile.biasStrength.coerceIn(0f, 1f) * 2.8f
        val mid = (sides + 1) / 2.0
        val halfSpan = ((sides - 1) / 2.0).coerceAtLeast(1.0)

        val weights = DoubleArray(sides) { idx ->
            val face = idx + 1
            val normalizedPos = (face - mid) / halfSpan // -1.0 .. +1.0
            when (profile.biasMode) {
                WeightBiasMode.BALANCED -> 1.0
                WeightBiasMode.HIGH_TILT -> kotlin.math.exp(normalizedPos * strength)
                WeightBiasMode.LOW_TILT -> kotlin.math.exp(-normalizedPos * strength)
                WeightBiasMode.EXTREMES -> kotlin.math.exp(abs(normalizedPos).pow(1.4) * strength)
                WeightBiasMode.CENTER_HEAVY -> kotlin.math.exp(-abs(normalizedPos).pow(1.4) * strength)
            }
        }

        val totalWeight = weights.sum()
        var target = random.nextDouble() * totalWeight
        for (i in weights.indices) {
            target -= weights[i]
            if (target <= 0.0) {
                return i + 1
            }
        }
        return sides
    }

    fun computeSessionStats(history: List<RollHistoryEntity>): SessionStats {
        if (history.isEmpty()) return SessionStats()

        var totalDice = 0
        var cumulativeTotal = 0
        var cumulativeExpected = 0.0
        var sumZ = 0.0
        var highest: Int? = null
        var lowest: Int? = null
        var critMax = 0
        var critMin = 0

        // History is ordered newest-first; compute streaks from newest down
        var lowStreak = 0
        var highStreak = 0
        var streakBrokenLow = false
        var streakBrokenHigh = false

        for (entry in history) {
            cumulativeTotal += entry.totalValue
            cumulativeExpected += entry.expectedAverage
            sumZ += entry.zScore
            if (highest == null || entry.totalValue > highest) highest = entry.totalValue
            if (lowest == null || entry.totalValue < lowest) lowest = entry.totalValue

            val outcomes = parseOutcomesCsv(entry.individualResultsCsv)
            totalDice += outcomes.size
            for (outcome in outcomes) {
                if (outcome.value == outcome.dieType.sides) critMax++
                if (outcome.value == 1) critMin++
            }

            if (!streakBrokenLow) {
                if (entry.zScore <= -0.35) lowStreak++ else streakBrokenLow = true
            }
            if (!streakBrokenHigh) {
                if (entry.zScore >= 0.35) highStreak++ else streakBrokenHigh = true
            }
        }

        val avgDeviation = (cumulativeTotal - cumulativeExpected) / history.size
        val luckIndex = sumZ / history.size

        return SessionStats(
            totalCasts = history.size,
            totalDiceRolled = totalDice,
            cumulativeTotal = cumulativeTotal,
            cumulativeExpected = cumulativeExpected,
            averageDeviation = avgDeviation,
            luckIndex = luckIndex,
            highestTotal = highest,
            lowestTotal = lowest,
            lowStreak = lowStreak,
            highStreak = highStreak,
            criticalMaxCount = critMax,
            criticalMinCount = critMin
        )
    }

    companion object {
        fun formatOutcomesCsv(outcomes: List<DieRollOutcome>): String =
            outcomes.joinToString(",") { "${it.dieType.sides}:${it.value}" }

        fun parseOutcomesCsv(csv: String): List<DieRollOutcome> {
            if (csv.isBlank()) return emptyList()
            return csv.split(",").mapNotNull { token ->
                val parts = token.split(":")
                if (parts.size == 2) {
                    val sides = parts[0].toIntOrNull()
                    val value = parts[1].toIntOrNull()
                    if (sides != null && value != null) {
                        DieRollOutcome(DieType.fromSides(sides), value)
                    } else null
                } else null
            }
        }
    }
}
