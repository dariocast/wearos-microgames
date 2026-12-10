package com.wearos.arcanedungeon.data

import com.wearos.arcanedungeon.domain.model.AscensionRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpritePathResolverTest {
    @Test
    fun candidatePathsOrderMatchesRankHierarchy() {
        assertEquals(
            listOf(
                "sprites/ember_apprentice_r3.png",
                "sprites/ember_apprentice_r2.png",
                "sprites/ember_apprentice.png",
            ),
            SpritePathResolver.candidatePaths("ember_apprentice", AscensionRank.ARCHMAGE),
        )

        assertEquals(
            listOf(
                "sprites/ember_apprentice_r2.png",
                "sprites/ember_apprentice.png",
            ),
            SpritePathResolver.candidatePaths("ember_apprentice", AscensionRank.ADEPT),
        )

        assertEquals(
            listOf("sprites/ember_apprentice.png"),
            SpritePathResolver.candidatePaths("ember_apprentice", AscensionRank.NOVICE),
        )
    }

    @Test
    fun resolveExistingFallsBackToLowerRankSpriteOrNullWhenNoneExist() {
        val onlyBase = setOf("sprites/living_tome.png")
        assertEquals(
            "sprites/living_tome.png",
            SpritePathResolver.resolveExisting("living_tome", AscensionRank.ARCHMAGE) { it in onlyBase },
        )

        val withRank2AndBase = setOf("sprites/living_tome_r2.png", "sprites/living_tome.png")
        assertEquals(
            "sprites/living_tome_r2.png",
            SpritePathResolver.resolveExisting("living_tome", AscensionRank.ARCHMAGE) { it in withRank2AndBase },
        )

        val withAll = setOf(
            "sprites/living_tome_r3.png",
            "sprites/living_tome_r2.png",
            "sprites/living_tome.png",
        )
        assertEquals(
            "sprites/living_tome_r3.png",
            SpritePathResolver.resolveExisting("living_tome", AscensionRank.ARCHMAGE) { it in withAll },
        )

        assertNull(
            SpritePathResolver.resolveExisting("missing_unit", AscensionRank.ARCHMAGE) { false },
        )
    }
}
