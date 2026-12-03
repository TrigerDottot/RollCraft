package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DieRollOutcome
import com.example.ui.theme.CookedAmber
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class CookedTone {
    CURSED,
    CLUTCH,
    MID
}

data class CookedBurstEvent(
    val id: Long,
    val headline: String,
    val subline: String,
    val tone: CookedTone,
    val floatingTokens: List<String>
)

object CookedSlangGenerator {
    fun buildBurst(
        id: Long,
        outcomes: List<DieRollOutcome>,
        zScore: Double
    ): CookedBurstEvent {
        val hasNatOne = outcomes.any { it.value == 1 }
        val hasNatTwentyOrMax = outcomes.any {
            (it.dieType.sides == 20 && it.value == 20) ||
                (it.dieType.sides >= 6 && it.value == it.dieType.sides)
        }
        val seed = abs((id % 997).toInt() + outcomes.sumOf { it.value * 13 })

        return when {
            hasNatOne -> {
                val headlines = listOf(
                    "💀  Bruh.",
                    "-999 AURA",
                    "💀  NAHHH",
                    "COOKED YOURSELF 💀"
                )
                val sublines = listOf(
                    "You did all that for a 1...",
                    "Maybe next time, lil bro.",
                    "All that shaking just to drop a 1 💀",
                    "Negative aura speedrun complete."
                )
                CookedBurstEvent(
                    id = id,
                    headline = headlines[seed % headlines.size],
                    subline = sublines[(seed / 2) % sublines.size],
                    tone = CookedTone.CURSED,
                    floatingTokens = listOf("💀", "-999", "BRUH", "💀", "L", "💀", "-999 AURA")
                )
            }
            zScore <= -0.5 -> {
                val headlines = listOf(
                    "-500 AURA",
                    "💀  TOUGH",
                    "NOT IT BRO"
                )
                val sublines = listOf(
                    "Bro cooked a brick onto the felt.",
                    "Maybe next time, lil bro.",
                    "All that heat for rock-bottom numbers."
                )
                CookedBurstEvent(
                    id = id,
                    headline = headlines[seed % headlines.size],
                    subline = sublines[seed % sublines.size],
                    tone = CookedTone.CURSED,
                    floatingTokens = listOf("💀", "-500", "OOF", "💀", "BRUH", "💀")
                )
            }
            hasNatTwentyOrMax -> {
                val headlines = listOf(
                    "SHEESH  +1000 AURA",
                    "+1000 AURA",
                    "LET HIM COOK",
                    "MAIN CHARACTER ROLL"
                )
                val sublines = listOf(
                    "Whatever you want bro.",
                    "Sheesh, you actually manifested that.",
                    "Tabletop aura completely maxed out.",
                    "Certified clutch energy across the board."
                )
                CookedBurstEvent(
                    id = id,
                    headline = headlines[seed % headlines.size],
                    subline = sublines[(seed / 2) % sublines.size],
                    tone = CookedTone.CLUTCH,
                    floatingTokens = listOf("+1000", "SHEESH", "W", "+1000 AURA", "20", "CLUTCH", "🔥")
                )
            }
            zScore >= 0.45 -> {
                val headlines = listOf(
                    "+500 AURA",
                    "SHEESH",
                    "LET HIM COOK"
                )
                val sublines = listOf(
                    "Whatever you want bro.",
                    "That shake actually had pure heat behind it.",
                    "Clean toss with serious momentum."
                )
                CookedBurstEvent(
                    id = id,
                    headline = headlines[seed % headlines.size],
                    subline = sublines[seed % sublines.size],
                    tone = CookedTone.CLUTCH,
                    floatingTokens = listOf("+500", "SHEESH", "W", "HEAT", "🔥", "+500 AURA")
                )
            }
            else -> {
                val headlines = listOf(
                    "MID AURA",
                    "LUKEWARM CAST",
                    "ALMOST COOKED"
                )
                val sublines = listOf(
                    "All that cardio for an average number.",
                    "Simmered nicely and landed right down the middle.",
                    "Not a 1, not a 20, pure middle ground."
                )
                CookedBurstEvent(
                    id = id,
                    headline = headlines[seed % headlines.size],
                    subline = sublines[seed % sublines.size],
                    tone = CookedTone.MID,
                    floatingTokens = listOf("MID", "~", "OKAY", "50/50", "MEH")
                )
            }
        }
    }
}

@Composable
fun CookedFloatingEffectOverlay(
    event: CookedBurstEvent?,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (event == null) return

    val progress = remember(event.id) { Animatable(0f) }
    val popScale = remember(event.id) { Animatable(0.45f) }

    LaunchedEffect(event.id) {
        launch {
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2900, easing = LinearEasing)
        )
        onFinished(event.id)
    }

    val p = progress.value
    val alpha = when {
        p < 0.12f -> (p / 0.12f).coerceIn(0f, 1f)
        p > 0.72f -> (1f - (p - 0.72f) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    val floatUpDp = -FastOutSlowInEasing.transform(p) * 84f
    val tiltDeg = sin(p * 8f) * 2.5f

    val accentColor = when (event.tone) {
        CookedTone.CURSED -> CoralDanger
        CookedTone.CLUTCH -> CookedAmber
        CookedTone.MID -> PositiveEmerald
    }
    val strokeShadow = Shadow(
        color = Color(0xFF07090D),
        offset = Offset(0f, 5f),
        blurRadius = 10f
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center
    ) {
        // Rising floating tokens fanned out across the tabletop board
        event.floatingTokens.forEachIndexed { idx, token ->
            val angle = -2.5f + idx * (5.0f / (event.floatingTokens.size - 1).coerceAtLeast(1))
            val spreadX = sin(angle) * (64f + idx * 14f) * (0.45f + p * 0.85f)
            val riseY = -cos(angle * 0.45f) * (50f + p * 165f) - (idx % 3) * 24f
            val tokenAlpha = (1f - p * 0.9f).coerceIn(0f, 1f)
            Text(
                text = token,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = strokeShadow
                ),
                color = if (idx % 2 == 0) accentColor else Color.White,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = spreadX.dp.roundToPx(),
                            y = riseY.dp.roundToPx()
                        )
                    }
                    .graphicsLayer {
                        this.alpha = tokenAlpha
                        rotationZ = (idx - 3) * 6f
                    }
            )
        }

        // Main floating typographic callout hovering above the dice board (no pill, no card)
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    translationY = floatUpDp.dp.toPx()
                    scaleX = popScale.value
                    scaleY = popScale.value
                    rotationZ = tiltDeg
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = event.headline,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 32.sp,
                    letterSpacing = 0.6.sp,
                    shadow = strokeShadow
                ),
                color = accentColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = event.subline,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    shadow = strokeShadow
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}
