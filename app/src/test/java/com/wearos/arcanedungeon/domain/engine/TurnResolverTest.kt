package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CatalogRoot
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.MagicSchool
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import com.wearos.arcanedungeon.domain.model.RunMemberState
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class TurnResolverTest {

    private fun loadCatalog(): List<CharacterDef> {
        val raw = File("src/main/assets/catalog.json").readText()
        return Json.decodeFromString<CatalogRoot>(raw).characters
    }

    private fun findSeedForSeal(
        enemy: BattleEnemyState,
        def: CharacterDef,
        wantSuccess: Boolean,
    ): Random {
        for (seed in 0..500) {
            if (CaptureCalculator.attemptSeal(enemy, def, Random(seed)) == wantSuccess) {
                return Random(seed)
            }
        }
        error("Could not find deterministic seed for seal=$wantSuccess")
    }

    @Test
    fun attackAppliesTypeChartAndIncrementsSpecialChargesCappedAtThree() {
        val catalog = loadCatalog()
        val emberDef = catalog.first { it.id == "ember_apprentice" }
        val baseStats = AscensionRules.effectiveStats(emberDef, level = 5, bond = 0)
        val xpLv5 = AscensionRules.xpRequiredForLevel(5)

        val saveVsNature = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = xpLv5, bond = 0)),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 200, maxHp = 200, specialCharges = 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("spore_imp", level = 2, currentHp = 500, maxHp = 500, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )
        val saveVsFrost = saveVsNature.copy(
            activeRun = saveVsNature.activeRun!!.copy(
                enemy = BattleEnemyState("mist_owl", level = 2, currentHp = 500, maxHp = 500, chargeCount = 0, isBoss = false),
            ),
        )

        val resEffective = TurnResolver.resolve(saveVsNature, BattleAction.Attack, catalog, Random(77))
        val resResisted = TurnResolver.resolve(saveVsFrost, BattleAction.Attack, catalog, Random(77))

        assertTrue(resEffective.accepted)
        assertTrue(resResisted.accepted)
        val strikeEff = resEffective.events.filterIsInstance<BattleAnimEvent.PlayerStrike>().first()
        val strikeRes = resResisted.events.filterIsInstance<BattleAnimEvent.PlayerStrike>().first()
        assertEquals(GameBalance.TYPE_EFFECTIVE_MULTIPLIER, strikeEff.multiplier, 0.0001f)
        assertEquals(GameBalance.TYPE_RESISTED_MULTIPLIER, strikeRes.multiplier, 0.0001f)
        assertEquals(MagicSchool.FLAME, strikeEff.school)
        assertFalse(strikeEff.isSpecial)
        assertTrue(strikeEff.damage > strikeRes.damage)

        // Increment charges 0 -> 1 -> 2 -> 3 -> 3 across 4 attacks
        var currentSave = saveVsNature
        val expectedCharges = listOf(1, 2, 3, 3)
        for ((index, expectedCharge) in expectedCharges.withIndex()) {
            val res = TurnResolver.resolve(currentSave, BattleAction.Attack, catalog, Random(100 + index))
            assertTrue(res.accepted)
            currentSave = res.saveState
            assertEquals(expectedCharge, currentSave.activeRun!!.team[0].specialCharges)
        }
        assertTrue(baseStats.maxHp > 0)
    }

    @Test
    fun specialConsumesThreeChargesAndRejectsWhenBelowThreeWithoutMutatingState() {
        val catalog = loadCatalog()
        val saveTwoCharges = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 100, bond = 0)),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 40, maxHp = 40, specialCharges = 2)),
                activeIndex = 0,
                enemy = BattleEnemyState("living_tome", level = 2, currentHp = 100, maxHp = 100, chargeCount = 1, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )

        val rejected = TurnResolver.resolve(saveTwoCharges, BattleAction.Special, catalog, Random(1))
        assertFalse(rejected.accepted)
        assertEquals(saveTwoCharges, rejected.saveState)
        assertTrue(rejected.events.isEmpty())
        assertFalse(rejected.runEnded)

        val saveThreeCharges = saveTwoCharges.copy(
            activeRun = saveTwoCharges.activeRun!!.copy(
                team = listOf(RunMemberState("ember_apprentice", currentHp = 40, maxHp = 40, specialCharges = 3)),
            ),
        )
        val accepted = TurnResolver.resolve(saveThreeCharges, BattleAction.Special, catalog, Random(1))
        assertTrue(accepted.accepted)
        assertEquals(0, accepted.saveState.activeRun!!.team[0].specialCharges)
        val strike = accepted.events.filterIsInstance<BattleAnimEvent.PlayerStrike>().first()
        assertTrue(strike.isSpecial)
        assertTrue(strike.damage > 0)
    }

    @Test
    fun sealRejectsZeroRunesAndBossAboveThirtyPercentWithoutConsumingTurn() {
        val catalog = loadCatalog()
        val baseSave = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 200, bond = 0)),
            activeRun = ActiveRunState(
                floor = 5,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 50, maxHp = 50, specialCharges = 1)),
                activeIndex = 0,
                enemy = BattleEnemyState("cellar_alchemist_boss", level = 5, currentHp = 31, maxHp = 100, chargeCount = 2, isBoss = true),
                runes = 0,
                elixirs = 2,
            ),
        )

        // Zero runes rejected
        val noRunes = TurnResolver.resolve(baseSave, BattleAction.Seal, catalog, Random(1))
        assertFalse(noRunes.accepted)
        assertEquals(baseSave, noRunes.saveState)
        assertTrue(noRunes.events.isEmpty())

        // Boss HP > 30% rejected even with runes > 0
        val bossTooHealthy = baseSave.copy(activeRun = baseSave.activeRun!!.copy(runes = 3))
        val rejectedBoss = TurnResolver.resolve(bossTooHealthy, BattleAction.Seal, catalog, Random(1))
        assertFalse(rejectedBoss.accepted)
        assertEquals(bossTooHealthy, rejectedBoss.saveState)
        assertTrue(rejectedBoss.events.isEmpty())

        // Boss HP <= 30% accepted
        val bossReady = bossTooHealthy.copy(
            activeRun = bossTooHealthy.activeRun!!.copy(
                enemy = bossTooHealthy.activeRun!!.enemy.copy(currentHp = 30),
            ),
        )
        val bossDef = catalog.first { it.id == "cellar_alchemist_boss" }
        val failRng = findSeedForSeal(bossReady.activeRun!!.enemy, bossDef, wantSuccess = false)
        val attempted = TurnResolver.resolve(bossReady, BattleAction.Seal, catalog, failRng)
        assertTrue(attempted.accepted)
        assertEquals(2, attempted.saveState.activeRun!!.runes)
        assertTrue(attempted.events.any { it is BattleAnimEvent.SealAttempt && !it.captured })
    }

    @Test
    fun sealSuccessWithOpenSlotAddsCreatureAtEnemyLevelToTeamAndTriggersAltarOnFloor3() {
        val catalog = loadCatalog()
        val enemy = BattleEnemyState("living_tome", level = 3, currentHp = 5, maxHp = 30, chargeCount = 0, isBoss = false)
        val tomeDef = catalog.first { it.id == "living_tome" }
        val winRng = findSeedForSeal(enemy, tomeDef, wantSuccess = true)

        val save = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 1,
            highestFloorReached = 3,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 10, bond = 0)),
            activeRun = ActiveRunState(
                floor = 3,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 28, maxHp = 28, specialCharges = 2)),
                activeIndex = 0,
                enemy = enemy,
                runes = 3,
                elixirs = 2,
            ),
        )

        val res = TurnResolver.resolve(save, BattleAction.Seal, catalog, winRng)
        assertTrue(res.accepted)
        assertFalse(res.runEnded)
        assertEquals(3, res.victoryFloorCleared)

        val run = res.saveState.activeRun!!
        assertTrue(run.pendingAltar)
        assertEquals(2, run.runes)
        assertEquals(2, run.team.size)
        assertEquals(listOf("ember_apprentice", "living_tome"), res.saveState.teamIds)

        val capturedOwned = res.saveState.owned["living_tome"]
        assertNotNull(capturedOwned)
        assertEquals(3, AscensionRules.levelForXp(capturedOwned!!.xp))
        assertEquals(0, capturedOwned.bond)

        val expectedTomeStats = AscensionRules.effectiveStats(tomeDef, level = 3, bond = 0)
        assertEquals(expectedTomeStats.maxHp, run.team[1].currentHp)
        assertEquals(expectedTomeStats.maxHp, run.team[1].maxHp)
        assertEquals(2, run.team[0].specialCharges) // Special charges preserved across victory

        val victory = res.events.filterIsInstance<BattleAnimEvent.Victory>().single()
        assertEquals("living_tome", victory.capturedId)
        assertFalse(victory.infusedDuplicate)
        assertNull(victory.unlockedCheckpoint)
        assertTrue(victory.xpActive > 0)
        assertEquals(victory.xpActive, res.saveState.owned["ember_apprentice"]!!.xp - 10)
    }

    @Test
    fun sealFullTeamAddsNewToOwnedAndDuplicateInfusesEssenceWithBondCap10() {
        val catalog = loadCatalog()
        val gargoyleDef = catalog.first { it.id == "stone_gargoyle" }
        val newEnemy = BattleEnemyState("stone_gargoyle", level = 4, currentHp = 4, maxHp = 40, chargeCount = 0, isBoss = false)
        val winNewRng = findSeedForSeal(newEnemy, gargoyleDef, wantSuccess = true)

        val fullTeamIds = listOf("ember_apprentice", "frost_apprentice", "grove_apprentice")
        val fullTeamSave = SaveState(
            hasStarter = true,
            teamIds = fullTeamIds,
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 50, bond = 0),
                "frost_apprentice" to OwnedCharacter("frost_apprentice", xp = 50, bond = 0),
                "grove_apprentice" to OwnedCharacter("grove_apprentice", xp = 50, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 4,
                startCheckpoint = 1,
                team = listOf(
                    RunMemberState("ember_apprentice", 30, 35, 1),
                    RunMemberState("frost_apprentice", 30, 35, 0),
                    RunMemberState("grove_apprentice", 0, 35, 2),
                ),
                activeIndex = 0,
                enemy = newEnemy,
                runes = 3,
                elixirs = 2,
            ),
        )

        val resNew = TurnResolver.resolve(fullTeamSave, BattleAction.Seal, catalog, winNewRng)
        assertTrue(resNew.accepted)
        assertEquals(3, resNew.saveState.teamIds.size)
        assertEquals(3, resNew.saveState.activeRun!!.team.size)
        assertEquals(5, resNew.saveState.activeRun!!.floor) // Floor 4 advances directly to 5
        assertFalse(resNew.saveState.activeRun!!.pendingAltar)
        assertEquals(4, AscensionRules.levelForXp(resNew.saveState.owned.getValue("stone_gargoyle").xp))

        // Verify active got 100% XP and bench (including 0 HP bench) got 40% XP
        val victoryNew = resNew.events.filterIsInstance<BattleAnimEvent.Victory>().single()
        assertEquals(victoryNew.xpActive, resNew.saveState.owned.getValue("ember_apprentice").xp - 50)
        assertEquals(victoryNew.xpBench, resNew.saveState.owned.getValue("frost_apprentice").xp - 50)
        assertEquals(victoryNew.xpBench, resNew.saveState.owned.getValue("grove_apprentice").xp - 50)

        // Duplicate capture at bond 9 -> 10, then bond 10 stays 10
        val dupSave = fullTeamSave.copy(
            owned = fullTeamSave.owned + ("stone_gargoyle" to OwnedCharacter("stone_gargoyle", xp = 100, bond = 9)),
        )
        val resDup = TurnResolver.resolve(dupSave, BattleAction.Seal, catalog, findSeedForSeal(newEnemy, gargoyleDef, true))
        val afterFirstDup = resDup.saveState.owned.getValue("stone_gargoyle")
        assertEquals(10, afterFirstDup.bond)
        assertTrue(afterFirstDup.xp > 100)
        val victoryDup = resDup.events.filterIsInstance<BattleAnimEvent.Victory>().single()
        assertTrue(victoryDup.infusedDuplicate)
        assertEquals("stone_gargoyle", victoryDup.capturedId)

        val resDupCap = TurnResolver.resolve(
            dupSave.copy(owned = dupSave.owned + ("stone_gargoyle" to afterFirstDup)),
            BattleAction.Seal,
            catalog,
            findSeedForSeal(newEnemy, gargoyleDef, true),
        )
        assertEquals(GameBalance.MAX_BOND_LEVEL, resDupCap.saveState.owned.getValue("stone_gargoyle").bond)
        assertTrue(resDupCap.saveState.owned.getValue("stone_gargoyle").xp > afterFirstDup.xp)
    }

    @Test
    fun defeatingBossOnFloors5_10_15UnlocksCheckpointsAndTriggersAltar() {
        val catalog = loadCatalog()
        val bossFloors = listOf(5 to 6, 10 to 11, 15 to 16, 20 to null)

        for ((floor, expectedUnlock) in bossFloors) {
            val bossId = when (floor) {
                5 -> "cellar_alchemist_boss"
                10 -> "elder_stag_boss"
                else -> "astral_archmage_boss"
            }
            val startCheckpoint = if (expectedUnlock != null) floor - 4 else 16
            val save = SaveState(
                hasStarter = true,
                unlockedCheckpointFloor = startCheckpoint,
                highestFloorReached = floor,
                teamIds = listOf("ember_apprentice"),
                owned = mapOf(
                    "ember_apprentice" to OwnedCharacter(
                        "ember_apprentice",
                        xp = AscensionRules.xpRequiredForLevel(30),
                        bond = 5,
                    ),
                ),
                activeRun = ActiveRunState(
                    floor = floor,
                    startCheckpoint = startCheckpoint,
                    team = listOf(RunMemberState("ember_apprentice", currentHp = 200, maxHp = 200, specialCharges = 3)),
                    activeIndex = 0,
                    enemy = BattleEnemyState(bossId, level = floor, currentHp = 1, maxHp = 100, chargeCount = 0, isBoss = true),
                    runes = 3,
                    elixirs = 2,
                ),
            )

            val res = TurnResolver.resolve(save, BattleAction.Special, catalog, Random(1))
            assertTrue(res.accepted)
            assertEquals(floor, res.victoryFloorCleared)
            assertTrue(res.saveState.activeRun!!.pendingAltar)
            val victory = res.events.filterIsInstance<BattleAnimEvent.Victory>().single()
            assertEquals(expectedUnlock, victory.unlockedCheckpoint)
            if (expectedUnlock != null) {
                assertEquals(expectedUnlock, res.saveState.unlockedCheckpointFloor)
            } else {
                assertEquals(16, res.saveState.unlockedCheckpointFloor)
            }
        }
    }

    @Test
    fun useElixirHealsLivingTargetAndRejectsDeadOrZeroElixirs() {
        val catalog = loadCatalog()
        val baseSave = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice", "living_tome"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 100, bond = 0),
                "living_tome" to OwnedCharacter("living_tome", xp = 100, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(
                    RunMemberState("ember_apprentice", currentHp = 50, maxHp = 100, specialCharges = 1),
                    RunMemberState("living_tome", currentHp = 0, maxHp = 100, specialCharges = 0),
                ),
                activeIndex = 0,
                enemy = BattleEnemyState("living_tome", level = 2, currentHp = 80, maxHp = 80, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 1,
            ),
        )

        // Cannot target 0 HP ally
        val targetDead = TurnResolver.resolve(baseSave, BattleAction.UseElixir(1), catalog, Random(1))
        assertFalse(targetDead.accepted)
        assertEquals(baseSave, targetDead.saveState)
        assertTrue(targetDead.events.isEmpty())

        // Cannot use with 0 elixirs
        val noElixirs = baseSave.copy(activeRun = baseSave.activeRun!!.copy(elixirs = 0))
        val rejectedEmpty = TurnResolver.resolve(noElixirs, BattleAction.UseElixir(0), catalog, Random(1))
        assertFalse(rejectedEmpty.accepted)
        assertEquals(noElixirs, rejectedEmpty.saveState)

        // Valid elixir heals 50% (50 -> 100) then enemy hits back
        val valid = TurnResolver.resolve(baseSave, BattleAction.UseElixir(0), catalog, Random(1))
        assertTrue(valid.accepted)
        assertEquals(0, valid.saveState.activeRun!!.elixirs)
        val healEvent = valid.events.filterIsInstance<BattleAnimEvent.Heal>().single()
        assertEquals(0, healEvent.memberIndex)
        assertEquals(50, healEvent.amount)
        assertTrue(valid.events.any { it is BattleAnimEvent.EnemyStrike })
    }

    @Test
    fun switchRejectsSelfOrDeadAllyAndPreservesSpecialCharges() {
        val catalog = loadCatalog()
        val save = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice", "frost_apprentice", "grove_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 50, bond = 0),
                "frost_apprentice" to OwnedCharacter("frost_apprentice", xp = 50, bond = 0),
                "grove_apprentice" to OwnedCharacter("grove_apprentice", xp = 50, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(
                    RunMemberState("ember_apprentice", currentHp = 60, maxHp = 60, specialCharges = 2),
                    RunMemberState("frost_apprentice", currentHp = 60, maxHp = 60, specialCharges = 1),
                    RunMemberState("grove_apprentice", currentHp = 0, maxHp = 60, specialCharges = 3),
                ),
                activeIndex = 0,
                enemy = BattleEnemyState("living_tome", level = 2, currentHp = 80, maxHp = 80, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )

        val selfSwitch = TurnResolver.resolve(save, BattleAction.Switch(0), catalog, Random(1))
        assertFalse(selfSwitch.accepted)
        assertEquals(save, selfSwitch.saveState)

        val deadSwitch = TurnResolver.resolve(save, BattleAction.Switch(2), catalog, Random(1))
        assertFalse(deadSwitch.accepted)
        assertEquals(save, deadSwitch.saveState)

        val validSwitch = TurnResolver.resolve(save, BattleAction.Switch(1), catalog, Random(1))
        assertTrue(validSwitch.accepted)
        val nextRun = validSwitch.saveState.activeRun!!
        assertEquals(1, nextRun.activeIndex)
        assertEquals(2, nextRun.team[0].specialCharges)
        assertEquals(1, nextRun.team[1].specialCharges)
        assertTrue(validSwitch.events.any { it is BattleAnimEvent.SwitchMember && it.newIndex == 1 })
        assertTrue(validSwitch.events.any { it is BattleAnimEvent.EnemyStrike })
    }

    @Test
    fun enemyBuildsChargeAndUsesTelegraphedSpecialAfterThreeCharges() {
        val catalog = loadCatalog()
        var currentSave = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 200, bond = 0)),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 500, maxHp = 500, specialCharges = 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("stone_gargoyle", level = 2, currentHp = 500, maxHp = 500, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )

        assertFalse(TurnResolver.isEnemySpecialTelegraphed(currentSave.activeRun!!.enemy))

        // Turns 1..3: normal attacks build charge 1 -> 2 -> 3
        for (expectedCharge in 1..3) {
            val res = TurnResolver.resolve(currentSave, BattleAction.Attack, catalog, Random(10 + expectedCharge))
            assertTrue(res.accepted)
            val enemyStrike = res.events.filterIsInstance<BattleAnimEvent.EnemyStrike>().single()
            assertFalse(enemyStrike.isSpecial)
            currentSave = res.saveState
            assertEquals(expectedCharge, currentSave.activeRun!!.enemy.chargeCount)
        }

        assertTrue(TurnResolver.isEnemySpecialTelegraphed(currentSave.activeRun!!.enemy))

        // Turn 4: enemy unleashes Special and resets chargeCount to 0
        val specialTurn = TurnResolver.resolve(currentSave, BattleAction.Attack, catalog, Random(20))
        assertTrue(specialTurn.accepted)
        val enemySpecial = specialTurn.events.filterIsInstance<BattleAnimEvent.EnemyStrike>().single()
        assertTrue(enemySpecial.isSpecial)
        assertEquals(0, specialTurn.saveState.activeRun!!.enemy.chargeCount)
        assertFalse(TurnResolver.isEnemySpecialTelegraphed(specialTurn.saveState.activeRun!!.enemy))
    }

    @Test
    fun forcedSwitchOnMidTurnFaintDoesNotGrantEnemyExtraAttack() {
        val catalog = loadCatalog()
        val save = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice", "frost_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 0, bond = 0),
                "frost_apprentice" to OwnedCharacter("frost_apprentice", xp = 0, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 5,
                startCheckpoint = 1,
                team = listOf(
                    RunMemberState("ember_apprentice", currentHp = 1, maxHp = 28, specialCharges = 2),
                    RunMemberState("frost_apprentice", currentHp = 29, maxHp = 29, specialCharges = 1),
                ),
                activeIndex = 0,
                enemy = BattleEnemyState("cellar_alchemist_boss", level = 5, currentHp = 120, maxHp = 120, chargeCount = 0, isBoss = true),
                runes = 3,
                elixirs = 2,
            ),
        )

        val faintTurn = TurnResolver.resolve(save, BattleAction.Attack, catalog, Random(1))
        assertTrue(faintTurn.accepted)
        assertFalse(faintTurn.runEnded)
        val runAfterFaint = faintTurn.saveState.activeRun!!
        assertTrue(runAfterFaint.needsForcedSwitch)
        assertEquals(0, runAfterFaint.team[0].currentHp)
        assertEquals(29, runAfterFaint.team[1].currentHp)
        val enemyChargesAfterFaint = runAfterFaint.enemy.chargeCount

        // Non-switch actions are rejected while needsForcedSwitch == true
        val invalidAttack = TurnResolver.resolve(faintTurn.saveState, BattleAction.Attack, catalog, Random(2))
        assertFalse(invalidAttack.accepted)
        assertEquals(faintTurn.saveState, invalidAttack.saveState)

        // Forced switch resolves WITHOUT granting enemy a free extra attack
        val forcedSwitch = TurnResolver.resolve(faintTurn.saveState, BattleAction.Switch(1), catalog, Random(3))
        assertTrue(forcedSwitch.accepted)
        assertFalse(forcedSwitch.runEnded)
        val runAfterSwitch = forcedSwitch.saveState.activeRun!!
        assertFalse(runAfterSwitch.needsForcedSwitch)
        assertEquals(1, runAfterSwitch.activeIndex)
        assertEquals(29, runAfterSwitch.team[1].currentHp)
        assertEquals(enemyChargesAfterFaint, runAfterSwitch.enemy.chargeCount)
        assertEquals(listOf(BattleAnimEvent.SwitchMember(1)), forcedSwitch.events)
    }

    @Test
    fun fullPartyWipeEndsRunAndPreservesAllPermanentProgress() {
        val catalog = loadCatalog()
        val ownedBefore = mapOf(
            "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 250, bond = 3),
            "living_tome" to OwnedCharacter("living_tome", xp = 80, bond = 1),
        )
        val save = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 7,
            teamIds = listOf("ember_apprentice"),
            owned = ownedBefore,
            activeRun = ActiveRunState(
                floor = 7,
                startCheckpoint = 6,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 1, maxHp = 40, specialCharges = 1)),
                activeIndex = 0,
                enemy = BattleEnemyState("elder_stag_boss", level = 10, currentHp = 300, maxHp = 300, chargeCount = 2, isBoss = true),
                runes = 2,
                elixirs = 0,
            ),
        )

        val wipe = TurnResolver.resolve(save, BattleAction.Attack, catalog, Random(4))
        assertTrue(wipe.accepted)
        assertTrue(wipe.runEnded)
        assertNull(wipe.saveState.activeRun)
        assertEquals(BattleAnimEvent.Defeat, wipe.events.last())
        assertEquals(ownedBefore, wipe.saveState.owned)
        assertEquals(listOf("ember_apprentice"), wipe.saveState.teamIds)
        assertEquals(6, wipe.saveState.unlockedCheckpointFloor)
        assertEquals(7, wipe.saveState.highestFloorReached)
        assertTrue(wipe.saveState.hasStarter)
    }

    @Test
    fun actionsRejectedWhilePendingAltarIsTrue() {
        val catalog = loadCatalog()
        val save = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 50, bond = 0)),
            activeRun = ActiveRunState(
                floor = 3,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 20, maxHp = 28, specialCharges = 3)),
                activeIndex = 0,
                enemy = BattleEnemyState("living_tome", level = 3, currentHp = 0, maxHp = 30, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
                pendingAltar = true,
            ),
        )

        for (action in listOf(BattleAction.Attack, BattleAction.Special, BattleAction.Seal, BattleAction.UseElixir(0))) {
            val res = TurnResolver.resolve(save, action, catalog, Random(1))
            assertFalse(res.accepted)
            assertEquals(save, res.saveState)
            assertTrue(res.events.isEmpty())
        }
    }

    @Test
    fun levelUpRecalculatesMaxHpInTeamAndOwned() {
        val catalog = loadCatalog()
        val emberDef = catalog.first { it.id == "ember_apprentice" }
        val lv1Stats = AscensionRules.effectiveStats(emberDef, level = 1, bond = 0)
        val lv2Stats = AscensionRules.effectiveStats(emberDef, level = 2, bond = 0)

        val save = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 20, bond = 0)),
            activeRun = ActiveRunState(
                floor = 1,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = lv1Stats.maxHp, maxHp = lv1Stats.maxHp, specialCharges = 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("stone_gargoyle", level = 1, currentHp = 1, maxHp = 31, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )

        val res = TurnResolver.resolve(save, BattleAction.Attack, catalog, Random(1))
        assertTrue(res.accepted)
        assertEquals(2, AscensionRules.levelForXp(res.saveState.owned.getValue("ember_apprentice").xp))
        assertEquals(lv2Stats.maxHp, res.saveState.activeRun!!.team[0].maxHp)
        assertEquals(lv2Stats.maxHp, res.saveState.activeRun!!.team[0].currentHp)
    }
}
