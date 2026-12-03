package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.RollHistoryEntity
import com.example.data.local.RollRepository
import com.example.data.local.RollcraftDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.domain.DiceNarrator
import com.example.domain.NarrationResult
import com.example.domain.model.CancelCorner
import com.example.domain.model.DiceFaceFont
import com.example.domain.model.DiceSkin
import com.example.domain.model.DieRollOutcome
import com.example.domain.model.DieType
import com.example.domain.model.DieWeightProfile
import com.example.domain.model.SessionStats
import com.example.domain.model.TabletopTheme
import com.example.domain.model.UserSettings
import com.example.domain.model.WeightBiasMode
import com.example.hardware.DiceHapticEngine
import com.example.hardware.DiceSoundEngine
import com.example.hardware.ShakeSensorMonitor
import com.example.physics.DiceBody
import com.example.physics.DicePhysicsWorld
import com.example.physics.PhysicsEventListener
import com.example.ui.components.CookedBurstEvent
import com.example.ui.components.CookedSlangGenerator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.sqrt

data class RollcraftUiState(
    val settings: UserSettings = UserSettings(),
    val weightProfiles: Map<DieType, DieWeightProfile> = DieType.entries.associateWith { DieWeightProfile(it) },
    val sessionHistory: List<RollHistoryEntity> = emptyList(),
    val sessionStats: SessionStats = SessionStats(),
    val lastOutcomes: List<DieRollOutcome> = emptyList(),
    val lastTotal: Int? = null,
    val lastWasCooked: Boolean = false,
    val lastNarration: NarrationResult? = null,
    val trayDice: List<DieType> = listOf(DieType.D20),
    val isDragging: Boolean = false,
    val isInCancelZone: Boolean = false,
    val isCookedDuringDrag: Boolean = false,
    val cookedBurstEvent: CookedBurstEvent? = null
)

private data class LiveRollBannerState(
    val lastOutcomes: List<DieRollOutcome> = emptyList(),
    val lastTotal: Int? = null,
    val lastWasCooked: Boolean = false,
    val lastNarration: NarrationResult? = null,
    val trayDice: List<DieType> = listOf(DieType.D20),
    val isDragging: Boolean = false,
    val isInCancelZone: Boolean = false,
    val isCookedDuringDrag: Boolean = false,
    val cookedBurstEvent: CookedBurstEvent? = null
)

class RollcraftViewModel(application: Application) : AndroidViewModel(application) {

    private val database = RollcraftDatabase.getInstance(application)
    private val rollRepository = RollRepository(database.rollDao())
    private val prefsRepository = UserPreferencesRepository(application)

    val soundEngine = DiceSoundEngine(application)
    val hapticEngine = DiceHapticEngine(application)
    val shakeSensorMonitor = ShakeSensorMonitor(application)
    val physicsWorld = DicePhysicsWorld()

    private val liveBannerState = MutableStateFlow(LiveRollBannerState())

    private var lastSoundMs = 0L
    private var lastRattleMs = 0L
    private var wasCookedNotified = false

    @OptIn(ExperimentalCoroutinesApi::class)
    private val sessionHistoryFlow = prefsRepository.activeSessionIdFlow.flatMapLatest { sessionId ->
        rollRepository.observeSessionHistory(sessionId)
    }

    private val activeSessionId = prefsRepository.activeSessionIdFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = 1L
    )

    val uiState: StateFlow<RollcraftUiState> = combine(
        prefsRepository.settingsFlow,
        rollRepository.weightProfilesFlow,
        sessionHistoryFlow,
        liveBannerState
    ) { settings, profiles, history, banner ->
        val stats = rollRepository.computeSessionStats(history)
        RollcraftUiState(
            settings = settings,
            weightProfiles = profiles,
            sessionHistory = history,
            sessionStats = stats,
            lastOutcomes = banner.lastOutcomes,
            lastTotal = banner.lastTotal,
            lastWasCooked = banner.lastWasCooked,
            lastNarration = banner.lastNarration,
            trayDice = banner.trayDice,
            isDragging = banner.isDragging,
            isInCancelZone = banner.isInCancelZone,
            isCookedDuringDrag = banner.isCookedDuringDrag,
            cookedBurstEvent = banner.cookedBurstEvent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RollcraftUiState()
    )

    val physicsListener = object : PhysicsEventListener {
        override fun onDieCollision(impactSpeed: Float, avgMass: Float) {
            val now = System.currentTimeMillis()
            if (now - lastSoundMs > 42L) {
                lastSoundMs = now
                val intensity = (impactSpeed / 900f).coerceIn(0.2f, 0.95f)
                if (uiState.value.settings.soundEnabled) {
                    soundEngine.playClack(intensity, avgMass)
                }
                if (uiState.value.settings.hapticsEnabled) {
                    hapticEngine.tapCollision(intensity)
                }
            }
        }

        override fun onTableBounce(impactSpeed: Float, mass: Float) {
            val now = System.currentTimeMillis()
            if (now - lastSoundMs > 55L) {
                lastSoundMs = now
                val intensity = (impactSpeed / 700f).coerceIn(0.2f, 0.9f)
                if (uiState.value.settings.soundEnabled) {
                    soundEngine.playThud(intensity, mass)
                }
                if (uiState.value.settings.hapticsEnabled && impactSpeed > 180f) {
                    hapticEngine.tapLanding(mass)
                }
            }
        }

        override fun onWallBounce(impactSpeed: Float, mass: Float) {
            val now = System.currentTimeMillis()
            if (now - lastSoundMs > 50L) {
                lastSoundMs = now
                val intensity = (impactSpeed / 850f).coerceIn(0.18f, 0.85f)
                if (uiState.value.settings.soundEnabled) {
                    soundEngine.playClack(intensity, mass)
                }
            }
        }

        override fun onAllDiceSettled(bodies: List<DiceBody>, wasCooked: Boolean) {
            handleRollSettled(bodies, wasCooked)
        }
    }

    fun onFaceButtonTapped(dieType: DieType) {
        val state = uiState.value
        val profiles = state.weightProfiles
        val profile = profiles[dieType] ?: DieWeightProfile(dieType)

        if (state.settings.isStackMode) {
            val initial = rollRepository.sampleFaceValue(dieType, profile)
            physicsWorld.addDie(dieType, profile.massMultiplier, initial, maxCount = 8)
        } else {
            val initial = rollRepository.sampleFaceValue(dieType, profile)
            physicsWorld.resetToSingleDie(dieType, profile.massMultiplier, initial)
        }
        syncTrayList()
        launchCurrentTrayRoll()
    }

    fun launchCurrentTrayRoll() {
        val state = uiState.value
        val profiles = state.weightProfiles
        if (state.settings.hapticsEnabled) {
            hapticEngine.tapPickup()
        }
        if (state.settings.soundEnabled) {
            soundEngine.playClack(0.55f, 1.0f)
        }
        physicsWorld.launchAutoRoll(
            outcomesSampler = { type ->
                val profile = profiles[type] ?: DieWeightProfile(type)
                rollRepository.sampleFaceValue(type, profile)
            },
            massLookup = { type ->
                (profiles[type] ?: DieWeightProfile(type)).massMultiplier
            },
            physicsEnabled = state.settings.physicsEnabled
        )
    }

    fun resetTrayToSingle() {
        val firstType = physicsWorld.bodies.firstOrNull()?.dieType ?: DieType.D20
        val profile = uiState.value.weightProfiles[firstType] ?: DieWeightProfile(firstType)
        physicsWorld.resetToSingleDie(firstType, profile.massMultiplier, firstType.sides)
        syncTrayList()
    }

    fun beginDrag(x: Float, y: Float): Boolean {
        val grabbed = physicsWorld.beginDrag(x, y)
        if (grabbed) {
            wasCookedNotified = false
            if (uiState.value.settings.hapticsEnabled) {
                hapticEngine.tapPickup()
            }
            liveBannerState.update {
                it.copy(
                    isDragging = true,
                    isInCancelZone = false,
                    isCookedDuringDrag = false
                )
            }
        }
        return grabbed
    }

    fun updateDrag(
        localX: Float,
        localY: Float,
        rootX: Float,
        rootY: Float,
        rootWidth: Float,
        rootHeight: Float,
        cancelZoneSizePx: Float
    ) {
        physicsWorld.updateDrag(localX, localY)
        val inCancel = physicsWorld.isPointerInCancelCornerRoot(
            corner = uiState.value.settings.cancelCorner,
            rootX = rootX,
            rootY = rootY,
            rootWidth = rootWidth,
            rootHeight = rootHeight,
            zoneSizePx = cancelZoneSizePx
        )
        val wasInCancel = liveBannerState.value.isInCancelZone
        if (inCancel && !wasInCancel && uiState.value.settings.hapticsEnabled) {
            hapticEngine.tapCancelSnap()
        }
        if (inCancel != wasInCancel) {
            liveBannerState.update { it.copy(isInCancelZone = inCancel) }
        }
    }

    fun onHoldShake(intensity: Float, isPhoneShake: Boolean) {
        if (!physicsWorld.isDragging) return
        physicsWorld.triggerHoldShake(intensity, isPhoneShake)
        val now = System.currentTimeMillis()
        if (isPhoneShake && !wasCookedNotified) {
            wasCookedNotified = true
            if (uiState.value.settings.soundEnabled) soundEngine.playCookIgnite()
            if (uiState.value.settings.hapticsEnabled) hapticEngine.tapCookIgnite()
            liveBannerState.update { it.copy(isCookedDuringDrag = true) }
        } else if (now - lastRattleMs > 110L) {
            lastRattleMs = now
            val avgMass = physicsWorld.bodies.map { it.massMultiplier }.average().toFloat()
            if (uiState.value.settings.soundEnabled) soundEngine.playRattle(avgMass)
            if (uiState.value.settings.hapticsEnabled) hapticEngine.tapRattle()
        }
    }

    fun releaseDrag(
        vx: Float,
        vy: Float,
        rootX: Float,
        rootY: Float,
        rootWidth: Float,
        rootHeight: Float,
        cancelZoneSizePx: Float
    ) {
        val state = uiState.value
        val inCancel = physicsWorld.isPointerInCancelCornerRoot(
            corner = state.settings.cancelCorner,
            rootX = rootX,
            rootY = rootY,
            rootWidth = rootWidth,
            rootHeight = rootHeight,
            zoneSizePx = cancelZoneSizePx
        )
        if (inCancel) {
            physicsWorld.cancelDragRestore()
            if (state.settings.hapticsEnabled) hapticEngine.tapCancelSnap()
            liveBannerState.update {
                it.copy(isDragging = false, isInCancelZone = false, isCookedDuringDrag = false)
            }
            return
        }

        val profiles = state.weightProfiles
        liveBannerState.update {
            it.copy(isDragging = false, isInCancelZone = false, isCookedDuringDrag = false)
        }
        physicsWorld.releaseDragAndRoll(
            releaseVx = vx,
            releaseVy = vy,
            outcomesSampler = { type ->
                val profile = profiles[type] ?: DieWeightProfile(type)
                rollRepository.sampleFaceValue(type, profile)
            },
            massLookup = { type ->
                (profiles[type] ?: DieWeightProfile(type)).massMultiplier
            },
            physicsEnabled = state.settings.physicsEnabled
        )
    }

    private fun handleRollSettled(bodies: List<DiceBody>, wasCooked: Boolean) {
        val outcomes = bodies.map { DieRollOutcome(it.dieType, it.targetValue) }
        if (outcomes.isEmpty()) return

        val total = outcomes.sumOf { it.value }
        val expected = outcomes.sumOf { it.dieType.expectedMean }
        val variance = outcomes.sumOf {
            val s = it.dieType.sides
            (s * s - 1) / 12.0
        }
        val stdDev = sqrt(variance).coerceAtLeast(1.0)
        val deviation = total - expected
        val zScore = deviation / stdDev

        val currentState = uiState.value
        val narration = DiceNarrator.narrateRoll(
            outcomes = outcomes,
            total = total,
            expectedAverage = expected,
            zScore = zScore,
            wasCooked = wasCooked,
            priorStats = currentState.sessionStats
        )

        val hasCritMax = outcomes.any { it.dieType.sides >= 6 && it.value == it.dieType.sides }
        if (hasCritMax) {
            if (currentState.settings.soundEnabled) soundEngine.playCritChime()
            if (currentState.settings.hapticsEnabled) hapticEngine.tapCriticalMax()
        } else {
            val avgMass = bodies.map { it.massMultiplier }.average().toFloat()
            if (currentState.settings.hapticsEnabled) hapticEngine.tapLanding(avgMass)
        }

        val cookedBurst = if (wasCooked) {
            CookedSlangGenerator.buildBurst(
                id = System.currentTimeMillis(),
                outcomes = outcomes,
                zScore = zScore
            )
        } else null

        liveBannerState.update {
            it.copy(
                lastOutcomes = outcomes,
                lastTotal = total,
                lastWasCooked = wasCooked,
                lastNarration = narration,
                cookedBurstEvent = cookedBurst ?: it.cookedBurstEvent
            )
        }

        val summary = outcomes.groupBy { it.dieType }
            .entries
            .sortedBy { it.key.sides }
            .joinToString(" + ") { "${it.value.size}${it.key.label}" }

        viewModelScope.launch {
            rollRepository.saveRoll(
                RollHistoryEntity(
                    sessionId = activeSessionId.value,
                    diceSpecSummary = summary,
                    individualResultsCsv = RollRepository.formatOutcomesCsv(outcomes),
                    totalValue = total,
                    expectedAverage = expected,
                    deviation = deviation,
                    zScore = zScore,
                    wasCooked = wasCooked,
                    personaName = narration.personaName,
                    narratorMessage = narration.message
                )
            )
        }
    }

    fun clearCookedBurst(eventId: Long) {
        liveBannerState.update {
            if (it.cookedBurstEvent?.id == eventId) it.copy(cookedBurstEvent = null) else it
        }
    }

    private fun syncTrayList() {
        liveBannerState.update {
            it.copy(trayDice = physicsWorld.bodies.map { b -> b.dieType })
        }
    }

    // Settings & Workshop updates
    fun setSkin(skin: DiceSkin) = viewModelScope.launch { prefsRepository.setSkin(skin) }
    fun setFaceFont(font: DiceFaceFont) = viewModelScope.launch { prefsRepository.setFaceFont(font) }
    fun setTheme(theme: TabletopTheme) = viewModelScope.launch { prefsRepository.setTheme(theme) }
    fun setPhysicsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setPhysicsEnabled(enabled) }
    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setSoundEnabled(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setHapticsEnabled(enabled) }
    fun setNarratorEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setNarratorEnabled(enabled) }
    fun setCancelCorner(corner: CancelCorner) = viewModelScope.launch { prefsRepository.setCancelCorner(corner) }
    fun setStackMode(stackMode: Boolean) = viewModelScope.launch { prefsRepository.setStackMode(stackMode) }

    fun updateWeightProfile(
        dieType: DieType,
        massMultiplier: Float,
        biasMode: WeightBiasMode,
        biasStrength: Float
    ) {
        viewModelScope.launch {
            rollRepository.saveWeightProfile(
                DieWeightProfile(
                    dieType = dieType,
                    massMultiplier = massMultiplier.coerceIn(0.5f, 2.0f),
                    biasMode = biasMode,
                    biasStrength = biasStrength.coerceIn(0f, 1f)
                )
            )
            physicsWorld.setDiceMasses { type ->
                if (type == dieType) massMultiplier else (uiState.value.weightProfiles[type]?.massMultiplier ?: 1.0f)
            }
        }
    }

    fun resetAllWeightProfiles() {
        viewModelScope.launch {
            rollRepository.resetAllWeightProfiles()
            physicsWorld.setDiceMasses { 1.0f }
        }
    }

    fun startFreshSession() {
        viewModelScope.launch {
            prefsRepository.startNewSession()
            liveBannerState.update {
                it.copy(
                    lastOutcomes = emptyList(),
                    lastTotal = null,
                    lastWasCooked = false,
                    lastNarration = null
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
