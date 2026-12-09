package com.wearos.arcanedungeon.data

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlinx.serialization.json.Json

/**
 * Encodes and safely decodes [SaveState] JSON, handling corruption, schema mismatches,
 * and character IDs removed from the bundled catalog.
 */
object SaveStateCodec {
    private const val CURRENT_SCHEMA_VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(state: SaveState): String = json.encodeToString(state)

    fun decodeOrDefault(raw: String?, validCharacterIds: Set<String>): SaveState {
        if (raw.isNullOrBlank()) return SaveState()

        val decoded = try {
            json.decodeFromString<SaveState>(raw)
        } catch (_: Exception) {
            return SaveState()
        }

        if (decoded.schemaVersion != CURRENT_SCHEMA_VERSION) {
            return SaveState()
        }

        val prunedOwned = decoded.owned.filter { (key, value) ->
            key in validCharacterIds && value.characterId == key
        }

        val prunedTeamIds = decoded.teamIds
            .asSequence()
            .filter { it in validCharacterIds && it in prunedOwned }
            .distinct()
            .take(GameBalance.MAX_TEAM_SIZE)
            .toList()

        val validActiveRun = sanitizeActiveRun(decoded.activeRun, validCharacterIds)
        val consistentHasStarter = decoded.hasStarter && prunedOwned.isNotEmpty() && prunedTeamIds.isNotEmpty()

        return decoded.copy(
            hasStarter = consistentHasStarter,
            unlockedCheckpointFloor = decoded.unlockedCheckpointFloor.coerceAtLeast(1),
            highestFloorReached = decoded.highestFloorReached.coerceAtLeast(1),
            teamIds = prunedTeamIds,
            owned = prunedOwned,
            activeRun = validActiveRun,
        )
    }

    private fun sanitizeActiveRun(
        run: ActiveRunState?,
        validCharacterIds: Set<String>,
    ): ActiveRunState? {
        if (run == null) return null
        if (run.team.isEmpty()) return null
        if (run.activeIndex !in run.team.indices) return null
        if (run.team.any { it.characterId !in validCharacterIds }) return null
        if (run.enemy.characterId !in validCharacterIds) return null
        return run
    }
}
