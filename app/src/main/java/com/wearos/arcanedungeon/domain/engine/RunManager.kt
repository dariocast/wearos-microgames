package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import com.wearos.arcanedungeon.domain.model.RunMemberState
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Available one-tap blessings at dungeon Altars.
 */
enum class AltarChoice {
    GAIN_RUNES,
    HEAL_PARTY,
}

/**
 * Manages run lifecycle, starter onboarding, team selection, altars, and checkpoint validation.
 */
object RunManager {
    private val validCheckpoints = setOf(1, 6, 11, 16)

    fun chooseStarter(
        save: SaveState,
        starterId: String,
        catalogMap: Map<String, CharacterDef>,
        random: Random,
    ): SaveState {
        require(starterId in catalogMap) { "Unknown starterId: $starterId" }
        val starterOwned = save.owned[starterId] ?: OwnedCharacter(characterId = starterId, xp = 0, bond = 0)
        val preparedSave = save.copy(
            hasStarter = true,
            unlockedCheckpointFloor = maxOf(save.unlockedCheckpointFloor, 1),
            highestFloorReached = maxOf(save.highestFloorReached, 1),
            teamIds = listOf(starterId),
            owned = save.owned + (starterId to starterOwned),
        )
        return startRun(
            save = preparedSave,
            checkpointFloor = 1,
            catalog = catalogMap.values.toList(),
            random = random,
        )
    }

    fun setTeam(save: SaveState, teamIds: List<String>): SaveState {
        require(teamIds.isNotEmpty()) { "Team must contain at least one character" }
        require(teamIds.size <= GameBalance.MAX_TEAM_SIZE) {
            "Team size cannot exceed ${GameBalance.MAX_TEAM_SIZE}"
        }
        require(teamIds.distinct().size == teamIds.size) { "Team cannot contain duplicate characters" }
        require(teamIds.all { it in save.owned }) { "All team members must be owned" }
        return save.copy(teamIds = teamIds)
    }

    fun startRun(
        save: SaveState,
        checkpointFloor: Int,
        catalog: List<CharacterDef>,
        random: Random,
    ): SaveState {
        require(checkpointFloor in validCheckpoints && checkpointFloor <= save.unlockedCheckpointFloor) {
            "Checkpoint $checkpointFloor is locked or invalid (unlocked=${save.unlockedCheckpointFloor})"
        }
        require(save.teamIds.isNotEmpty()) { "Cannot start a run with an empty team" }
        require(catalog.isNotEmpty()) { "Catalog cannot be empty" }

        val catalogMap = catalog.associateBy { it.id }
        val team = save.teamIds.map { id ->
            val def = requireNotNull(catalogMap[id]) { "Unknown characterId in team: $id" }
            val owned = save.owned[id] ?: OwnedCharacter(characterId = id, xp = 0, bond = 0)
            val stats = AscensionRules.effectiveStats(def, owned)
            RunMemberState(
                characterId = id,
                currentHp = stats.maxHp,
                maxHp = stats.maxHp,
                specialCharges = 0,
            )
        }

        val enemy = EncounterGenerator.generate(floor = checkpointFloor, catalog = catalog, random = random)
        val run = ActiveRunState(
            floor = checkpointFloor,
            startCheckpoint = checkpointFloor,
            team = team,
            activeIndex = 0,
            enemy = enemy,
            runes = GameBalance.STARTING_RUNES,
            elixirs = GameBalance.STARTING_ELIXIRS,
            pendingAltar = false,
            needsForcedSwitch = false,
        )

        return save.copy(
            highestFloorReached = maxOf(save.highestFloorReached, checkpointFloor),
            activeRun = run,
        )
    }

    fun applyAltar(
        save: SaveState,
        choice: AltarChoice,
        catalog: List<CharacterDef>,
        random: Random,
    ): SaveState {
        val run = requireNotNull(save.activeRun) { "Cannot apply altar without an active run" }
        require(run.pendingAltar) { "No pending altar in the active run" }
        require(catalog.isNotEmpty()) { "Catalog cannot be empty" }

        val (updatedTeam, updatedRunes) = when (choice) {
            AltarChoice.GAIN_RUNES -> {
                run.team to (run.runes + GameBalance.ALTAR_BONUS_RUNES)
            }

            AltarChoice.HEAL_PARTY -> {
                val healedTeam = run.team.map { member ->
                    if (member.currentHp > 0) {
                        val healAmount = (member.maxHp * GameBalance.ALTAR_HEAL_RATIO)
                            .roundToInt()
                            .coerceAtLeast(1)
                        member.copy(currentHp = (member.currentHp + healAmount).coerceAtMost(member.maxHp))
                    } else {
                        val reviveHp = (member.maxHp * GameBalance.ALTAR_REVIVE_RATIO)
                            .roundToInt()
                            .coerceAtLeast(1)
                            .coerceAtMost(member.maxHp)
                        member.copy(currentHp = reviveHp)
                    }
                }
                healedTeam to run.runes
            }
        }

        val nextFloor = run.floor + 1
        val nextEnemy = EncounterGenerator.generate(floor = nextFloor, catalog = catalog, random = random)
        val nextRun = run.copy(
            floor = nextFloor,
            team = updatedTeam,
            enemy = nextEnemy,
            runes = updatedRunes,
            pendingAltar = false,
            needsForcedSwitch = false,
        )

        return save.copy(
            highestFloorReached = maxOf(save.highestFloorReached, nextFloor),
            activeRun = nextRun,
        )
    }

    fun retreatFromRun(save: SaveState): SaveState = save.copy(activeRun = null)
}
