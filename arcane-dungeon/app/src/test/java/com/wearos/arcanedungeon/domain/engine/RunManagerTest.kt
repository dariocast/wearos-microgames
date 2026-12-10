package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CatalogRoot
import com.wearos.arcanedungeon.domain.model.CharacterDef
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

class RunManagerTest {

    private fun loadCatalog(): List<CharacterDef> {
        val raw = File("src/main/assets/catalog.json").readText()
        return Json.decodeFromString<CatalogRoot>(raw).characters
    }

    @Test
    fun chooseStarterGrantsLv1AddsToTeamAndStartsFloor1Run() {
        val catalog = loadCatalog()
        val catalogMap = catalog.associateBy { it.id }

        val updated = RunManager.chooseStarter(
            save = SaveState(),
            starterId = "ember_apprentice",
            catalogMap = catalogMap,
            random = Random(42),
        )

        assertTrue(updated.hasStarter)
        assertEquals(listOf("ember_apprentice"), updated.teamIds)
        assertEquals(OwnedCharacter("ember_apprentice", xp = 0, bond = 0), updated.owned["ember_apprentice"])
        assertEquals(1, updated.unlockedCheckpointFloor)
        assertEquals(1, updated.highestFloorReached)

        val run = updated.activeRun
        assertNotNull(run)
        run!!
        assertEquals(1, run.floor)
        assertEquals(1, run.startCheckpoint)
        assertEquals(0, run.activeIndex)
        assertEquals(GameBalance.STARTING_RUNES, run.runes)
        assertEquals(GameBalance.STARTING_ELIXIRS, run.elixirs)
        assertFalse(run.pendingAltar)
        assertFalse(run.needsForcedSwitch)
        assertEquals(1, run.team.size)

        val starterDef = catalogMap.getValue("ember_apprentice")
        val expectedStats = AscensionRules.effectiveStats(starterDef, level = 1, bond = 0)
        assertEquals(expectedStats.maxHp, run.team[0].maxHp)
        assertEquals(expectedStats.maxHp, run.team[0].currentHp)
        assertEquals(0, run.team[0].specialCharges)
        assertEquals(1, run.enemy.level)
        assertFalse(run.enemy.isBoss)
    }

    @Test
    fun startRunAllowsOnlyUnlockedCheckpointsAndResetsSpecialCharges() {
        val catalog = loadCatalog()
        val save = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 7,
            teamIds = listOf("frost_apprentice", "living_tome"),
            owned = mapOf(
                "frost_apprentice" to OwnedCharacter("frost_apprentice", xp = 100, bond = 1),
                "living_tome" to OwnedCharacter("living_tome", xp = 40, bond = 0),
            ),
        )

        val run1 = RunManager.startRun(save, checkpointFloor = 1, catalog = catalog, random = Random(1))
        assertEquals(1, run1.activeRun!!.floor)
        assertEquals(1, run1.activeRun!!.startCheckpoint)
        assertTrue(run1.activeRun!!.team.all { it.specialCharges == 0 && it.currentHp == it.maxHp })
        assertEquals(7, run1.highestFloorReached)

        val run6 = RunManager.startRun(save, checkpointFloor = 6, catalog = catalog, random = Random(2))
        assertEquals(6, run6.activeRun!!.floor)
        assertEquals(6, run6.activeRun!!.startCheckpoint)
        assertEquals(GameBalance.STARTING_RUNES, run6.activeRun!!.runes)
        assertEquals(GameBalance.STARTING_ELIXIRS, run6.activeRun!!.elixirs)
        assertTrue(run6.activeRun!!.team.all { it.specialCharges == 0 })

        val lockedResult = runCatching {
            RunManager.startRun(save, checkpointFloor = 11, catalog = catalog, random = Random(3))
        }
        assertTrue(lockedResult.isFailure)

        val nonCheckpointResult = runCatching {
            RunManager.startRun(save, checkpointFloor = 3, catalog = catalog, random = Random(4))
        }
        assertTrue(nonCheckpointResult.isFailure)

        val abyssUnlocked = save.copy(unlockedCheckpointFloor = 16)
        val run16 = RunManager.startRun(abyssUnlocked, checkpointFloor = 16, catalog = catalog, random = Random(5))
        assertEquals(16, run16.activeRun!!.floor)
        assertEquals(16, run16.highestFloorReached)
    }

    @Test
    fun setTeamValidatesOwnershipDistinctnessAndMaxSize() {
        val save = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", 0, 0),
                "living_tome" to OwnedCharacter("living_tome", 0, 0),
                "stone_gargoyle" to OwnedCharacter("stone_gargoyle", 0, 0),
                "spore_imp" to OwnedCharacter("spore_imp", 0, 0),
            ),
        )

        val updated = RunManager.setTeam(save, listOf("living_tome", "stone_gargoyle", "ember_apprentice"))
        assertEquals(listOf("living_tome", "stone_gargoyle", "ember_apprentice"), updated.teamIds)

        assertTrue(runCatching { RunManager.setTeam(save, emptyList()) }.isFailure)
        assertTrue(
            runCatching {
                RunManager.setTeam(save, listOf("ember_apprentice", "living_tome", "stone_gargoyle", "spore_imp"))
            }.isFailure,
        )
        assertTrue(runCatching { RunManager.setTeam(save, listOf("ember_apprentice", "ember_apprentice")) }.isFailure)
        assertTrue(runCatching { RunManager.setTeam(save, listOf("mist_owl")) }.isFailure)
    }

    @Test
    fun applyAltarGainRunesAddsTwoRunesClearsPendingAndAdvancesFloor() {
        val catalog = loadCatalog()
        val run = ActiveRunState(
            floor = 3,
            startCheckpoint = 1,
            team = listOf(RunMemberState("ember_apprentice", currentHp = 20, maxHp = 28, specialCharges = 2)),
            activeIndex = 0,
            enemy = BattleEnemyState("living_tome", level = 3, currentHp = 0, maxHp = 30, chargeCount = 0, isBoss = false),
            runes = 1,
            elixirs = 2,
            pendingAltar = true,
            needsForcedSwitch = false,
        )
        val save = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 1,
            highestFloorReached = 3,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 50, bond = 0)),
            activeRun = run,
        )

        val afterAltar = RunManager.applyAltar(save, AltarChoice.GAIN_RUNES, catalog, Random(10))
        val nextRun = afterAltar.activeRun!!
        assertFalse(nextRun.pendingAltar)
        assertEquals(3, nextRun.runes)
        assertEquals(4, nextRun.floor)
        assertEquals(4, afterAltar.highestFloorReached)
        assertEquals(4, nextRun.enemy.level)
        assertEquals(2, nextRun.team[0].specialCharges)
    }

    @Test
    fun applyAltarHealPartyHealsLiving50PercentRevivesDead30PercentAndAdvancesFloor() {
        val catalog = loadCatalog()
        val run = ActiveRunState(
            floor = 5,
            startCheckpoint = 1,
            team = listOf(
                RunMemberState("ember_apprentice", currentHp = 10, maxHp = 100, specialCharges = 1),
                RunMemberState("living_tome", currentHp = 0, maxHp = 100, specialCharges = 2),
                RunMemberState("stone_gargoyle", currentHp = 80, maxHp = 100, specialCharges = 0),
            ),
            activeIndex = 0,
            enemy = BattleEnemyState("cellar_alchemist_boss", level = 5, currentHp = 0, maxHp = 120, chargeCount = 0, isBoss = true),
            runes = 2,
            elixirs = 1,
            pendingAltar = true,
            needsForcedSwitch = false,
        )
        val save = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 5,
            teamIds = listOf("ember_apprentice", "living_tome", "stone_gargoyle"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 200, bond = 0),
                "living_tome" to OwnedCharacter("living_tome", xp = 120, bond = 0),
                "stone_gargoyle" to OwnedCharacter("stone_gargoyle", xp = 120, bond = 0),
            ),
            activeRun = run,
        )

        val afterAltar = RunManager.applyAltar(save, AltarChoice.HEAL_PARTY, catalog, Random(11))
        val nextRun = afterAltar.activeRun!!
        assertFalse(nextRun.pendingAltar)
        assertEquals(6, nextRun.floor)
        assertEquals(6, afterAltar.highestFloorReached)
        assertEquals(6, nextRun.enemy.level)
        assertEquals(60, nextRun.team[0].currentHp)
        assertEquals(30, nextRun.team[1].currentHp)
        assertEquals(100, nextRun.team[2].currentHp)
        assertEquals(2, nextRun.runes)
    }

    @Test
    fun retreatFromRunClearsActiveRunPreservingPermanentProgress() {
        val save = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 8,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 320, bond = 2)),
            activeRun = ActiveRunState(
                floor = 7,
                startCheckpoint = 6,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 25, maxHp = 40, specialCharges = 3)),
                activeIndex = 0,
                enemy = BattleEnemyState("spore_imp", level = 7, currentHp = 20, maxHp = 35, chargeCount = 1, isBoss = false),
                runes = 2,
                elixirs = 1,
            ),
        )

        val retreated = RunManager.retreatFromRun(save)
        assertNull(retreated.activeRun)
        assertEquals(save.owned, retreated.owned)
        assertEquals(save.teamIds, retreated.teamIds)
        assertEquals(6, retreated.unlockedCheckpointFloor)
        assertEquals(8, retreated.highestFloorReached)
    }
}
