package com.wearos.arcanedungeon.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wearos.arcanedungeon.data.SaveStore
import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.engine.AltarChoice
import com.wearos.arcanedungeon.domain.engine.AscensionRules
import com.wearos.arcanedungeon.domain.engine.BattleAction
import com.wearos.arcanedungeon.domain.engine.BattleAnimEvent
import com.wearos.arcanedungeon.domain.engine.RunManager
import com.wearos.arcanedungeon.domain.engine.TurnResolution
import com.wearos.arcanedungeon.domain.engine.TurnResolver
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.MagicSchool
import com.wearos.arcanedungeon.domain.model.SaveState
import com.wearos.arcanedungeon.ui.haptics.BattleHaptics
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.random.Random

/**
 * Navigation destination resolved at app launch from persisted [SaveState].
 */
enum class StartDestination(val route: String) {
    TUTORIAL(Routes.TUTORIAL),
    STARTER(Routes.STARTER),
    BASE_CAMP(Routes.CAMP),
    BATTLE(Routes.BATTLE),
}

/**
 * Route constants for Wear OS `SwipeDismissableNavHost`.
 */
object Routes {
    const val TUTORIAL = "tutorial"
    const val GUIDE = "guide"
    const val STARTER = "starter"
    const val CAMP = "camp"
    const val TEAM = "team"
    const val GRIMOIRE = "grimoire"
    const val BATTLE = "battle"
}

/**
 * Transient combat popups, capture banners, and defeat summary surfaced to the UI.
 */
sealed interface UiOverlayMessage {
    data class DamagePopup(
        val id: Long,
        val targetIsEnemy: Boolean,
        val amount: Int,
        val multiplier: Float,
        val isSpecial: Boolean,
        val school: MagicSchool,
    ) : UiOverlayMessage

    data class HealPopup(
        val id: Long,
        val memberIndex: Int,
        val amount: Int,
    ) : UiOverlayMessage

    data class SealFeedback(
        val id: Long,
        val pulseIndex: Int,
        val finished: Boolean,
        val captured: Boolean,
        val enemyName: String,
    ) : UiOverlayMessage

    data class CaptureBanner(
        val id: Long,
        val characterName: String,
        val infusedDuplicate: Boolean,
        val level: Int,
    ) : UiOverlayMessage

    data class VictoryBanner(
        val id: Long,
        val xpActive: Int,
        val leveledUpTo: Int? = null,
        val newRank: AscensionRank? = null,
    ) : UiOverlayMessage

    data class DefeatSummary(
        val floorReached: Int,
        val unlockedCheckpoint: Int,
    ) : UiOverlayMessage
}

/**
 * Immutable UI state consumed by all 6 Wear OS screens.
 */
data class GameUiState(
    val isLoaded: Boolean = false,
    val catalog: List<CharacterDef> = emptyList(),
    val catalogMap: Map<String, CharacterDef> = emptyMap(),
    val save: SaveState = SaveState(),
    val startDestination: StartDestination = StartDestination.STARTER,
    val isAnimating: Boolean = false,
    val activeBattleRun: ActiveRunState? = null,
    val overlayMessage: UiOverlayMessage? = null,
    val playerLunging: Boolean = false,
    val enemyLunging: Boolean = false,
    val playerShaking: Boolean = false,
    val enemyShaking: Boolean = false,
    val hitFlashSchool: MagicSchool? = null,
    val hitFlashOnEnemy: Boolean = false,
    val sealPulseStep: Int = 0,
)

/**
 * Coordinates game progression, turn resolution, immediate persistence, and battle animations.
 */
class GameViewModel(
    private val saveStore: SaveStore,
    private val catalogLoader: suspend () -> List<CharacterDef>,
    private val haptics: BattleHaptics? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var messageSequence = 0L

    init {
        viewModelScope.launch {
            val loadedCatalog = withContext(ioDispatcher) { catalogLoader() }
            val catalogMap = loadedCatalog.associateBy { it.id }
            _uiState.update { it.copy(catalog = loadedCatalog, catalogMap = catalogMap) }

            saveStore.saveFlow.collect { loadedSave ->
                _uiState.update { state ->
                    if (!state.isLoaded) {
                        state.copy(
                            isLoaded = true,
                            save = loadedSave,
                            activeBattleRun = loadedSave.activeRun,
                            startDestination = resolveStartDestination(loadedSave),
                        )
                    } else if (state.isAnimating) {
                        state.copy(save = loadedSave)
                    } else {
                        state.copy(
                            save = loadedSave,
                            activeBattleRun = loadedSave.activeRun,
                        )
                    }
                }
            }
        }
    }

    fun completeTutorial() {
        val current = _uiState.value
        if (!current.isLoaded || current.save.hasSeenTutorial) return
        commitImmediateSave(current.save.copy(hasSeenTutorial = true))
    }

    fun chooseStarter(starterId: String) {
        val current = _uiState.value
        if (!current.isLoaded || current.isAnimating || current.save.hasStarter) return
        if (starterId !in current.catalogMap) return

        val updated = RunManager.chooseStarter(
            save = current.save,
            starterId = starterId,
            catalogMap = current.catalogMap,
            random = random,
        )
        commitImmediateSave(updated)
    }

    fun startRun(checkpointFloor: Int) {
        val current = _uiState.value
        if (!current.isLoaded || current.isAnimating || !current.save.hasStarter) return

        val updated = runCatching {
            RunManager.startRun(
                save = current.save,
                checkpointFloor = checkpointFloor,
                catalog = current.catalog,
                random = random,
            )
        }.getOrNull() ?: return

        commitImmediateSave(updated)
    }

    fun submitBattleAction(action: BattleAction) {
        val current = _uiState.value
        if (!current.isLoaded || current.isAnimating) return

        val resolution = TurnResolver.resolve(
            save = current.save,
            action = action,
            catalog = current.catalog,
            random = random,
        )
        if (!resolution.accepted) return

        val previousSave = current.save
        val previousRun = current.activeBattleRun ?: current.save.activeRun
        _uiState.update {
            it.copy(
                isAnimating = true,
                save = resolution.saveState,
            )
        }

        viewModelScope.launch {
            playTurnSequence(
                previousSave = previousSave,
                previousRun = previousRun,
                resolution = resolution,
                catalogMap = current.catalogMap,
            )
        }
    }

    fun applyAltarChoice(choice: AltarChoice) {
        val current = _uiState.value
        val activeRun = current.save.activeRun ?: return
        if (!current.isLoaded || current.isAnimating || !activeRun.pendingAltar) return

        val updated = RunManager.applyAltar(
            save = current.save,
            choice = choice,
            catalog = current.catalog,
            random = random,
        )
        commitImmediateSave(updated)
    }

    fun retreatFromRun() {
        val current = _uiState.value
        if (!current.isLoaded || current.isAnimating || current.save.activeRun == null) return

        val updated = RunManager.retreatFromRun(current.save)
        commitImmediateSave(updated)
    }

    fun swapTeamSlot(slotIndex: Int, characterId: String) {
        val current = _uiState.value
        if (!current.isLoaded || current.isAnimating) return
        val save = current.save
        if (characterId !in save.owned || save.activeRun != null) return

        val currentTeam = save.teamIds.toMutableList()
        val existingIndex = currentTeam.indexOf(characterId)
        val updatedTeam = when {
            existingIndex >= 0 && slotIndex in currentTeam.indices -> {
                if (existingIndex == slotIndex) return
                val replaced = currentTeam[slotIndex]
                currentTeam[slotIndex] = characterId
                currentTeam[existingIndex] = replaced
                currentTeam
            }
            existingIndex >= 0 -> return
            slotIndex in currentTeam.indices -> {
                currentTeam[slotIndex] = characterId
                currentTeam
            }
            slotIndex == currentTeam.size && currentTeam.size < GameBalance.MAX_TEAM_SIZE -> {
                currentTeam += characterId
                currentTeam
            }
            else -> return
        }

        val updated = RunManager.setTeam(save, updatedTeam)
        commitImmediateSave(updated)
    }

    fun consumeSummaryBanner() {
        _uiState.update { state ->
            if (state.overlayMessage != null) state.copy(overlayMessage = null) else state
        }
    }

    private fun commitImmediateSave(updated: SaveState) {
        _uiState.update {
            it.copy(
                save = updated,
                activeBattleRun = updated.activeRun,
                overlayMessage = null,
            )
        }
        viewModelScope.launch {
            saveSafely(updated)
        }
    }

    private suspend fun saveSafely(state: SaveState) {
        try {
            saveStore.save(state)
        } catch (_: IOException) {
            // Preserve in-memory progression and prevent viewModelScope crash on transient disk failure.
        }
    }

    private suspend fun playTurnSequence(
        previousSave: SaveState,
        previousRun: ActiveRunState?,
        resolution: TurnResolution,
        catalogMap: Map<String, CharacterDef>,
    ) {
        var displayRun = previousRun
        var terminalOverlay: UiOverlayMessage? = null
        val activeCharId = previousRun?.team?.getOrNull(previousRun.activeIndex)?.characterId
        val previousOwned = activeCharId?.let { previousSave.owned[it] }
        val previousLevel = previousOwned?.let { AscensionRules.levelForXp(it.xp) } ?: 1
        val previousRank = AscensionRules.rankForLevel(previousLevel)

        try {
            saveSafely(resolution.saveState)
            for (event in resolution.events) {
                when (event) {
                    is BattleAnimEvent.PlayerStrike -> {
                        displayRun = displayRun?.let { applyPlayerStrikePreview(it, event) }
                        if (event.multiplier >= GameBalance.TYPE_EFFECTIVE_MULTIPLIER) {
                            haptics?.hitSuperEffective()
                        } else {
                            haptics?.hitNormal()
                        }
                        _uiState.update {
                            it.copy(
                                activeBattleRun = displayRun,
                                playerLunging = true,
                                enemyShaking = true,
                                hitFlashSchool = event.school,
                                hitFlashOnEnemy = true,
                                overlayMessage = UiOverlayMessage.DamagePopup(
                                    id = nextMessageId(),
                                    targetIsEnemy = true,
                                    amount = event.damage,
                                    multiplier = event.multiplier,
                                    isSpecial = event.isSpecial,
                                    school = event.school,
                                ),
                            )
                        }
                        delay(STRIKE_ANIM_MS)
                        _uiState.update {
                            it.copy(
                                playerLunging = false,
                                enemyLunging = false,
                                playerShaking = false,
                                enemyShaking = false,
                                hitFlashSchool = null,
                            )
                        }
                        delay(INTER_STRIKE_PAUSE_MS)
                    }

                    is BattleAnimEvent.EnemyStrike -> {
                        displayRun = displayRun?.let { applyEnemyStrikePreview(it, event) }
                        haptics?.hitTaken()
                        _uiState.update {
                            it.copy(
                                activeBattleRun = displayRun,
                                enemyLunging = true,
                                playerShaking = true,
                                hitFlashSchool = event.school,
                                hitFlashOnEnemy = false,
                                overlayMessage = UiOverlayMessage.DamagePopup(
                                    id = nextMessageId(),
                                    targetIsEnemy = false,
                                    amount = event.damage,
                                    multiplier = event.multiplier,
                                    isSpecial = event.isSpecial,
                                    school = event.school,
                                ),
                            )
                        }
                        delay(STRIKE_ANIM_MS)
                        _uiState.update {
                            it.copy(
                                enemyLunging = false,
                                playerShaking = false,
                                hitFlashSchool = null,
                            )
                        }
                        delay(INTER_STRIKE_PAUSE_MS)
                    }

                    is BattleAnimEvent.SealAttempt -> {
                        displayRun = displayRun?.let { it.copy(runes = (it.runes - 1).coerceAtLeast(0)) }
                        val enemyName = displayRun?.enemy?.characterId
                            ?.let { catalogMap[it]?.name ?: it }
                            .orEmpty()
                        val msgId = nextMessageId()

                        coroutineScope {
                            launch { haptics?.playSealSequence(event.captured) }
                            for (pulse in 1..event.pulses) {
                                _uiState.update {
                                    it.copy(
                                        activeBattleRun = displayRun,
                                        sealPulseStep = pulse,
                                        overlayMessage = UiOverlayMessage.SealFeedback(
                                            id = msgId,
                                            pulseIndex = pulse,
                                            finished = false,
                                            captured = event.captured,
                                            enemyName = enemyName,
                                        ),
                                    )
                                }
                                delay(SEAL_PULSE_MS)
                            }
                        }

                        _uiState.update {
                            it.copy(
                                sealPulseStep = 0,
                                overlayMessage = UiOverlayMessage.SealFeedback(
                                    id = msgId,
                                    pulseIndex = event.pulses,
                                    finished = true,
                                    captured = event.captured,
                                    enemyName = enemyName,
                                ),
                            )
                        }
                        delay(SEAL_OUTCOME_MS)
                    }

                    is BattleAnimEvent.Heal -> {
                        displayRun = displayRun?.let { run ->
                            val updatedTeam = run.team.toMutableList()
                            if (event.memberIndex in updatedTeam.indices) {
                                val target = updatedTeam[event.memberIndex]
                                updatedTeam[event.memberIndex] = target.copy(
                                    currentHp = (target.currentHp + event.amount).coerceAtMost(target.maxHp),
                                )
                            }
                            run.copy(
                                team = updatedTeam,
                                elixirs = (run.elixirs - 1).coerceAtLeast(0),
                            )
                        }
                        _uiState.update {
                            it.copy(
                                activeBattleRun = displayRun,
                                overlayMessage = UiOverlayMessage.HealPopup(
                                    id = nextMessageId(),
                                    memberIndex = event.memberIndex,
                                    amount = event.amount,
                                ),
                            )
                        }
                        delay(HEAL_ANIM_MS)
                    }

                    is BattleAnimEvent.SwitchMember -> {
                        displayRun = displayRun?.copy(
                            activeIndex = event.newIndex,
                            needsForcedSwitch = false,
                        )
                        _uiState.update { it.copy(activeBattleRun = displayRun) }
                        delay(SWITCH_ANIM_MS)
                    }

                    is BattleAnimEvent.Victory -> {
                        if (event.capturedId != null) {
                            val name = catalogMap[event.capturedId]?.name ?: event.capturedId
                            val banner = UiOverlayMessage.CaptureBanner(
                                id = nextMessageId(),
                                characterName = name,
                                infusedDuplicate = event.infusedDuplicate,
                                level = displayRun?.enemy?.level ?: 1,
                            )
                            _uiState.update { it.copy(overlayMessage = banner) }
                            delay(CAPTURE_BANNER_MS)
                        }
                        val afterOwned = activeCharId?.let { resolution.saveState.owned[it] }
                        val afterLevel = afterOwned?.let { AscensionRules.levelForXp(it.xp) } ?: previousLevel
                        val afterRank = AscensionRules.rankForLevel(afterLevel)
                        val leveledUp = afterLevel > previousLevel
                        if (leveledUp) {
                            haptics?.hitSuperEffective()
                        }
                        val victoryBanner = UiOverlayMessage.VictoryBanner(
                            id = nextMessageId(),
                            xpActive = event.xpActive,
                            leveledUpTo = if (leveledUp) afterLevel else null,
                            newRank = if (leveledUp && afterRank != previousRank) afterRank else null,
                        )
                        _uiState.update { it.copy(overlayMessage = victoryBanner) }
                        delay(if (leveledUp) LEVEL_UP_BANNER_MS else XP_BANNER_MS)
                    }

                    BattleAnimEvent.Defeat -> {
                        terminalOverlay = UiOverlayMessage.DefeatSummary(
                            floorReached = previousRun?.floor ?: resolution.saveState.highestFloorReached,
                            unlockedCheckpoint = resolution.saveState.unlockedCheckpointFloor,
                        )
                    }
                }
            }
        } finally {
            _uiState.update {
                it.copy(
                    isAnimating = false,
                    save = resolution.saveState,
                    activeBattleRun = resolution.saveState.activeRun,
                    playerLunging = false,
                    enemyLunging = false,
                    playerShaking = false,
                    enemyShaking = false,
                    hitFlashSchool = null,
                    sealPulseStep = 0,
                    overlayMessage = terminalOverlay,
                )
            }
        }
    }

    private fun applyPlayerStrikePreview(
        run: ActiveRunState,
        event: BattleAnimEvent.PlayerStrike,
    ): ActiveRunState {
        val updatedTeam = run.team.toMutableList()
        if (run.activeIndex in updatedTeam.indices) {
            val active = updatedTeam[run.activeIndex]
            val nextCharges = if (event.isSpecial) {
                0
            } else {
                (active.specialCharges + 1).coerceAtMost(GameBalance.MAX_SPECIAL_CHARGES)
            }
            updatedTeam[run.activeIndex] = active.copy(specialCharges = nextCharges)
        }
        return run.copy(
            team = updatedTeam,
            enemy = run.enemy.copy(currentHp = (run.enemy.currentHp - event.damage).coerceAtLeast(0)),
        )
    }

    private fun applyEnemyStrikePreview(
        run: ActiveRunState,
        event: BattleAnimEvent.EnemyStrike,
    ): ActiveRunState {
        val updatedTeam = run.team.toMutableList()
        if (run.activeIndex in updatedTeam.indices) {
            val active = updatedTeam[run.activeIndex]
            updatedTeam[run.activeIndex] = active.copy(
                currentHp = (active.currentHp - event.damage).coerceAtLeast(0),
            )
        }
        val nextCharges = if (event.isSpecial) {
            0
        } else {
            (run.enemy.chargeCount + 1).coerceAtMost(GameBalance.ENEMY_MAX_CHARGES)
        }
        return run.copy(
            team = updatedTeam,
            enemy = run.enemy.copy(chargeCount = nextCharges),
        )
    }

    private fun nextMessageId(): Long = ++messageSequence

    companion object {
        private const val STRIKE_ANIM_MS = 420L
        private const val INTER_STRIKE_PAUSE_MS = 140L
        private const val SEAL_PULSE_MS = 450L
        private const val SEAL_OUTCOME_MS = 380L
        private const val HEAL_ANIM_MS = 420L
        private const val SWITCH_ANIM_MS = 180L
        private const val CAPTURE_BANNER_MS = 850L
        private const val XP_BANNER_MS = 520L
        private const val LEVEL_UP_BANNER_MS = 900L

        fun resolveStartDestination(save: SaveState): StartDestination = when {
            !save.hasSeenTutorial -> StartDestination.TUTORIAL
            !save.hasStarter -> StartDestination.STARTER
            save.activeRun != null -> StartDestination.BATTLE
            else -> StartDestination.BASE_CAMP
        }

        fun postTutorialRoute(save: SaveState): String = when {
            !save.hasStarter -> Routes.STARTER
            save.activeRun != null -> Routes.BATTLE
            else -> Routes.CAMP
        }

        fun factory(
            saveStore: SaveStore,
            catalogLoader: suspend () -> List<CharacterDef>,
            haptics: BattleHaptics?,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GameViewModel(
                    saveStore = saveStore,
                    catalogLoader = catalogLoader,
                    haptics = haptics,
                ) as T
            }
        }
    }
}
