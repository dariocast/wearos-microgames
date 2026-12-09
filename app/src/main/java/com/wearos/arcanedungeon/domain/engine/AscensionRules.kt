package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Computed battle stats for a character at a given level, ascension rank, and bond.
 */
data class EffectiveStats(
    val maxHp: Int,
    val atk: Int,
    val def: Int,
    val spd: Int,
    val level: Int,
    val rank: AscensionRank,
)

/**
 * Level progression, ascension rank thresholds, and effective stat scaling rules.
 */
object AscensionRules {
    private const val LEVEL_STAT_GROWTH_PER_LEVEL = 0.12f

    fun xpRequiredForLevel(level: Int): Int {
        val clamped = level.coerceIn(1, GameBalance.MAX_LEVEL)
        if (clamped <= 1) return 0
        return (GameBalance.XP_BASE_PER_LEVEL * (clamped - 1).toDouble().pow(GameBalance.XP_LEVEL_EXPONENT.toDouble()))
            .roundToInt()
    }

    fun levelForXp(xp: Int): Int {
        if (xp <= 0) return 1
        for (level in GameBalance.MAX_LEVEL downTo 1) {
            if (xp >= xpRequiredForLevel(level)) {
                return level
            }
        }
        return 1
    }

    fun rankForLevel(level: Int): AscensionRank = when {
        level >= GameBalance.RANK_3_LEVEL -> AscensionRank.ARCHMAGE
        level >= GameBalance.RANK_2_LEVEL -> AscensionRank.ADEPT
        else -> AscensionRank.NOVICE
    }

    fun effectiveStats(def: CharacterDef, level: Int, bond: Int): EffectiveStats {
        val effectiveLevel = level.coerceAtLeast(1)
        val clampedBond = bond.coerceIn(0, GameBalance.MAX_BOND_LEVEL)
        val rank = rankForLevel(effectiveLevel)
        val rankMultiplier = when (rank) {
            AscensionRank.NOVICE -> 1.0f
            AscensionRank.ADEPT -> GameBalance.RANK_2_STAT_MULTIPLIER
            AscensionRank.ARCHMAGE -> GameBalance.RANK_3_STAT_MULTIPLIER
        }
        val levelMultiplier = 1.0f + (effectiveLevel - 1) * LEVEL_STAT_GROWTH_PER_LEVEL
        val bondMultiplier = 1.0f + clampedBond * GameBalance.BOND_BONUS_PER_LEVEL
        val totalMultiplier = levelMultiplier * rankMultiplier * bondMultiplier

        return EffectiveStats(
            maxHp = (def.baseHp * totalMultiplier).roundToInt().coerceAtLeast(1),
            atk = (def.baseAtk * totalMultiplier).roundToInt().coerceAtLeast(1),
            def = (def.baseDef * totalMultiplier).roundToInt().coerceAtLeast(1),
            spd = (def.baseSpd * totalMultiplier).roundToInt().coerceAtLeast(1),
            level = effectiveLevel,
            rank = rank,
        )
    }

    fun effectiveStats(def: CharacterDef, owned: OwnedCharacter): EffectiveStats =
        effectiveStats(def = def, level = levelForXp(owned.xp), bond = owned.bond)
}
