package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CharacterDef
import kotlin.random.Random

/**
 * Generates deterministic floor encounters for structured biomes (1..15) and Endless Abyss (16+).
 */
object EncounterGenerator {
    private const val TOTAL_STRUCTURED_FLOORS = GameBalance.BIOME_SIZE_FLOORS * 3
    private const val ABYSS_BONUS_LEVEL_DIVISOR = 5

    fun generate(floor: Int, catalog: List<CharacterDef>, random: Random): BattleEnemyState {
        require(catalog.isNotEmpty()) { "Catalog cannot be empty" }

        val safeFloor = floor.coerceAtLeast(1)
        val isBossFloor = safeFloor % GameBalance.BIOME_SIZE_FLOORS == 0
        val mappedFloor = ((safeFloor - 1) % TOTAL_STRUCTURED_FLOORS) + 1

        val candidates = if (isBossFloor) {
            catalog.filter { it.isBoss && mappedFloor in it.minFloor..it.maxFloor }
                .ifEmpty { catalog.filter { it.isBoss } }
                .ifEmpty { catalog }
        } else {
            catalog.filter { !it.isBoss && mappedFloor in it.minFloor..it.maxFloor }
                .ifEmpty { catalog.filter { !it.isBoss } }
                .ifEmpty { catalog }
        }

        val chosen = candidates[random.nextInt(candidates.size)]
        val enemyLevel = if (safeFloor <= TOTAL_STRUCTURED_FLOORS) {
            safeFloor
        } else {
            safeFloor + (safeFloor - TOTAL_STRUCTURED_FLOORS) / ABYSS_BONUS_LEVEL_DIVISOR
        }
        val stats = AscensionRules.effectiveStats(chosen, level = enemyLevel, bond = 0)

        return BattleEnemyState(
            characterId = chosen.id,
            level = enemyLevel,
            currentHp = stats.maxHp,
            maxHp = stats.maxHp,
            chargeCount = 0,
            isBoss = chosen.isBoss,
        )
    }
}
