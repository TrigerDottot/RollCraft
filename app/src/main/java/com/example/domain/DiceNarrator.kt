package com.example.domain

import com.example.domain.model.DieRollOutcome
import com.example.domain.model.SessionStats
import kotlin.math.abs

data class NarrationResult(
    val personaName: String,
    val message: String
)

object DiceNarrator {

    fun narrateRoll(
        outcomes: List<DieRollOutcome>,
        total: Int,
        expectedAverage: Double,
        zScore: Double,
        wasCooked: Boolean,
        priorStats: SessionStats
    ): NarrationResult {
        val hasNatMax = outcomes.any { it.dieType.sides >= 6 && it.value == it.dieType.sides }
        val hasNatOne = outcomes.any { it.dieType.sides >= 6 && it.value == 1 }
        val allOnes = outcomes.all { it.value == 1 }
        val allMax = outcomes.all { it.value == it.dieType.sides }
        val deviation = total - expectedAverage
        val sessionRunningCold = priorStats.totalCasts >= 2 && priorStats.luckIndex <= -0.35
        val sessionRunningHot = priorStats.totalCasts >= 2 && priorStats.luckIndex >= 0.35
        val seed = (total * 31 + priorStats.totalCasts * 17 + outcomes.size * 7).let(::abs)

        if (wasCooked) {
            val cookedLines = when {
                zScore >= 1.0 -> listOf(
                    "All that shaking paid off in pure theatrical heat while the math stayed impartial.",
                    "You warmed the tray to a simmer and landed well above the curve anyway."
                )
                zScore <= -0.9 -> listOf(
                    "All those sparks and heat, yet gravity still handed you a cold slab.",
                    "The dice glowed like forged embers and still chose humble mercy over glory."
                )
                else -> listOf(
                    "Golden heat wrapped the cast, though the inner balance refused to flinch.",
                    "Plenty of kinetic drama on the felt for a steady middle-ground result."
                )
            }
            return NarrationResult(
                personaName = "The Forge Spirit",
                message = cookedLines[seed % cookedLines.size]
            )
        }

        if (allMax && outcomes.isNotEmpty()) {
            val lines = listOf(
                "Peak face across the board, an unmistakable gift from the tabletop odds.",
                "Every single edge caught clean air and settled on maximum value."
            )
            return NarrationResult(
                personaName = "The Gilded Herald",
                message = lines[seed % lines.size]
            )
        }

        if (allOnes || (hasNatOne && zScore <= -1.2)) {
            if (priorStats.lowStreak >= 2 || sessionRunningCold) {
                val mockLines = listOf(
                    "Another rock-bottom landing while your session average keeps sinking beneath the table.",
                    "At this rate the felt is considering charging you rent for sitting on ones.",
                    "Even a weighted brick would hesitate before dropping that low twice in a row."
                )
                return NarrationResult(
                    personaName = "The Cynical Trickster",
                    message = mockLines[seed % mockLines.size]
                )
            } else {
                val doomLines = listOf(
                    "Gravity found the sharpest pit on the felt and parked right inside it.",
                    "A brutal dive below the curve that nobody at the table saw coming."
                )
                return NarrationResult(
                    personaName = "The Doom Watcher",
                    message = doomLines[seed % doomLines.size]
                )
            }
        }

        if (zScore <= -0.75) {
            if (priorStats.lowStreak >= 1 || sessionRunningCold) {
                val encouragingOrMocking = if (seed % 2 == 0) {
                    NarrationResult(
                        personaName = "The Cynical Trickster",
                        message = listOf(
                            "Still scraping the basement floor compared to your session mean, maybe switch hands.",
                            "Your wrist is delivering a masterclass in how to dodge every high numeral."
                        )[seed % 2]
                    )
                } else {
                    NarrationResult(
                        personaName = "The Rallying Tactician",
                        message = listOf(
                            "A stubborn cold streak cannot outlast steady throws, keep your nerve intact.",
                            "The session curve owes you an upward swing soon, stay ready for it."
                        )[seed % 2]
                    )
                }
                return encouragingOrMocking
            }
            return NarrationResult(
                personaName = "The Cynical Trickster",
                message = "Trailing ${formatSigned(-deviation)} behind expected pace, not quite the heroic strike you wanted."
            )
        }

        if (zScore >= 0.85 || hasNatMax) {
            if (sessionRunningCold) {
                return NarrationResult(
                    personaName = "The Rallying Tactician",
                    message = "There is the rebound your session needed, climbing ${formatSigned(deviation)} above average."
                )
            }
            if (sessionRunningHot) {
                return NarrationResult(
                    personaName = "The Gilded Herald",
                    message = "Riding high above the session baseline again, your momentum owns the felt tonight."
                )
            }
            return NarrationResult(
                personaName = "The Gilded Herald",
                message = "Crisp throw clearing expected average by ${formatSigned(deviation)} with room to spare."
            )
        }

        // Near average
        if (sessionRunningCold) {
            return NarrationResult(
                personaName = "The Rallying Tactician",
                message = "Right near expected balance, a solid footing to pull out of the earlier slump."
            )
        }
        if (sessionRunningHot) {
            return NarrationResult(
                personaName = "The Dry Actuary",
                message = "A calm return to the mathematical centerline after your earlier surge."
            )
        }
        val neutralLines = listOf(
            "Square on the expected centerline, neither favored by luck nor cursed by fate.",
            "Steady equilibrium across the felt, matching the statistical curve almost to the decimal."
        )
        return NarrationResult(
            personaName = "The Dry Actuary",
            message = neutralLines[seed % neutralLines.size]
        )
    }

    private fun formatSigned(value: Double): String {
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        return if (rounded >= 0) "+$rounded" else "$rounded"
    }
}
