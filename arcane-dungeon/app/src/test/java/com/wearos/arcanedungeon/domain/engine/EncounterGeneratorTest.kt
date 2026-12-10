package com.wearos.arcanedungeon.domain.engine

import com.wearos.arcanedungeon.domain.model.CatalogRoot
import com.wearos.arcanedungeon.domain.model.CharacterDef
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class EncounterGeneratorTest {

    private fun loadCatalog(): List<CharacterDef> {
        val raw = File("src/main/assets/catalog.json").readText()
        return Json.decodeFromString<CatalogRoot>(raw).characters
    }

    @Test
    fun bossFloorsAlwaysSpawnBiomeBoss() {
        val catalog = loadCatalog()
        val byId = catalog.associateBy { it.id }

        val boss5 = EncounterGenerator.generate(floor = 5, catalog = catalog, random = Random(1))
        assertTrue(boss5.isBoss)
        assertEquals("cellar_alchemist_boss", boss5.characterId)
        assertEquals(5, boss5.level)
        assertEquals(boss5.maxHp, boss5.currentHp)
        assertTrue(byId.getValue(boss5.characterId).isBoss)

        val boss10 = EncounterGenerator.generate(floor = 10, catalog = catalog, random = Random(2))
        assertTrue(boss10.isBoss)
        assertEquals("elder_stag_boss", boss10.characterId)
        assertEquals(10, boss10.level)

        val boss15 = EncounterGenerator.generate(floor = 15, catalog = catalog, random = Random(3))
        assertTrue(boss15.isBoss)
        assertEquals("astral_archmage_boss", boss15.characterId)
        assertEquals(15, boss15.level)
    }

    @Test
    fun regularFloorsSpawnNonBossWithinFloorRange() {
        val catalog = loadCatalog()
        val byId = catalog.associateBy { it.id }
        val regularFloors = (1..4) + (6..9) + (11..14)

        for (floor in regularFloors) {
            for (seed in 0..9) {
                val enemy = EncounterGenerator.generate(floor = floor, catalog = catalog, random = Random(seed))
                val def = byId.getValue(enemy.characterId)
                assertFalse("Floor $floor should not spawn boss", enemy.isBoss)
                assertFalse("Floor $floor spawned boss def", def.isBoss)
                assertTrue(
                    "Floor $floor spawned ${def.id} with range ${def.minFloor}..${def.maxFloor}",
                    floor in def.minFloor..def.maxFloor,
                )
                assertEquals(floor, enemy.level)
                assertTrue(enemy.maxHp > 0)
                assertEquals(enemy.maxHp, enemy.currentHp)
                assertEquals(0, enemy.chargeCount)
            }
        }
    }

    @Test
    fun endlessAbyssScalesLevelAndSpawnsBossEveryFiveFloors() {
        val catalog = loadCatalog()
        val byId = catalog.associateBy { it.id }

        for (floor in 16..35) {
            val enemy = EncounterGenerator.generate(floor = floor, catalog = catalog, random = Random(floor))
            val def = byId.getValue(enemy.characterId)
            assertTrue("Abyss floor $floor level ${enemy.level} must be >= floor", enemy.level >= floor)
            assertTrue(enemy.maxHp > 0)
            assertEquals(enemy.maxHp, enemy.currentHp)
            if (floor % 5 == 0) {
                assertTrue("Abyss floor $floor should spawn boss", enemy.isBoss)
                assertTrue(def.isBoss)
            } else {
                assertFalse("Abyss floor $floor should not spawn boss", enemy.isBoss)
                assertFalse(def.isBoss)
            }
        }
    }
}
