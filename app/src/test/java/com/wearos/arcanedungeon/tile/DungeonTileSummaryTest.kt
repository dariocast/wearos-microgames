package com.wearos.arcanedungeon.tile

import com.wearos.arcanedungeon.domain.engine.AscensionRules
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CatalogRoot
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import com.wearos.arcanedungeon.domain.model.RunMemberState
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class DungeonTileSummaryTest {
    private val catalogMap by lazy {
        val raw = File("src/main/assets/catalog.json").readText()
        Json.decodeFromString<CatalogRoot>(raw)
            .characters
            .associateBy { it.id }
    }

    @Test
    fun freshSavePromptsStarterSelection() {
        val summary = buildTileSummary(save = SaveState(), catalogMap = catalogMap)
        assertEquals("Pronto all'avventura", summary.title)
        assertEquals("Scegli il tuo primo Eroe", summary.subtitle)
    }

    @Test
    fun idleSaveShowsLeaderLevelAndHighestFloor() {
        val xpForLevel7 = AscensionRules.xpRequiredForLevel(7)
        val save = SaveState(
            hasStarter = true,
            highestFloorReached = 12,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter(
                    characterId = "ember_apprentice",
                    xp = xpForLevel7,
                    bond = 1,
                ),
            ),
        )

        val summary = buildTileSummary(save = save, catalogMap = catalogMap)
        assertEquals("Apprendista della Brace · Lv 7", summary.title)
        assertEquals("Record: Piano 12", summary.subtitle)
    }

    @Test
    fun activeRunShowsActiveMemberAndCurrentFloor() {
        val xpForLevel10 = AscensionRules.xpRequiredForLevel(10)
        val save = SaveState(
            hasStarter = true,
            highestFloorReached = 12,
            teamIds = listOf("ember_apprentice", "frost_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 0, bond = 0),
                "frost_apprentice" to OwnedCharacter("frost_apprentice", xp = xpForLevel10, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 8,
                startCheckpoint = 6,
                team = listOf(
                    RunMemberState("ember_apprentice", currentHp = 0, maxHp = 40, specialCharges = 0),
                    RunMemberState("frost_apprentice", currentHp = 35, maxHp = 50, specialCharges = 1),
                ),
                activeIndex = 1,
                enemy = BattleEnemyState(
                    characterId = "amber_golem",
                    level = 8,
                    currentHp = 45,
                    maxHp = 60,
                    chargeCount = 1,
                    isBoss = false,
                ),
                runes = 2,
                elixirs = 1,
            ),
        )

        val summary = buildTileSummary(save = save, catalogMap = catalogMap)
        assertEquals("Apprendista del Gelo · Lv 10", summary.title)
        assertEquals("Run in corso • Piano 8", summary.subtitle)
    }
}
