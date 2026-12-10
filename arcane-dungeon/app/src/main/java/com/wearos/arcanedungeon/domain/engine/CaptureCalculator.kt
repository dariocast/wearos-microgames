package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.Rarity
import kotlin.random.Random

/**
 * Seal / capture eligibility and probability calculator for enemy encounters.
 */
object CaptureCalculator {
    private const val MIN_SEAL_PROBABILITY = 0.05f
    private const val MAX_SEAL_PROBABILITY = 0.95f
    private const val MISSING_HP_BONUS_WEIGHT = 0.45f

    fun canAttemptSeal(enemy: BattleEnemyState): Boolean {
        if (enemy.currentHp <= 0 || enemy.maxHp <= 0) return false
        if (!enemy.isBoss) return true
        val hpRatio = enemy.currentHp.toFloat() / enemy.maxHp.toFloat()
        return hpRatio <= GameBalance.BOSS_CAPTURE_HP_THRESHOLD
    }

    fun sealProbability(enemy: BattleEnemyState, def: CharacterDef): Float {
        val baseRate = when (def.rarity) {
            Rarity.STARTER, Rarity.COMMON -> GameBalance.BASE_CAPTURE_RATE_COMMON
            Rarity.UNCOMMON -> GameBalance.BASE_CAPTURE_RATE_UNCOMMON
            Rarity.RARE -> GameBalance.BASE_CAPTURE_RATE_RARE
            Rarity.BOSS -> GameBalance.BASE_CAPTURE_RATE_BOSS
        }
        val safeMaxHp = enemy.maxHp.coerceAtLeast(1)
        val hpRatio = (enemy.currentHp.toFloat() / safeMaxHp.toFloat()).coerceIn(0f, 1f)
        val missingHpRatio = 1f - hpRatio
        return (baseRate + missingHpRatio * MISSING_HP_BONUS_WEIGHT)
            .coerceIn(MIN_SEAL_PROBABILITY, MAX_SEAL_PROBABILITY)
    }

    fun attemptSeal(enemy: BattleEnemyState, def: CharacterDef, random: Random): Boolean {
        if (!canAttemptSeal(enemy)) return false
        return random.nextFloat() < sealProbability(enemy, def)
    }
}
