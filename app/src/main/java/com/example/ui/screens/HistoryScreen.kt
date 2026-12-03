package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RollHistoryEntity
import com.example.data.local.RollRepository
import com.example.ui.RollcraftUiState
import com.example.ui.RollcraftViewModel
import com.example.ui.theme.CookedAmber
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTabletopTheme
import com.example.ui.theme.PositiveEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    uiState: RollcraftUiState,
    viewModel: RollcraftViewModel,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val history = uiState.sessionHistory
    val stats = uiState.sessionStats

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backgroundBase),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = theme.onSurfacePrimary
                )
                if (history.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.startFreshSession() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("new_session_button")
                    ) {
                        Text(text = stringResource(R.string.history_new_session))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Casino,
                            contentDescription = null,
                            tint = theme.onSurfaceMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.onSurfacePrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.history_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.onSurfaceMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Real computed session summary strip (no fake stats, no 3 icon cards in a row)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.surfaceContainer)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(14.dp))
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatColumn(
                        label = "Session Casts",
                        value = stats.totalCasts.toString(),
                        accent = theme.onSurfacePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.height(36.dp),
                        color = theme.borderColor
                    )
                    val avgDevRounded = (stats.averageDeviation * 10.0).roundToInt() / 10.0
                    val devText = if (avgDevRounded >= 0) "+$avgDevRounded" else "$avgDevRounded"
                    StatColumn(
                        label = "Mean Deviation",
                        value = devText,
                        accent = if (avgDevRounded >= 0) PositiveEmerald else CoralDanger,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.height(36.dp),
                        color = theme.borderColor
                    )
                    StatColumn(
                        label = "High and Low",
                        value = "${stats.highestTotal ?: 0} / ${stats.lowestTotal ?: 0}",
                        accent = theme.primaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (history.size >= 2) {
                    Spacer(modifier = Modifier.height(14.dp))
                    DeviationHistoryChart(
                        history = history,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.6f))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("history_list"),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        RollHistoryRow(entry = item)
                        HorizontalDivider(color = theme.borderColor.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.onSurfaceMuted
        )
    }
}

@Composable
private fun DeviationHistoryChart(
    history: List<RollHistoryEntity>,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val chronological = remember(history) { history.take(24).reversed() }
    val maxZ = remember(chronological) {
        chronological.maxOfOrNull { abs(it.zScore).toFloat() }?.coerceAtLeast(1.5f) ?: 1.5f
    }

    Canvas(modifier = modifier) {
        val midY = size.height * 0.5f
        drawLine(
            color = theme.borderColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.5f
        )

        val count = chronological.size
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceIn(4f, 24.dp.toPx())
        val startX = (size.width - (barWidth * count + gap * (count - 1))) * 0.5f

        chronological.forEachIndexed { idx, entry ->
            val ratio = (entry.zScore.toFloat() / maxZ).coerceIn(-1f, 1f)
            val barH = abs(ratio) * (size.height * 0.44f).coerceAtLeast(3f)
            val x = startX + idx * (barWidth + gap)
            val topY = if (ratio >= 0f) midY - barH else midY
            drawRoundRect(
                color = if (ratio >= 0f) PositiveEmerald else CoralDanger,
                topLeft = Offset(x, topY),
                size = Size(barWidth, barH.coerceAtLeast(3f)),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RollHistoryRow(entry: RollHistoryEntity) {
    val theme = LocalTabletopTheme.current
    val outcomes = remember(entry.individualResultsCsv) {
        RollRepository.parseOutcomesCsv(entry.individualResultsCsv)
    }
    val timeText = remember(entry.timestamp) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestamp))
    }
    val devRounded = (entry.deviation * 10.0).roundToInt() / 10.0
    val devLabel = if (devRounded >= 0) "+$devRounded" else "$devRounded"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = entry.totalValue.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = theme.primaryAccent
                )
                Column {
                    Text(
                        text = entry.diceSpecSummary,
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.onSurfacePrimary
                    )
                    Text(
                        text = "$timeText   Deviation $devLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (devRounded >= 0) PositiveEmerald else CoralDanger
                    )
                }
            }

            if (entry.wasCooked) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, CookedAmber, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Cooked",
                        style = MaterialTheme.typography.labelMedium,
                        color = CookedAmber
                    )
                }
            }
        }

        if (outcomes.size > 1) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                outcomes.forEach { outcome ->
                    Text(
                        text = "${outcome.dieType.label} ${outcome.value}",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.onSurfaceMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(theme.surfaceContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (entry.narratorMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.personaName,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.secondaryAccent
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = entry.narratorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.onSurfaceMuted
                )
            }
        }
    }
}
