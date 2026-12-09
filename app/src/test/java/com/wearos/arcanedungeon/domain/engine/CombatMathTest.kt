package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.MagicSchool
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import com.wearos.arcanedungeon.domain.model.Rarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CombatMathTest {

    private fun testChar(
        id: String = "test_char",
        school: MagicSchool = MagicSchool.FLAME,
        rarity: Rarity = Rarity.COMMON,
        baseHp: Int = 30,
        baseAtk: Int = 10,
        baseDef: Int = 8,
        baseSpd: Int = 7,
        specialMultiplier: Float = 1.85f,
        isBoss: Boolean = rarity == Rarity.BOSS,
    ) = CharacterDef(
        id = id,
        name = "Test",
        school = school,
        rarity = rarity,
        spriteBase = id,
        baseHp = baseHp,
        baseAtk = baseAtk,
        baseDef = baseDef,
        baseSpd = baseSpd,
        basicMoveName = "Basic",
        specialMoveName = "Special",
        specialMultiplier = specialMultiplier,
        minFloor = 1,
        maxFloor = 5,
        isBoss = isBoss,
        lore = "Lore",
    )

    @Test
    fun typeChartEffectiveResistedAndShadowMatchups() {
        assertEquals(1.5f, TypeChart.multiplier(MagicSchool.FLAME, MagicSchool.NATURE), 0.0001f)
        assertEquals(1.5f, TypeChart.multiplier(MagicSchool.NATURE, MagicSchool.STORM), 0.0001f)
        assertEquals(1.5f, TypeChart.multiplier(MagicSchool.STORM, MagicSchool.FROST), 0.0001f)
        assertEquals(1.5f, TypeChart.multiplier(MagicSchool.FROST, MagicSchool.FLAME), 0.0001f)

        assertEquals(0.7f, TypeChart.multiplier(MagicSchool.NATURE, MagicSchool.FLAME), 0.0001f)
        assertEquals(0.7f, TypeChart.multiplier(MagicSchool.STORM, MagicSchool.NATURE), 0.0001f)
        assertEquals(0.7f, TypeChart.multiplier(MagicSchool.FROST, MagicSchool.STORM), 0.0001f)
        assertEquals(0.7f, TypeChart.multiplier(MagicSchool.FLAME, MagicSchool.FROST), 0.0001f)

        assertEquals(1.5f, TypeChart.multiplier(MagicSchool.SHADOW, MagicSchool.SHADOW), 0.0001f)
        for (elemental in listOf(MagicSchool.FLAME, MagicSchool.FROST, MagicSchool.NATURE, MagicSchool.STORM)) {
            assertEquals(1.0f, TypeChart.multiplier(MagicSchool.SHADOW, elemental), 0.0001f)
            assertEquals(1.0f, TypeChart.multiplier(elemental, MagicSchool.SHADOW), 0.0001f)
        }

        assertEquals(1.0f, TypeChart.multiplier(MagicSchool.FLAME, MagicSchool.FLAME), 0.0001f)
        assertEquals(1.0f, TypeChart.multiplier(MagicSchool.FLAME, MagicSchool.STORM), 0.0001f)
        assertEquals(1.0f, TypeChart.multiplier(MagicSchool.NATURE, MagicSchool.FROST), 0.0001f)
    }

    @Test
    fun ascensionRulesRanksAndXpCapAtLevel50() {
        assertEquals(AscensionRank.NOVICE, AscensionRules.rankForLevel(1))
        assertEquals(AscensionRank.NOVICE, AscensionRules.rankForLevel(9))
        assertEquals(AscensionRank.ADEPT, AscensionRules.rankForLevel(10))
        assertEquals(AscensionRank.ADEPT, AscensionRules.rankForLevel(24))
        assertEquals(AscensionRank.ARCHMAGE, AscensionRules.rankForLevel(25))
        assertEquals(AscensionRank.ARCHMAGE, AscensionRules.rankForLevel(50))

        assertEquals(0, AscensionRules.xpRequiredForLevel(1))
        assertEquals(1, AscensionRules.levelForXp(0))
        assertEquals(1, AscensionRules.levelForXp(-50))

        for (lv in 2..GameBalance.MAX_LEVEL) {
            val prevXp = AscensionRules.xpRequiredForLevel(lv - 1)
            val currXp = AscensionRules.xpRequiredForLevel(lv)
            assertTrue("XP for level $lv must exceed level ${lv - 1}", currXp > prevXp)
            assertEquals(lv, AscensionRules.levelForXp(currXp))
            assertEquals(lv - 1, AscensionRules.levelForXp(currXp - 1))
        }

        val maxXp = AscensionRules.xpRequiredForLevel(GameBalance.MAX_LEVEL)
        assertEquals(GameBalance.MAX_LEVEL, AscensionRules.levelForXp(maxXp))
        assertEquals(GameBalance.MAX_LEVEL, AscensionRules.levelForXp(maxXp + 1_000_000))
    }

    @Test
    fun ascensionRulesAppliesRankMultipliersAndClampsBondAt10() {
        val def = testChar(baseHp = 100, baseAtk = 50, baseDef = 50, baseSpd = 50)

        val lv1 = AscensionRules.effectiveStats(def, level = 1, bond = 0)
        assertEquals(100, lv1.maxHp)
        assertEquals(50, lv1.atk)
        assertEquals(AscensionRank.NOVICE, lv1.rank)

        val lv1Bond10 = AscensionRules.effectiveStats(def, level = 1, bond = 10)
        val lv1Bond15 = AscensionRules.effectiveStats(def, level = 1, bond = 15)
        assertEquals(120, lv1Bond10.maxHp)
        assertEquals(60, lv1Bond10.atk)
        assertEquals(60, lv1Bond10.def)
        assertEquals(60, lv1Bond10.spd)
        assertEquals(lv1Bond10, lv1Bond15)

        val lv9 = AscensionRules.effectiveStats(def, level = 9, bond = 0)
        val lv10 = AscensionRules.effectiveStats(def, level = 10, bond = 0)
        assertEquals(AscensionRank.NOVICE, lv9.rank)
        assertEquals(AscensionRank.ADEPT, lv10.rank)
        // Rank 2 adds +20% on top of level growth, so jump from Lv 9 -> Lv 10 exceeds 20%
        assertTrue(lv10.maxHp >= (lv9.maxHp * GameBalance.RANK_2_STAT_MULTIPLIER).toInt())

        val lv24 = AscensionRules.effectiveStats(def, level = 24, bond = 0)
        val lv25 = AscensionRules.effectiveStats(def, level = 25, bond = 0)
        assertEquals(AscensionRank.ADEPT, lv24.rank)
        assertEquals(AscensionRank.ARCHMAGE, lv25.rank)
        // Rank 3 ratio over Rank 2 is 1.45 / 1.20 (~1.208x) plus 1 level of growth
        assertTrue(
            lv25.maxHp >= (lv24.maxHp * (GameBalance.RANK_3_STAT_MULTIPLIER / GameBalance.RANK_2_STAT_MULTIPLIER)).toInt(),
        )

        val xpFor10 = AscensionRules.xpRequiredForLevel(10)
        val fromOwned = AscensionRules.effectiveStats(
            def,
            OwnedCharacter(characterId = def.id, xp = xpFor10, bond = 10),
        )
        assertEquals(AscensionRules.effectiveStats(def, level = 10, bond = 10), fromOwned)
    }

    @Test
    fun damageCalculatorMinimumOneTypeAdvantageAndMoveScaling() {
        val extremeLow = DamageCalculator.compute(
            atk = 1,
            def = 999,
            attackerSchool = MagicSchool.FLAME,
            defenderSchool = MagicSchool.FROST,
            moveMultiplier = 1.0f,
            random = Random(42),
        )
        assertTrue(extremeLow.damage >= 1)

        val effective = DamageCalculator.compute(
            atk = 15,
            def = 8,
            attackerSchool = MagicSchool.FLAME,
            defenderSchool = MagicSchool.NATURE,
            moveMultiplier = 1.0f,
            random = Random(1234),
        )
        val resisted = DamageCalculator.compute(
            atk = 15,
            def = 8,
            attackerSchool = MagicSchool.FLAME,
            defenderSchool = MagicSchool.FROST,
            moveMultiplier = 1.0f,
            random = Random(1234),
        )
        assertEquals(1.5f, effective.multiplier, 0.0001f)
        assertEquals(0.7f, resisted.multiplier, 0.0001f)
        assertTrue(effective.damage > resisted.damage)

        val basic = DamageCalculator.compute(
            atk = 15,
            def = 8,
            attackerSchool = MagicSchool.STORM,
            defenderSchool = MagicSchool.SHADOW,
            moveMultiplier = 1.0f,
            random = Random(99),
        )
        val special = DamageCalculator.compute(
            atk = 15,
            def = 8,
            attackerSchool = MagicSchool.STORM,
            defenderSchool = MagicSchool.SHADOW,
            moveMultiplier = 1.85f,
            random = Random(99),
        )
        assertTrue(special.damage > basic.damage)
    }

    @Test
    fun captureCalculatorBossThresholdAndHpScaling() {
        val bossAbove = BattleEnemyState(
            characterId = "cellar_alchemist_boss",
            level = 5,
            currentHp = 31,
            maxHp = 100,
            chargeCount = 0,
            isBoss = true,
        )
        val bossAtThreshold = bossAbove.copy(currentHp = 30)
        val bossBelow = bossAbove.copy(currentHp = 10)
        val normalFull = BattleEnemyState(
            characterId = "living_tome",
            level = 2,
            currentHp = 100,
            maxHp = 100,
            chargeCount = 0,
            isBoss = false,
        )

        assertFalse(CaptureCalculator.canAttemptSeal(bossAbove))
        assertTrue(CaptureCalculator.canAttemptSeal(bossAtThreshold))
        assertTrue(CaptureCalculator.canAttemptSeal(bossBelow))
        assertTrue(CaptureCalculator.canAttemptSeal(normalFull))

        val commonDef = testChar(id = "living_tome", rarity = Rarity.COMMON)
        val bossDef = testChar(id = "cellar_alchemist_boss", rarity = Rarity.BOSS, isBoss = true)

        val probFull = CaptureCalculator.sealProbability(normalFull, commonDef)
        val probHalf = CaptureCalculator.sealProbability(normalFull.copy(currentHp = 50), commonDef)
        val probLow = CaptureCalculator.sealProbability(normalFull.copy(currentHp = 10), commonDef)

        assertTrue(probFull in 0.05f..0.95f)
        assertTrue(probHalf in 0.05f..0.95f)
        assertTrue(probLow in 0.05f..0.95f)
        assertTrue(probHalf > probFull)
        assertTrue(probLow > probHalf)

        val bossProbAt30 = CaptureCalculator.sealProbability(bossAtThreshold, bossDef)
        val bossProbAt10 = CaptureCalculator.sealProbability(bossBelow, bossDef)
        assertTrue(bossProbAt30 in 0.05f..0.95f)
        assertTrue(bossProbAt10 in 0.05f..0.95f)
        assertTrue(bossProbAt10 > bossProbAt30)

        assertFalse(CaptureCalculator.attemptSeal(bossAbove, bossDef, Random(1)))
    }
}
