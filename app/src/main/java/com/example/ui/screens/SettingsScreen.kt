package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CancelCorner
import com.example.ui.RollcraftUiState
import com.example.ui.RollcraftViewModel
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.LocalTabletopTheme

@Composable
fun SettingsScreen(
    uiState: RollcraftUiState,
    viewModel: RollcraftViewModel,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val settings = uiState.settings
    val scrollState = rememberScrollState()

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
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = theme.onSurfacePrimary
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.settings_tactile_heading),
                style = MaterialTheme.typography.titleLarge,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            SettingToggleRow(
                title = "Physics Simulation",
                subtitle = "Bounce, spin, and elastic die collisions across the felt",
                checked = settings.physicsEnabled,
                onCheckedChange = viewModel::setPhysicsEnabled,
                testTag = "toggle_physics"
            )
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))

            SettingToggleRow(
                title = "Sound Cues",
                subtitle = "Tactile dice clacks, felt thuds, and shake rattles",
                checked = settings.soundEnabled,
                onCheckedChange = viewModel::setSoundEnabled,
                testTag = "toggle_sound"
            )
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))

            SettingToggleRow(
                title = "Haptic Feedback",
                subtitle = "Vibration pulses on pickup, collisions, and roll landings",
                checked = settings.hapticsEnabled,
                onCheckedChange = viewModel::setHapticsEnabled,
                testTag = "toggle_haptics"
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.65f))
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.settings_narrator_heading),
                style = MaterialTheme.typography.titleLarge,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            SettingToggleRow(
                title = "Session Persona Commentary",
                subtitle = "Switch off for an uninterrupted distraction-free tabletop view",
                checked = settings.narratorEnabled,
                onCheckedChange = viewModel::setNarratorEnabled,
                testTag = "toggle_narrator"
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.65f))
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.settings_cancel_corner_heading),
                style = MaterialTheme.typography.titleLarge,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose which corner holds the cancel target while dragging dice",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.onSurfaceMuted
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Visual 2x2 tabletop corner selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.surfaceContainer)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CornerSelectorTile(
                        corner = CancelCorner.TOP_LEFT,
                        selected = settings.cancelCorner == CancelCorner.TOP_LEFT,
                        onSelect = { viewModel.setCancelCorner(CancelCorner.TOP_LEFT) },
                        modifier = Modifier.weight(1f)
                    )
                    CornerSelectorTile(
                        corner = CancelCorner.TOP_RIGHT,
                        selected = settings.cancelCorner == CancelCorner.TOP_RIGHT,
                        onSelect = { viewModel.setCancelCorner(CancelCorner.TOP_RIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CornerSelectorTile(
                        corner = CancelCorner.BOTTOM_LEFT,
                        selected = settings.cancelCorner == CancelCorner.BOTTOM_LEFT,
                        onSelect = { viewModel.setCancelCorner(CancelCorner.BOTTOM_LEFT) },
                        modifier = Modifier.weight(1f)
                    )
                    CornerSelectorTile(
                        corner = CancelCorner.BOTTOM_RIGHT,
                        selected = settings.cancelCorner == CancelCorner.BOTTOM_RIGHT,
                        onSelect = { viewModel.setCancelCorner(CancelCorner.BOTTOM_RIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val theme = LocalTabletopTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.onSurfaceMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = theme.backgroundBase,
                checkedTrackColor = theme.primaryAccent
            )
        )
    }
}

@Composable
private fun CornerSelectorTile(
    corner: CancelCorner,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) theme.surfaceElevated else theme.backgroundBase)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) CoralDanger else theme.borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag("cancel_corner_${corner.name}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (selected) CoralDanger else theme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = if (selected) Color.White else theme.onSurfaceMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = corner.displayName,
            style = MaterialTheme.typography.labelLarge,
            color = theme.onSurfacePrimary
        )
    }
}
