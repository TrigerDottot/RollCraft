package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DiceFaceFont
import com.example.domain.model.DiceSkin
import com.example.domain.model.DieType
import com.example.domain.model.DieWeightProfile
import com.example.domain.model.TabletopTheme
import com.example.domain.model.WeightBiasMode
import com.example.physics.DiceBody
import com.example.ui.RollcraftUiState
import com.example.ui.RollcraftViewModel
import com.example.ui.components.drawPolyhedralDie
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTabletopTheme
import com.example.ui.theme.loadTypeface
import com.example.ui.theme.toComposeFontFamily
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkshopScreen(
    uiState: RollcraftUiState,
    viewModel: RollcraftViewModel,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val settings = uiState.settings
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var selectedWeightDie by remember { mutableStateOf(DieType.D20) }
    val activeProfile = uiState.weightProfiles[selectedWeightDie] ?: DieWeightProfile(selectedWeightDie)

    val previewTypeface = remember(settings.selectedFaceFont) {
        settings.selectedFaceFont.loadTypeface(context)
    }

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
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.workshop_title),
                style = MaterialTheme.typography.headlineMedium,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Live Die Material & Typography Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(theme.surfaceContainer)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(18.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val d20Preview = DiceBody(
                        id = 100L,
                        dieType = DieType.D20,
                        x = size.width * 0.34f,
                        y = size.height * 0.52f,
                        radius = size.height * 0.34f,
                        currentValue = 20,
                        targetValue = 20,
                        angleDeg = -8f
                    )
                    val d6Preview = DiceBody(
                        id = 101L,
                        dieType = DieType.D6,
                        x = size.width * 0.66f,
                        y = size.height * 0.52f,
                        radius = size.height * 0.31f,
                        currentValue = 6,
                        targetValue = 6,
                        angleDeg = 12f
                    )
                    drawPolyhedralDie(d20Preview, settings.selectedSkin, previewTypeface, 0f)
                    drawPolyhedralDie(d6Preview, settings.selectedSkin, previewTypeface, 0f)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Dice Material Skins
            Text(
                text = stringResource(R.string.workshop_skins_heading),
                style = MaterialTheme.typography.titleLarge,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DiceSkin.entries.forEach { skin ->
                    val selected = settings.selectedSkin == skin
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) theme.surfaceElevated else theme.surfaceContainer
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) theme.primaryAccent else theme.borderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.setSkin(skin) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("skin_option_${skin.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(skin.facePrimary)
                                .border(2.dp, skin.bevelColor, CircleShape)
                        )
                        Text(
                            text = skin.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.onSurfacePrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.55f))
            Spacer(modifier = Modifier.height(20.dp))

            // Face Typography
            Text(
                text = stringResource(R.string.workshop_fonts_heading),
                style = MaterialTheme.typography.titleLarge,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            DiceFaceFont.entries.forEachIndexed { index, font ->
                val selected = settings.selectedFaceFont == font
                val sampleFamily = remember(font) { font.toComposeFontFamily() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) theme.surfaceElevated else theme.backgroundBase
                        )
                        .clickable { viewModel.setFaceFont(font) }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("font_option_${font.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = font.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) theme.primaryAccent else theme.onSurfacePrimary
                        )
                        Text(
                            text = font.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.onSurfaceMuted
                        )
                    }
                    Text(
                        text = "20  8  12",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = sampleFamily),
                        color = if (selected) theme.primaryAccent else theme.onSurfacePrimary
                    )
                }
                if (index < DiceFaceFont.entries.lastIndex) {
                    HorizontalDivider(color = theme.borderColor.copy(alpha = 0.35f))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.55f))
            Spacer(modifier = Modifier.height(20.dp))

            // Tabletop Surface Themes
            Text(
                text = stringResource(R.string.workshop_themes_heading),
                style = MaterialTheme.typography.titleLarge,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TabletopTheme.entries.forEach { surfaceTheme ->
                    val selected = settings.selectedTheme == surfaceTheme
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(surfaceTheme.surfaceContainer)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) surfaceTheme.primaryAccent else theme.borderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.setTheme(surfaceTheme) }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("theme_option_${surfaceTheme.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(surfaceTheme.backgroundBase)
                                .border(2.dp, surfaceTheme.primaryAccent, CircleShape)
                        )
                        Text(
                            text = surfaceTheme.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = surfaceTheme.onSurfacePrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.55f))
            Spacer(modifier = Modifier.height(20.dp))

            // Per-Die Weight Profiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.workshop_weights_heading),
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.onSurfacePrimary
                )
                OutlinedButton(
                    onClick = { viewModel.resetAllWeightProfiles() },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(text = "Reset All")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DieType.entries) { dieType ->
                    val isSelected = selectedWeightDie == dieType
                    val profile = uiState.weightProfiles[dieType]
                    val isCustomized = profile != null &&
                        (abs(profile.massMultiplier - 1f) > 0.05f ||
                            profile.biasMode != WeightBiasMode.BALANCED)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) theme.primaryAccent else theme.surfaceContainer
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    isSelected -> theme.primaryAccent
                                    isCustomized -> theme.secondaryAccent
                                    else -> theme.borderColor
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedWeightDie = dieType }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("weight_die_tab_${dieType.label}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dieType.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) theme.backgroundBase else theme.onSurfacePrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Mass Slider for selected die type
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${selectedWeightDie.label} Physical Mass",
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.onSurfacePrimary
                )
                Text(
                    text = "${((activeProfile.massMultiplier * 10).roundToInt() / 10.0)}x (${activeProfile.massLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.primaryAccent
                )
            }
            Slider(
                value = activeProfile.massMultiplier,
                onValueChange = { newMass ->
                    viewModel.updateWeightProfile(
                        dieType = selectedWeightDie,
                        massMultiplier = newMass,
                        biasMode = activeProfile.biasMode,
                        biasStrength = activeProfile.biasStrength
                    )
                },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = theme.primaryAccent,
                    activeTrackColor = theme.primaryAccent
                ),
                modifier = Modifier.testTag("mass_slider_${selectedWeightDie.label}")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Balance Bias Mode Selector
            Text(
                text = "${selectedWeightDie.label} Face Balance Profile",
                style = MaterialTheme.typography.titleMedium,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeightBiasMode.entries.forEach { mode ->
                    val selected = activeProfile.biasMode == mode
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) theme.secondaryAccent else theme.surfaceContainer
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) theme.secondaryAccent else theme.borderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                val nextStrength = if (mode == WeightBiasMode.BALANCED) {
                                    0f
                                } else if (activeProfile.biasStrength < 0.1f) {
                                    0.45f
                                } else {
                                    activeProfile.biasStrength
                                }
                                viewModel.updateWeightProfile(
                                    dieType = selectedWeightDie,
                                    massMultiplier = activeProfile.massMultiplier,
                                    biasMode = mode,
                                    biasStrength = nextStrength
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("bias_mode_${mode.name}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) theme.backgroundBase else theme.onSurfacePrimary
                        )
                    }
                }
            }

            if (activeProfile.biasMode != WeightBiasMode.BALANCED) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeProfile.biasMode.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.onSurfaceMuted
                    )
                    Text(
                        text = "${(activeProfile.biasStrength * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = theme.secondaryAccent
                    )
                }
                Slider(
                    value = activeProfile.biasStrength,
                    onValueChange = { newStrength ->
                        viewModel.updateWeightProfile(
                            dieType = selectedWeightDie,
                            massMultiplier = activeProfile.massMultiplier,
                            biasMode = activeProfile.biasMode,
                            biasStrength = newStrength
                        )
                    },
                    valueRange = 0.05f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.secondaryAccent,
                        activeTrackColor = theme.secondaryAccent
                    ),
                    modifier = Modifier.testTag("bias_strength_slider")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Face Weight Distribution Chart
            WeightDistributionBars(
                profile = activeProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.surfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WeightDistributionBars(
    profile: DieWeightProfile,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val sides = profile.dieType.sides.coerceAtMost(20)
    val mid = (sides + 1) / 2.0
    val halfSpan = ((sides - 1) / 2.0).coerceAtLeast(1.0)
    val strength = profile.biasStrength * 2.8f

    val weights = remember(profile) {
        List(sides) { idx ->
            val face = idx + 1
            val pos = (face - mid) / halfSpan
            when (profile.biasMode) {
                WeightBiasMode.BALANCED -> 1.0
                WeightBiasMode.HIGH_TILT -> exp(pos * strength)
                WeightBiasMode.LOW_TILT -> exp(-pos * strength)
                WeightBiasMode.EXTREMES -> exp(abs(pos).pow(1.4) * strength)
                WeightBiasMode.CENTER_HEAVY -> exp(-abs(pos).pow(1.4) * strength)
            }
        }
    }
    val maxW = (weights.maxOrNull() ?: 1.0).coerceAtLeast(0.001)

    Canvas(modifier = modifier) {
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (sides - 1)) / sides).coerceAtLeast(3f)
        weights.forEachIndexed { idx, w ->
            val h = ((w / maxW).toFloat() * size.height).coerceIn(4f, size.height)
            val x = idx * (barWidth + gap)
            val y = size.height - h
            drawRoundRect(
                color = if (profile.biasMode == WeightBiasMode.BALANCED) {
                    theme.primaryAccent.copy(alpha = 0.72f)
                } else {
                    theme.secondaryAccent
                },
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}
