package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.MagicSchool

/**
 * Elemental effectiveness matrix for the 5 magic schools.
 *
 * Cycle: FLAME > NATURE > STORM > FROST > FLAME.
 * SHADOW is super-effective against SHADOW and neutral against all elemental schools.
 */
object TypeChart {
    private val strongAgainst = mapOf(
        MagicSchool.FLAME to MagicSchool.NATURE,
        MagicSchool.NATURE to MagicSchool.STORM,
        MagicSchool.STORM to MagicSchool.FROST,
        MagicSchool.FROST to MagicSchool.FLAME,
    )

    fun multiplier(attacker: MagicSchool, defender: MagicSchool): Float = when {
        attacker == MagicSchool.SHADOW && defender == MagicSchool.SHADOW ->
            GameBalance.TYPE_EFFECTIVE_MULTIPLIER

        attacker == MagicSchool.SHADOW || defender == MagicSchool.SHADOW ->
            GameBalance.TYPE_NEUTRAL_MULTIPLIER

        strongAgainst[attacker] == defender ->
            GameBalance.TYPE_EFFECTIVE_MULTIPLIER

        strongAgainst[defender] == attacker ->
            GameBalance.TYPE_RESISTED_MULTIPLIER

        else ->
            GameBalance.TYPE_NEUTRAL_MULTIPLIER
    }
}
