package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.MagicSchool
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import com.wearos.arcanedungeon.domain.model.RunMemberState
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Player battle actions available on a combat turn.
 */
sealed interface BattleAction {
    data object Attack : BattleAction
    data object Special : BattleAction
    data object Seal : BattleAction
    data class Switch(val targetIndex: Int) : BattleAction
    data class UseElixir(val targetIndex: Int) : BattleAction
}

/**
 * Sequential UI animation and haptic feedback events emitted by a resolved turn.
 */
sealed interface BattleAnimEvent {
    data class PlayerStrike(
        val damage: Int,
        val multiplier: Float,
        val isSpecial: Boolean,
        val school: MagicSchool,
    ) : BattleAnimEvent

    data class EnemyStrike(
        val damage: Int,
        val multiplier: Float,
        val isSpecial: Boolean,
        val school: MagicSchool,
    ) : BattleAnimEvent

    data class SealAttempt(
        val captured: Boolean,
        val pulses: Int = 3,
    ) : BattleAnimEvent

    data class Heal(
        val memberIndex: Int,
        val amount: Int,
    ) : BattleAnimEvent

    data class SwitchMember(
        val newIndex: Int,
    ) : BattleAnimEvent

    data class Victory(
        val xpActive: Int,
        val xpBench: Int,
        val capturedId: String?,
        val infusedDuplicate: Boolean,
        val unlockedCheckpoint: Int?,
    ) : BattleAnimEvent

    data object Defeat : BattleAnimEvent
}

/**
 * Complete immutable outcome of attempting to resolve a single [BattleAction].
 */
data class TurnResolution(
    val accepted: Boolean,
    val saveState: SaveState,
    val events: List<BattleAnimEvent>,
    val runEnded: Boolean,
    val victoryFloorCleared: Int? = null,
)

/**
 * Pure deterministic state machine for turn-based combat, capture, forced switches, and floor progression.
 */
object TurnResolver {
    private const val SEAL_PULSES = 3

    fun isEnemySpecialTelegraphed(enemy: BattleEnemyState): Boolean =
        enemy.chargeCount >= GameBalance.ENEMY_MAX_CHARGES

    fun resolve(
        save: SaveState,
        action: BattleAction,
        catalog: List<CharacterDef>,
        random: Random,
    ): TurnResolution {
        val run = save.activeRun ?: return rejected(save)
        if (run.pendingAltar || run.team.isEmpty() || run.activeIndex !in run.team.indices) {
            return rejected(save)
        }
        val catalogMap = catalog.associateBy { it.id }
        val enemyDef = catalogMap[run.enemy.characterId] ?: return rejected(save)

        if (run.needsForcedSwitch) {
            return resolveForcedSwitch(save, run, action)
        }

        if (run.team[run.activeIndex].characterId !in catalogMap || !isValidNormalAction(run, action)) {
            return rejected(save)
        }

        return when (action) {
            BattleAction.Attack,
            BattleAction.Special,
            -> resolveOffensiveTurn(save, run, action, catalog, catalogMap, enemyDef, random)

            BattleAction.Seal -> resolveSealTurn(save, run, catalog, catalogMap, enemyDef, random)

            is BattleAction.UseElixir -> resolveElixirTurn(save, run, action.targetIndex, catalogMap, enemyDef, random)

            is BattleAction.Switch -> resolveVoluntarySwitchTurn(save, run, action.targetIndex, catalogMap, enemyDef, random)
        }
    }

    private fun resolveForcedSwitch(
        save: SaveState,
        run: ActiveRunState,
        action: BattleAction,
    ): TurnResolution {
        val switchAction = action as? BattleAction.Switch ?: return rejected(save)
        if (!isValidSwitchTarget(run, switchAction.targetIndex)) {
            return rejected(save)
        }
        val updatedRun = run.copy(
            activeIndex = switchAction.targetIndex,
            needsForcedSwitch = false,
        )
        return TurnResolution(
            accepted = true,
            saveState = save.copy(activeRun = updatedRun),
            events = listOf(BattleAnimEvent.SwitchMember(switchAction.targetIndex)),
            runEnded = false,
        )
    }

    private fun resolveOffensiveTurn(
        save: SaveState,
        run: ActiveRunState,
        action: BattleAction,
        catalog: List<CharacterDef>,
        catalogMap: Map<String, CharacterDef>,
        enemyDef: CharacterDef,
        random: Random,
    ): TurnResolution {
        val activeMember = run.team[run.activeIndex]
        val playerDef = catalogMap[activeMember.characterId] ?: return rejected(save)
        val playerStats = memberStats(save, activeMember.characterId, playerDef)
        val enemyStats = AscensionRules.effectiveStats(enemyDef, level = run.enemy.level, bond = 0)
        val events = mutableListOf<BattleAnimEvent>()

        var currentRun = run
        val enemyActsFirst = enemyStats.spd > playerStats.spd

        if (enemyActsFirst) {
            currentRun = applyEnemyStrike(save, currentRun, catalogMap, enemyDef, enemyStats, events, random)
            if (currentRun.team[currentRun.activeIndex].currentHp <= 0) {
                return finishAfterPlayerFaint(save, currentRun, events)
            }
        }

        val (postPlayerRun, strikeEvent) = applyPlayerStrike(
            run = currentRun,
            isSpecial = action is BattleAction.Special,
            playerDef = playerDef,
            playerStats = playerStats,
            enemyDef = enemyDef,
            enemyStats = enemyStats,
            random = random,
        )
        events += strikeEvent
        currentRun = postPlayerRun

        if (currentRun.enemy.currentHp <= 0) {
            return finishVictory(save, currentRun, captured = false, catalog, catalogMap, enemyDef, events, random)
        }

        if (!enemyActsFirst) {
            currentRun = applyEnemyStrike(save, currentRun, catalogMap, enemyDef, enemyStats, events, random)
            if (currentRun.team[currentRun.activeIndex].currentHp <= 0) {
                return finishAfterPlayerFaint(save, currentRun, events)
            }
        }

        return TurnResolution(
            accepted = true,
            saveState = save.copy(activeRun = currentRun),
            events = events,
            runEnded = false,
        )
    }

    private fun resolveSealTurn(
        save: SaveState,
        run: ActiveRunState,
        catalog: List<CharacterDef>,
        catalogMap: Map<String, CharacterDef>,
        enemyDef: CharacterDef,
        random: Random,
    ): TurnResolution {
        val captured = CaptureCalculator.attemptSeal(run.enemy, enemyDef, random)
        val events = mutableListOf<BattleAnimEvent>(
            BattleAnimEvent.SealAttempt(captured = captured, pulses = SEAL_PULSES),
        )
        val afterRuneRun = run.copy(runes = run.runes - 1)

        if (captured) {
            return finishVictory(save, afterRuneRun, captured = true, catalog, catalogMap, enemyDef, events, random)
        }

        val enemyStats = AscensionRules.effectiveStats(enemyDef, level = afterRuneRun.enemy.level, bond = 0)
        val afterEnemyRun = applyEnemyStrike(save, afterRuneRun, catalogMap, enemyDef, enemyStats, events, random)
        if (afterEnemyRun.team[afterEnemyRun.activeIndex].currentHp <= 0) {
            return finishAfterPlayerFaint(save, afterEnemyRun, events)
        }

        return TurnResolution(
            accepted = true,
            saveState = save.copy(activeRun = afterEnemyRun),
            events = events,
            runEnded = false,
        )
    }

    private fun resolveElixirTurn(
        save: SaveState,
        run: ActiveRunState,
        targetIndex: Int,
        catalogMap: Map<String, CharacterDef>,
        enemyDef: CharacterDef,
        random: Random,
    ): TurnResolution {
        val target = run.team[targetIndex]
        val healBudget = (target.maxHp * GameBalance.ELIXIR_HEAL_RATIO).roundToInt().coerceAtLeast(1)
        val newHp = (target.currentHp + healBudget).coerceAtMost(target.maxHp)
        val healedAmount = newHp - target.currentHp

        val updatedTeam = run.team.toMutableList()
        updatedTeam[targetIndex] = target.copy(currentHp = newHp)
        val afterHealRun = run.copy(
            team = updatedTeam,
            elixirs = run.elixirs - 1,
        )
        val events = mutableListOf<BattleAnimEvent>(
            BattleAnimEvent.Heal(memberIndex = targetIndex, amount = healedAmount),
        )

        val enemyStats = AscensionRules.effectiveStats(enemyDef, level = afterHealRun.enemy.level, bond = 0)
        val afterEnemyRun = applyEnemyStrike(save, afterHealRun, catalogMap, enemyDef, enemyStats, events, random)
        if (afterEnemyRun.team[afterEnemyRun.activeIndex].currentHp <= 0) {
            return finishAfterPlayerFaint(save, afterEnemyRun, events)
        }

        return TurnResolution(
            accepted = true,
            saveState = save.copy(activeRun = afterEnemyRun),
            events = events,
            runEnded = false,
        )
    }

    private fun resolveVoluntarySwitchTurn(
        save: SaveState,
        run: ActiveRunState,
        targetIndex: Int,
        catalogMap: Map<String, CharacterDef>,
        enemyDef: CharacterDef,
        random: Random,
    ): TurnResolution {
        if (run.team[targetIndex].characterId !in catalogMap) return rejected(save)
        val switchedRun = run.copy(activeIndex = targetIndex)
        val events = mutableListOf<BattleAnimEvent>(
            BattleAnimEvent.SwitchMember(newIndex = targetIndex),
        )

        val enemyStats = AscensionRules.effectiveStats(enemyDef, level = switchedRun.enemy.level, bond = 0)
        val afterEnemyRun = applyEnemyStrike(save, switchedRun, catalogMap, enemyDef, enemyStats, events, random)
        if (afterEnemyRun.team[afterEnemyRun.activeIndex].currentHp <= 0) {
            return finishAfterPlayerFaint(save, afterEnemyRun, events)
        }

        return TurnResolution(
            accepted = true,
            saveState = save.copy(activeRun = afterEnemyRun),
            events = events,
            runEnded = false,
        )
    }

    private fun applyPlayerStrike(
        run: ActiveRunState,
        isSpecial: Boolean,
        playerDef: CharacterDef,
        playerStats: EffectiveStats,
        enemyDef: CharacterDef,
        enemyStats: EffectiveStats,
        random: Random,
    ): Pair<ActiveRunState, BattleAnimEvent.PlayerStrike> {
        val activeMember = run.team[run.activeIndex]
        val moveMultiplier = if (isSpecial) {
            playerDef.specialMultiplier * rankSpecialBonus(playerStats.rank)
        } else {
            1.0f
        }
        val dmg = DamageCalculator.compute(
            atk = playerStats.atk,
            def = enemyStats.def,
            attackerSchool = playerDef.school,
            defenderSchool = enemyDef.school,
            moveMultiplier = moveMultiplier,
            random = random,
        )
        val nextCharges = if (isSpecial) {
            0
        } else {
            (activeMember.specialCharges + 1).coerceAtMost(GameBalance.MAX_SPECIAL_CHARGES)
        }
        val updatedTeam = run.team.toMutableList()
        updatedTeam[run.activeIndex] = activeMember.copy(specialCharges = nextCharges)

        val updatedRun = run.copy(
            team = updatedTeam,
            enemy = run.enemy.copy(currentHp = (run.enemy.currentHp - dmg.damage).coerceAtLeast(0)),
        )
        val event = BattleAnimEvent.PlayerStrike(
            damage = dmg.damage,
            multiplier = dmg.multiplier,
            isSpecial = isSpecial,
            school = playerDef.school,
        )
        return updatedRun to event
    }

    private fun applyEnemyStrike(
        save: SaveState,
        run: ActiveRunState,
        catalogMap: Map<String, CharacterDef>,
        enemyDef: CharacterDef,
        enemyStats: EffectiveStats,
        events: MutableList<BattleAnimEvent>,
        random: Random,
    ): ActiveRunState {
        val activeMember = run.team[run.activeIndex]
        val playerDef = catalogMap.getValue(activeMember.characterId)
        val playerStats = memberStats(save, activeMember.characterId, playerDef)

        val isSpecial = isEnemySpecialTelegraphed(run.enemy)
        val moveMultiplier = if (isSpecial) {
            enemyDef.specialMultiplier * rankSpecialBonus(enemyStats.rank)
        } else {
            1.0f
        }
        val dmg = DamageCalculator.compute(
            atk = enemyStats.atk,
            def = playerStats.def,
            attackerSchool = enemyDef.school,
            defenderSchool = playerDef.school,
            moveMultiplier = moveMultiplier,
            random = random,
        )

        val updatedTeam = run.team.toMutableList()
        updatedTeam[run.activeIndex] = activeMember.copy(
            currentHp = (activeMember.currentHp - dmg.damage).coerceAtLeast(0),
        )
        val nextChargeCount = if (isSpecial) {
            0
        } else {
            (run.enemy.chargeCount + 1).coerceAtMost(GameBalance.ENEMY_MAX_CHARGES)
        }

        events += BattleAnimEvent.EnemyStrike(
            damage = dmg.damage,
            multiplier = dmg.multiplier,
            isSpecial = isSpecial,
            school = enemyDef.school,
        )

        return run.copy(
            team = updatedTeam,
            enemy = run.enemy.copy(chargeCount = nextChargeCount),
        )
    }

    private fun finishAfterPlayerFaint(
        save: SaveState,
        run: ActiveRunState,
        events: MutableList<BattleAnimEvent>,
    ): TurnResolution {
        val hasLivingTeammate = run.team.any { it.currentHp > 0 }
        return if (hasLivingTeammate) {
            TurnResolution(
                accepted = true,
                saveState = save.copy(activeRun = run.copy(needsForcedSwitch = true)),
                events = events,
                runEnded = false,
            )
        } else {
            events += BattleAnimEvent.Defeat
            TurnResolution(
                accepted = true,
                saveState = save.copy(activeRun = null),
                events = events,
                runEnded = true,
            )
        }
    }

    private fun finishVictory(
        save: SaveState,
        run: ActiveRunState,
        captured: Boolean,
        catalog: List<CharacterDef>,
        catalogMap: Map<String, CharacterDef>,
        enemyDef: CharacterDef,
        events: MutableList<BattleAnimEvent>,
        random: Random,
    ): TurnResolution {
        val baseXp = GameBalance.XP_REWARD_BASE + run.enemy.level * GameBalance.XP_REWARD_PER_LEVEL
        val xpActive = if (run.enemy.isBoss) {
            (baseXp * GameBalance.BOSS_XP_MULTIPLIER).roundToInt()
        } else {
            baseXp
        }
        val xpBench = (xpActive * GameBalance.XP_BENCH_SHARE_RATIO).roundToInt().coerceAtLeast(1)

        val updatedOwned = save.owned.toMutableMap()
        run.team.forEachIndexed { index, member ->
            val reward = if (index == run.activeIndex) xpActive else xpBench
            val existing = updatedOwned[member.characterId]
                ?: OwnedCharacter(characterId = member.characterId, xp = 0, bond = 0)
            updatedOwned[member.characterId] = existing.copy(xp = existing.xp + reward)
        }

        var infusedDuplicate = false
        val enemyId = run.enemy.characterId
        if (captured) {
            val existing = updatedOwned[enemyId]
            if (existing != null) {
                infusedDuplicate = true
                val bonusXp = GameBalance.DUPLICATE_INFUSION_XP_BASE +
                    run.enemy.level * GameBalance.XP_REWARD_PER_LEVEL
                updatedOwned[enemyId] = existing.copy(
                    xp = existing.xp + bonusXp,
                    bond = (existing.bond + 1).coerceAtMost(GameBalance.MAX_BOND_LEVEL),
                )
            } else {
                updatedOwned[enemyId] = OwnedCharacter(
                    characterId = enemyId,
                    xp = AscensionRules.xpRequiredForLevel(run.enemy.level),
                    bond = 0,
                )
            }
        }

        val healedTeam = run.team.map { member ->
            val def = catalogMap[member.characterId] ?: return@map member
            val newStats = AscensionRules.effectiveStats(def, updatedOwned.getValue(member.characterId))
            val maxHpDelta = (newStats.maxHp - member.maxHp).coerceAtLeast(0)
            val updatedHp = if (member.currentHp > 0) {
                val withLevelGain = (member.currentHp + maxHpDelta).coerceAtMost(newStats.maxHp)
                val postFloorHeal = (newStats.maxHp * GameBalance.POST_FLOOR_HEAL_RATIO)
                    .roundToInt()
                    .coerceAtLeast(1)
                (withLevelGain + postFloorHeal).coerceAtMost(newStats.maxHp)
            } else {
                0
            }
            member.copy(currentHp = updatedHp, maxHp = newStats.maxHp)
        }.toMutableList()

        val updatedTeamIds = save.teamIds.toMutableList()
        if (captured && !infusedDuplicate && healedTeam.size < GameBalance.MAX_TEAM_SIZE) {
            val capturedStats = AscensionRules.effectiveStats(enemyDef, updatedOwned.getValue(enemyId))
            healedTeam += RunMemberState(
                characterId = enemyId,
                currentHp = capturedStats.maxHp,
                maxHp = capturedStats.maxHp,
                specialCharges = 0,
            )
            if (enemyId !in updatedTeamIds) {
                updatedTeamIds += enemyId
            }
        }

        val clearedFloor = run.floor
        val candidateCheckpoint = when (clearedFloor) {
            5 -> 6
            10 -> 11
            15 -> 16
            else -> null
        }
        val newlyUnlockedCheckpoint = candidateCheckpoint?.takeIf { it > save.unlockedCheckpointFloor }
        val updatedUnlockedCheckpoint = maxOf(save.unlockedCheckpointFloor, candidateCheckpoint ?: 1)

        val isAltarFloor =
            clearedFloor % GameBalance.BIOME_SIZE_FLOORS == GameBalance.ALTAR_INTERVAL_IN_BIOME ||
                clearedFloor % GameBalance.BIOME_SIZE_FLOORS == 0

        val nextRun = if (isAltarFloor) {
            run.copy(
                team = healedTeam,
                enemy = run.enemy.copy(currentHp = 0),
                pendingAltar = true,
                needsForcedSwitch = false,
            )
        } else {
            val nextFloor = clearedFloor + 1
            run.copy(
                floor = nextFloor,
                team = healedTeam,
                enemy = EncounterGenerator.generate(floor = nextFloor, catalog = catalog, random = random),
                pendingAltar = false,
                needsForcedSwitch = false,
            )
        }

        events += BattleAnimEvent.Victory(
            xpActive = xpActive,
            xpBench = xpBench,
            capturedId = if (captured) enemyId else null,
            infusedDuplicate = infusedDuplicate,
            unlockedCheckpoint = newlyUnlockedCheckpoint,
        )

        val updatedSave = save.copy(
            unlockedCheckpointFloor = updatedUnlockedCheckpoint,
            highestFloorReached = maxOf(save.highestFloorReached, nextRun.floor),
            teamIds = updatedTeamIds,
            owned = updatedOwned,
            activeRun = nextRun,
        )

        return TurnResolution(
            accepted = true,
            saveState = updatedSave,
            events = events,
            runEnded = false,
            victoryFloorCleared = clearedFloor,
        )
    }

    private fun isValidNormalAction(run: ActiveRunState, action: BattleAction): Boolean {
        val activeMember = run.team[run.activeIndex]
        if (activeMember.currentHp <= 0 || run.enemy.currentHp <= 0) return false
        return when (action) {
            BattleAction.Attack -> true
            BattleAction.Special -> activeMember.specialCharges >= GameBalance.MAX_SPECIAL_CHARGES
            BattleAction.Seal -> run.runes > 0 && CaptureCalculator.canAttemptSeal(run.enemy)
            is BattleAction.UseElixir ->
                run.elixirs > 0 && action.targetIndex in run.team.indices && run.team[action.targetIndex].currentHp > 0
            is BattleAction.Switch -> isValidSwitchTarget(run, action.targetIndex)
        }
    }

    private fun isValidSwitchTarget(run: ActiveRunState, targetIndex: Int): Boolean =
        targetIndex in run.team.indices &&
            targetIndex != run.activeIndex &&
            run.team[targetIndex].currentHp > 0

    private fun memberStats(
        save: SaveState,
        characterId: String,
        def: CharacterDef,
    ): EffectiveStats {
        val owned = save.owned[characterId] ?: OwnedCharacter(characterId = characterId, xp = 0, bond = 0)
        return AscensionRules.effectiveStats(def, owned)
    }

    private fun rankSpecialBonus(rank: AscensionRank): Float = when (rank) {
        AscensionRank.NOVICE -> 1.0f
        AscensionRank.ADEPT -> GameBalance.RANK_2_SPECIAL_BONUS
        AscensionRank.ARCHMAGE -> GameBalance.RANK_3_SPECIAL_BONUS
    }

    private fun rejected(save: SaveState): TurnResolution = TurnResolution(
        accepted = false,
        saveState = save,
        events = emptyList(),
        runEnded = false,
        victoryFloorCleared = null,
    )
}
