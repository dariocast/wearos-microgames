package com.wearos.arcanedungeon.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class MagicSchool {
    FLAME,
    FROST,
    NATURE,
    STORM,
    SHADOW,
}

@Serializable
enum class Rarity {
    STARTER,
    COMMON,
    UNCOMMON,
    RARE,
    BOSS,
}

enum class AscensionRank(
    val rankNumber: Int,
    val titleIt: String,
) {
    NOVICE(1, "Novizio"),
    ADEPT(2, "Adepto"),
    ARCHMAGE(3, "Arcimago"),
}

@Serializable
data class CharacterDef(
    val id: String,
    val name: String,
    val school: MagicSchool,
    val rarity: Rarity,
    val spriteBase: String,
    val baseHp: Int,
    val baseAtk: Int,
    val baseDef: Int,
    val baseSpd: Int,
    val basicMoveName: String,
    val specialMoveName: String,
    val specialMultiplier: Float,
    val minFloor: Int,
    val maxFloor: Int,
    val isBoss: Boolean,
    val lore: String,
)

@Serializable
data class CatalogRoot(
    val version: Int,
    val characters: List<CharacterDef>,
)

@Serializable
data class OwnedCharacter(
    val characterId: String,
    val xp: Int,
    val bond: Int,
)

@Serializable
data class RunMemberState(
    val characterId: String,
    val currentHp: Int,
    val maxHp: Int,
    val specialCharges: Int,
)

@Serializable
data class BattleEnemyState(
    val characterId: String,
    val level: Int,
    val currentHp: Int,
    val maxHp: Int,
    val chargeCount: Int,
    val isBoss: Boolean,
)

@Serializable
data class ActiveRunState(
    val floor: Int,
    val startCheckpoint: Int,
    val team: List<RunMemberState>,
    val activeIndex: Int,
    val enemy: BattleEnemyState,
    val runes: Int,
    val elixirs: Int,
    val pendingAltar: Boolean = false,
    val needsForcedSwitch: Boolean = false,
)

@Serializable
data class SaveState(
    val schemaVersion: Int = 1,
    val hasSeenTutorial: Boolean = false,
    val hasStarter: Boolean = false,
    val unlockedCheckpointFloor: Int = 1,
    val highestFloorReached: Int = 1,
    val teamIds: List<String> = emptyList(),
    val owned: Map<String, OwnedCharacter> = emptyMap(),
    val activeRun: ActiveRunState? = null,
)
