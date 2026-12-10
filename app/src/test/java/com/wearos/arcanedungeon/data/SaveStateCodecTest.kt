package com.wearos.arcanedungeon.data

import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import com.wearos.arcanedungeon.domain.model.RunMemberState
import com.wearos.arcanedungeon.domain.model.SaveState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveStateCodecTest {
    private val validIds = setOf(
        "ember_apprentice",
        "frost_apprentice",
        "grove_apprentice",
        "living_tome",
        "cinder_imp",
    )

    @Test
    fun roundTripPreservesFullSaveStateIncludingActiveRun() {
        val original = SaveState(
            schemaVersion = 1,
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 8,
            teamIds = listOf("ember_apprentice", "living_tome"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter(characterId = "ember_apprentice", xp = 120, bond = 2),
                "living_tome" to OwnedCharacter(characterId = "living_tome", xp = 45, bond = 1),
            ),
            activeRun = ActiveRunState(
                floor = 7,
                startCheckpoint = 6,
                team = listOf(
                    RunMemberState(
                        characterId = "ember_apprentice",
                        currentHp = 24,
                        maxHp = 35,
                        specialCharges = 2,
                    ),
                    RunMemberState(
                        characterId = "living_tome",
                        currentHp = 18,
                        maxHp = 26,
                        specialCharges = 1,
                    ),
                ),
                activeIndex = 1,
                enemy = BattleEnemyState(
                    characterId = "cinder_imp",
                    level = 7,
                    currentHp = 19,
                    maxHp = 38,
                    chargeCount = 1,
                    isBoss = false,
                ),
                runes = 4,
                elixirs = 1,
                pendingAltar = true,
                needsForcedSwitch = false,
            ),
        )

        val encoded = SaveStateCodec.encode(original)
        val decoded = SaveStateCodec.decodeOrDefault(encoded, validIds)

        assertEquals(original, decoded)
    }

    @Test
    fun corruptedOrBlankOrNullJsonReturnsCleanDefaultSaveState() {
        assertEquals(SaveState(), SaveStateCodec.decodeOrDefault(null, validIds))
        assertEquals(SaveState(), SaveStateCodec.decodeOrDefault("", validIds))
        assertEquals(SaveState(), SaveStateCodec.decodeOrDefault("   \n\t ", validIds))
        assertEquals(SaveState(), SaveStateCodec.decodeOrDefault("{bad json", validIds))
        assertEquals(SaveState(), SaveStateCodec.decodeOrDefault("[]", validIds))
    }

    @Test
    fun unknownSchemaVersionResetsSafelyToDefault() {
        val futureSave = SaveState(
            schemaVersion = 99,
            hasStarter = true,
            unlockedCheckpointFloor = 11,
            highestFloorReached = 14,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 300, bond = 3),
            ),
        )
        val encoded = SaveStateCodec.encode(futureSave)
        val decoded = SaveStateCodec.decodeOrDefault(encoded, validIds)

        assertEquals(SaveState(), decoded)
    }

    @Test
    fun staleCharacterIdsArePrunedAndInvalidActiveRunIsDropped() {
        val staleSave = SaveState(
            schemaVersion = 1,
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 7,
            teamIds = listOf("removed_hero", "ember_apprentice", "another_removed"),
            owned = mapOf(
                "removed_hero" to OwnedCharacter("removed_hero", xp = 200, bond = 1),
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 80, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 6,
                startCheckpoint = 6,
                team = listOf(
                    RunMemberState("removed_hero", currentHp = 10, maxHp = 20, specialCharges = 0),
                    RunMemberState("ember_apprentice", currentHp = 20, maxHp = 28, specialCharges = 1),
                ),
                activeIndex = 0,
                enemy = BattleEnemyState(
                    characterId = "cinder_imp",
                    level = 6,
                    currentHp = 25,
                    maxHp = 25,
                    chargeCount = 0,
                    isBoss = false,
                ),
                runes = 3,
                elixirs = 2,
            ),
        )

        val decoded = SaveStateCodec.decodeOrDefault(SaveStateCodec.encode(staleSave), validIds)

        assertTrue(decoded.hasStarter)
        assertEquals(listOf("ember_apprentice"), decoded.teamIds)
        assertEquals(setOf("ember_apprentice"), decoded.owned.keys)
        assertNull(decoded.activeRun)
    }

    @Test
    fun staleEnemyInActiveRunDropsActiveRunWhileKeepingValidRoster() {
        val staleEnemySave = SaveState(
            schemaVersion = 1,
            hasStarter = true,
            unlockedCheckpointFloor = 1,
            highestFloorReached = 3,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 30, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 3,
                startCheckpoint = 1,
                team = listOf(
                    RunMemberState("ember_apprentice", currentHp = 28, maxHp = 28, specialCharges = 1),
                ),
                activeIndex = 0,
                enemy = BattleEnemyState(
                    characterId = "removed_enemy",
                    level = 3,
                    currentHp = 20,
                    maxHp = 20,
                    chargeCount = 0,
                    isBoss = false,
                ),
                runes = 3,
                elixirs = 2,
            ),
        )

        val decoded = SaveStateCodec.decodeOrDefault(SaveStateCodec.encode(staleEnemySave), validIds)

        assertTrue(decoded.hasStarter)
        assertEquals(listOf("ember_apprentice"), decoded.teamIds)
        assertNull(decoded.activeRun)
    }

    @Test
    fun pruningAllTeamMembersClearsHasStarterForConsistency() {
        val onlyStaleSave = SaveState(
            schemaVersion = 1,
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 6,
            teamIds = listOf("removed_hero"),
            owned = mapOf(
                "removed_hero" to OwnedCharacter("removed_hero", xp = 100, bond = 1),
            ),
        )

        val decoded = SaveStateCodec.decodeOrDefault(SaveStateCodec.encode(onlyStaleSave), validIds)

        assertFalse(decoded.hasStarter)
        assertTrue(decoded.teamIds.isEmpty())
        assertTrue(decoded.owned.isEmpty())
        assertNull(decoded.activeRun)
    }

    @Test
    fun invalidActiveIndexOrEmptyRunTeamDropsActiveRunAndSanitizesTeamIds() {
        val malformedRunSave = SaveState(
            schemaVersion = 1,
            hasStarter = true,
            unlockedCheckpointFloor = 0,
            highestFloorReached = 0,
            teamIds = listOf(
                "ember_apprentice",
                "ember_apprentice",
                "frost_apprentice",
                "grove_apprentice",
                "living_tome",
            ),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 10, bond = 0),
                "frost_apprentice" to OwnedCharacter("frost_apprentice", xp = 10, bond = 0),
                "grove_apprentice" to OwnedCharacter("grove_apprentice", xp = 10, bond = 0),
                "living_tome" to OwnedCharacter("living_tome", xp = 10, bond = 0),
            ),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(
                    RunMemberState("ember_apprentice", currentHp = 20, maxHp = 28, specialCharges = 0),
                ),
                activeIndex = 3,
                enemy = BattleEnemyState(
                    characterId = "cinder_imp",
                    level = 2,
                    currentHp = 20,
                    maxHp = 20,
                    chargeCount = 0,
                    isBoss = false,
                ),
                runes = 3,
                elixirs = 2,
            ),
        )

        val decoded = SaveStateCodec.decodeOrDefault(SaveStateCodec.encode(malformedRunSave), validIds)

        assertEquals(1, decoded.unlockedCheckpointFloor)
        assertEquals(1, decoded.highestFloorReached)
        assertEquals(listOf("ember_apprentice", "frost_apprentice", "grove_apprentice"), decoded.teamIds)
        assertNull(decoded.activeRun)

        val emptyTeamRunSave = malformedRunSave.copy(
            activeRun = malformedRunSave.activeRun!!.copy(team = emptyList(), activeIndex = 0),
        )
        assertNull(SaveStateCodec.decodeOrDefault(SaveStateCodec.encode(emptyTeamRunSave), validIds).activeRun)
    }

    @Test
    fun legacyJsonWithoutHasSeenTutorialDefaultsToFalseWhilePreservingSave() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "hasStarter": true,
              "unlockedCheckpointFloor": 6,
              "highestFloorReached": 7,
              "teamIds": ["ember_apprentice"],
              "owned": {
                "ember_apprentice": { "characterId": "ember_apprentice", "xp": 120, "bond": 1 }
              },
              "activeRun": null
            }
        """.trimIndent()

        val decoded = SaveStateCodec.decodeOrDefault(legacyJson, validIds)

        assertFalse(decoded.hasSeenTutorial)
        assertTrue(decoded.hasStarter)
        assertEquals(6, decoded.unlockedCheckpointFloor)
        assertEquals(listOf("ember_apprentice"), decoded.teamIds)
        assertEquals(120, decoded.owned["ember_apprentice"]?.xp)
    }
}
