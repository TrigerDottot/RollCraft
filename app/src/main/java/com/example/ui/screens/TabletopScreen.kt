package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.model.CancelCorner
import com.example.domain.model.DieType
import com.example.ui.RollcraftUiState
import com.example.ui.RollcraftViewModel
import com.example.ui.components.CookedFloatingEffectOverlay
import com.example.ui.components.drawPolyhedralDie
import com.example.ui.theme.CookedAmber
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CoralDangerSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTabletopTheme
import com.example.ui.theme.loadTypeface
import com.example.ui.theme.toComposeFontFamily
import kotlin.math.hypot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabletopScreen(
    uiState: RollcraftUiState,
    viewModel: RollcraftViewModel,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val settings = uiState.settings

    val faceTypeface = remember(settings.selectedFaceFont) {
        settings.selectedFaceFont.loadTypeface(context)
    }
    val faceFontFamily = remember(settings.selectedFaceFont) {
        settings.selectedFaceFont.toComposeFontFamily()
    }

    var frameCounter by remember { mutableLongStateOf(0L) }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var arenaOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    val cancelZoneSizePx = with(density) { 108.dp.toPx() }

    // Drive smooth 60-120fps physics simulation loop
    LaunchedEffect(settings.physicsEnabled) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
            lastNanos = now
            viewModel.physicsWorld.step(dt, settings.physicsEnabled, viewModel.physicsListener)
            elapsedSec = now / 16_000_000L
            frameCounter++
        }
    }

    // Listen to physical accelerometer shake while user drags dice to ignite Cooked visual effects
    LaunchedEffect(uiState.isDragging) {
        if (uiState.isDragging) {
            viewModel.shakeSensorMonitor.observeDeviceShakeEvents().collect { mag ->
                viewModel.onHoldShake(intensity = (mag / 10f).coerceIn(0.8f, 2.2f), isPhoneShake = true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backgroundBase)
            .onGloballyPositioned { coords ->
                rootOriginInWindow = coords.positionInRoot()
                rootSize = coords.size
            }
    ) {
        // Textured tabletop felt/wood surface
        if (theme.textureRes != null) {
            Image(
                painter = painterResource(id = theme.textureRes),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.55f
            )
        } else {
            // Subtle architectural blueprint grid for Cobalt Foundry
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 48.dp.toPx()
                val lineColor = theme.borderColor.copy(alpha = 0.28f)
                var x = step
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp)
        ) {
            // Top Result Display + Living Narrator Commentary (Open Canvas, no card wrapper)
            TopResultHeader(
                uiState = uiState,
                faceFontFamily = faceFontFamily,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Interactive Physics Tabletop Arena
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 1.dp,
                        color = theme.borderColor.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .background(theme.backgroundBase.copy(alpha = 0.25f))
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val dieRadiusPx = with(density) {
                    val baseDp = if (maxWidth > 520.dp) 46.dp else 38.dp
                    baseDp.toPx()
                }

                LaunchedEffect(widthPx, heightPx, dieRadiusPx) {
                    viewModel.physicsWorld.updateArenaSize(widthPx, heightPx, dieRadiusPx)
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            arenaOriginInWindow = coords.positionInRoot()
                        }
                        .testTag("physics_tabletop_canvas")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val grabbed = viewModel.beginDrag(down.position.x, down.position.y)
                                if (!grabbed) return@awaitEachGesture

                                down.consume()
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)

                                var prevDx = 0f
                                var prevDy = 0f
                                var lastPos = down.position

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    val arenaOffset = arenaOriginInWindow - rootOriginInWindow
                                    if (change == null || !change.pressed) {
                                        if (change != null) {
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            lastPos = change.position
                                        }
                                        val vel = velocityTracker.calculateVelocity()
                                        val rootX = arenaOffset.x + lastPos.x
                                        val rootY = arenaOffset.y + lastPos.y
                                        viewModel.releaseDrag(
                                            vx = vel.x,
                                            vy = vel.y,
                                            rootX = rootX,
                                            rootY = rootY,
                                            rootWidth = rootSize.width.toFloat(),
                                            rootHeight = rootSize.height.toFloat(),
                                            cancelZoneSizePx = cancelZoneSizePx
                                        )
                                        break
                                    }

                                    change.consume()
                                    val pos = change.position
                                    val dx = pos.x - lastPos.x
                                    val dy = pos.y - lastPos.y
                                    lastPos = pos

                                    velocityTracker.addPosition(change.uptimeMillis, pos)
                                    val rootX = arenaOffset.x + pos.x
                                    val rootY = arenaOffset.y + pos.y
                                    viewModel.updateDrag(
                                        localX = pos.x,
                                        localY = pos.y,
                                        rootX = rootX,
                                        rootY = rootY,
                                        rootWidth = rootSize.width.toFloat(),
                                        rootHeight = rootSize.height.toFloat(),
                                        cancelZoneSizePx = cancelZoneSizePx
                                    )

                                    // Detect vigorous back-and-forth shake while holding
                                    val stepDist = hypot(dx, dy)
                                    val dot = dx * prevDx + dy * prevDy
                                    if (stepDist > 14f && dot < -140f) {
                                        viewModel.onHoldShake(
                                            intensity = (stepDist / 26f).coerceIn(0.6f, 1.8f),
                                            isPhoneShake = false
                                        )
                                    }
                                    if (stepDist > 4f) {
                                        prevDx = dx
                                        prevDy = dy
                                    }
                                }
                            }
                        }
                ) {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameCounter
                    val timeSec = (elapsedSec * 16f) / 1000f
                    val bodies = viewModel.physicsWorld.bodies
                    for (i in bodies.indices) {
                        drawPolyhedralDie(
                            body = bodies[i],
                            skin = settings.selectedSkin,
                            typeface = faceTypeface,
                            timeSec = timeSec
                        )
                    }
                }

                // Floating kinetic slang effect hovering above the dice board after a cooked roll
                CookedFloatingEffectOverlay(
                    event = uiState.cookedBurstEvent,
                    onFinished = { eventId -> viewModel.clearCookedBurst(eventId) },
                    modifier = Modifier.fillMaxSize()
                )

                // Bottom status guide during drag
                if (uiState.isDragging) {
                    val hintText = if (uiState.isCookedDuringDrag) {
                        "Cooked heat primed for release"
                    } else {
                        stringResource(R.string.tabletop_drag_hint)
                    }
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.isCookedDuringDrag) CookedAmber else theme.onSurfaceMuted,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.backgroundBase.copy(alpha = 0.78f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tray Control Bar (Mode switch + active tray formula + Roll Tray / Reset)
            TrayControlBar(
                uiState = uiState,
                onToggleStackMode = { viewModel.setStackMode(!settings.isStackMode) },
                onRollTray = { viewModel.launchCurrentTrayRoll() },
                onResetTray = { viewModel.resetTrayToSingle() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Instant Face-Count Auto-Roll Buttons (no arrows on buttons!)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DieType.entries) { dieType ->
                    val isSelected = uiState.trayDice.contains(dieType)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) theme.primaryAccent else theme.surfaceContainer
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) theme.primaryAccent else theme.borderColor,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { viewModel.onFaceButtonTapped(dieType) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("die_button_${dieType.label}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dieType.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color(0xFF101318) else theme.onSurfacePrimary
                        )
                    }
                }
            }
        }

        // Cancel X placed outside the dice frame at the outer corners of the tabletop screen
        if (uiState.isDragging) {
            val cornerAlignment = when (settings.cancelCorner) {
                CancelCorner.TOP_LEFT -> Alignment.TopStart
                CancelCorner.TOP_RIGHT -> Alignment.TopEnd
                CancelCorner.BOTTOM_LEFT -> Alignment.BottomStart
                CancelCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
            }
            val activeCancel = uiState.isInCancelZone
            Box(
                modifier = Modifier
                    .align(cornerAlignment)
                    .zIndex(10f)
                    .padding(12.dp)
                    .size(if (activeCancel) 78.dp else 66.dp)
                    .clip(CircleShape)
                    .background(
                        if (activeCancel) CoralDanger else CoralDangerSurface.copy(alpha = 0.94f)
                    )
                    .border(
                        width = if (activeCancel) 2.5.dp else 1.5.dp,
                        color = if (activeCancel) Color.White else CoralDanger,
                        shape = CircleShape
                    )
                    .testTag("cancel_roll_corner"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.tabletop_cancel_label),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopResultHeader(
    uiState: RollcraftUiState,
    faceFontFamily: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val total = uiState.lastTotal
    val outcomes = uiState.lastOutcomes

    Column(modifier = modifier) {
        if (total == null) {
            Text(
                text = stringResource(R.string.tabletop_ready_title),
                style = MaterialTheme.typography.headlineMedium,
                color = theme.onSurfacePrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.tabletop_ready_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = theme.onSurfaceMuted
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Prominent Total / Single Result
                Column(modifier = Modifier.testTag("top_roll_total")) {
                    Text(
                        text = if (outcomes.size > 1) {
                            stringResource(R.string.tabletop_total_label)
                        } else {
                            outcomes.firstOrNull()?.dieType?.label ?: stringResource(R.string.tabletop_single_label)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.onSurfaceMuted
                    )
                    Text(
                        text = total.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = faceFontFamily),
                        color = theme.primaryAccent
                    )
                }

                // Individual results prominently beside Total when rolling multiple dice
                if (outcomes.size > 1) {
                    FlowRow(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("individual_outcomes_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        outcomes.forEach { outcome ->
                            val isMax = outcome.dieType.sides >= 6 && outcome.value == outcome.dieType.sides
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.surfaceContainer)
                                    .border(
                                        width = 1.dp,
                                        color = if (isMax) theme.primaryAccent else theme.borderColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = outcome.dieType.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.onSurfaceMuted
                                )
                                Text(
                                    text = outcome.value.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = if (isMax) theme.primaryAccent else theme.onSurfacePrimary
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (uiState.lastWasCooked) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, CookedAmber, RoundedCornerShape(8.dp))
                            .background(CookedAmber.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tabletop_cooked_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = CookedAmber
                        )
                    }
                }
            }

            if (uiState.settings.narratorEnabled && uiState.lastNarration != null) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))
                Column(modifier = Modifier.testTag("narrator_banner")) {
                    Text(
                        text = uiState.lastNarration.personaName,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.secondaryAccent
                    )
                    Text(
                        text = uiState.lastNarration.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.onSurfacePrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TrayControlBar(
    uiState: RollcraftUiState,
    onToggleStackMode: () -> Unit,
    onRollTray: () -> Unit,
    onResetTray: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalTabletopTheme.current
    val traySummary = remember(uiState.trayDice) {
        uiState.trayDice.groupBy { it }
            .entries
            .sortedBy { it.key.sides }
            .joinToString(" + ") { "${it.value.size}${it.key.label}" }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Stack vs Single mode toggle
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(theme.surfaceContainer)
                .border(
                    width = 1.dp,
                    color = if (uiState.settings.isStackMode) theme.secondaryAccent else theme.borderColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onToggleStackMode)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("mode_toggle_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Layers,
                contentDescription = "Toggle multi-die stack mode",
                tint = if (uiState.settings.isStackMode) theme.secondaryAccent else theme.onSurfaceMuted,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (uiState.settings.isStackMode) {
                    stringResource(R.string.tabletop_mode_stack)
                } else {
                    stringResource(R.string.tabletop_mode_single)
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (uiState.settings.isStackMode) theme.secondaryAccent else theme.onSurfacePrimary
            )
        }

        Text(
            text = traySummary,
            style = MaterialTheme.typography.labelMedium,
            color = theme.onSurfaceMuted,
            modifier = Modifier.weight(1f)
        )

        if (uiState.trayDice.size > 1) {
            OutlinedButton(
                onClick = onResetTray,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reset_tray_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.tabletop_clear_extra),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Button(
            onClick = onRollTray,
            colors = ButtonDefaults.buttonColors(
                containerColor = theme.primaryAccent,
                contentColor = Color(0xFF101318)
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("roll_tray_button")
        ) {
            Text(
                text = stringResource(R.string.tabletop_roll_all),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
