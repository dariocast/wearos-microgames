package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.MagicSchool
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Outcome of a single damage calculation including elemental multiplier and critical hit flag.
 */
data class DamageResult(
    val damage: Int,
    val multiplier: Float,
    val isCritical: Boolean,
)

/**
 * Deterministic combat damage calculator using attack/defense stats, type chart, variance, and crits.
 */
object DamageCalculator {
    private const val ATK_WEIGHT = 1.2f
    private const val DEF_WEIGHT = 0.5f

    fun compute(
        atk: Int,
        def: Int,
        attackerSchool: MagicSchool,
        defenderSchool: MagicSchool,
        moveMultiplier: Float,
        random: Random,
    ): DamageResult {
        val typeMultiplier = TypeChart.multiplier(attackerSchool, defenderSchool)
        val variance = GameBalance.BASE_DAMAGE_VARIANCE_MIN +
            random.nextFloat() * (GameBalance.BASE_DAMAGE_VARIANCE_MAX - GameBalance.BASE_DAMAGE_VARIANCE_MIN)
        val isCritical = random.nextFloat() < GameBalance.CRIT_CHANCE
        val critMultiplier = if (isCritical) GameBalance.CRIT_MULTIPLIER else 1.0f

        val rawBase = (atk * ATK_WEIGHT - def * DEF_WEIGHT).coerceAtLeast(1.0f)
        val scaled = rawBase * typeMultiplier * moveMultiplier * variance * critMultiplier
        val damage = scaled.roundToInt().coerceAtLeast(GameBalance.MIN_DAMAGE)

        return DamageResult(
            damage = damage,
            multiplier = typeMultiplier,
            isCritical = isCritical,
        )
    }
}
