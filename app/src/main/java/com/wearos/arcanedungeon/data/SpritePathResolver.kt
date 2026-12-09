package com.wearos.arcanedungeon.data

import com.wearos.arcanedungeon.domain.model.AscensionRank

/**
 * Resolves asset paths for character sprites across ascension ranks with fallback to lower ranks.
 */
object SpritePathResolver {
    fun candidatePaths(spriteBase: String, rank: AscensionRank): List<String> = when (rank) {
        AscensionRank.ARCHMAGE -> listOf(
            "sprites/${spriteBase}_r3.png",
            "sprites/${spriteBase}_r2.png",
            "sprites/${spriteBase}.png",
        )
        AscensionRank.ADEPT -> listOf(
            "sprites/${spriteBase}_r2.png",
            "sprites/${spriteBase}.png",
        )
        AscensionRank.NOVICE -> listOf(
            "sprites/${spriteBase}.png",
        )
    }

    fun resolveExisting(
        spriteBase: String,
        rank: AscensionRank,
        exists: (String) -> Boolean,
    ): String? = candidatePaths(spriteBase, rank).firstOrNull(exists)
}
