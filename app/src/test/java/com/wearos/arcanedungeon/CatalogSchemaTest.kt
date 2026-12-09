package com.wearos.arcanedungeon

import com.wearos.arcanedungeon.domain.model.CatalogRoot
import com.wearos.arcanedungeon.domain.model.MagicSchool
import com.wearos.arcanedungeon.domain.model.Rarity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogSchemaTest {
    @Test
    fun catalogHas15ValidCharactersAnd3StartersAnd3Bosses() {
        val raw = File("src/main/assets/catalog.json").readText()
        val catalog = Json.decodeFromString<CatalogRoot>(raw)
        assertEquals(1, catalog.version)
        assertEquals(15, catalog.characters.size)
        assertEquals(15, catalog.characters.map { it.id }.toSet().size)
        assertEquals(15, catalog.characters.map { it.spriteBase }.toSet().size)
        val starters = catalog.characters.filter { it.rarity == Rarity.STARTER }
        assertEquals(3, starters.size)
        assertEquals(
            setOf(MagicSchool.FLAME, MagicSchool.FROST, MagicSchool.NATURE),
            starters.map { it.school }.toSet(),
        )
        val bosses = catalog.characters.filter { it.isBoss }.associateBy { it.minFloor }
        assertEquals(setOf(5, 10, 15), bosses.keys)
        assertTrue(bosses.values.all { it.rarity == Rarity.BOSS && it.maxFloor == it.minFloor })
        assertTrue(
            catalog.characters.all {
                it.baseHp > 0 &&
                    it.baseAtk > 0 &&
                    it.baseDef > 0 &&
                    it.baseSpd > 0 &&
                    it.specialMultiplier > 1.0f &&
                    it.name.isNotBlank() &&
                    it.basicMoveName.isNotBlank() &&
                    it.specialMoveName.isNotBlank() &&
                    it.lore.isNotBlank()
            },
        )
    }
}
