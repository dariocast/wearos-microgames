package com.wearos.arcanedungeon.domain

/**
 * Centralized numerical balance and input tuning constants for Arcane Dungeon.
 */
object GameBalance {
    // Progression & Team Limits
    const val MAX_LEVEL = 50
    const val MAX_TEAM_SIZE = 3
    const val MAX_SPECIAL_CHARGES = 3
    const val ENEMY_MAX_CHARGES = 3

    // Ascension Thresholds & Multipliers
    const val RANK_2_LEVEL = 10
    const val RANK_3_LEVEL = 25
    const val RANK_2_STAT_MULTIPLIER = 1.20f
    const val RANK_3_STAT_MULTIPLIER = 1.45f
    const val RANK_2_SPECIAL_BONUS = 1.15f
    const val RANK_3_SPECIAL_BONUS = 1.30f

    // Bond / Duplicate Infusion
    const val MAX_BOND_LEVEL = 10
    const val BOND_BONUS_PER_LEVEL = 0.02f
    const val DUPLICATE_INFUSION_XP_BASE = 35

    // XP Curve & Combat Rewards
    const val XP_BASE_PER_LEVEL = 25
    const val XP_LEVEL_EXPONENT = 1.6f
    const val XP_BENCH_SHARE_RATIO = 0.40f
    const val XP_REWARD_BASE = 20
    const val XP_REWARD_PER_LEVEL = 8
    const val BOSS_XP_MULTIPLIER = 2.0f

    // Starting Run Resources & Healing
    const val STARTING_RUNES = 3
    const val STARTING_ELIXIRS = 2
    const val POST_FLOOR_HEAL_RATIO = 0.15f
    const val ELIXIR_HEAL_RATIO = 0.50f
    const val ALTAR_HEAL_RATIO = 0.50f
    const val ALTAR_REVIVE_RATIO = 0.30f
    const val ALTAR_BONUS_RUNES = 2

    // Dungeon Structure
    const val BIOME_SIZE_FLOORS = 5
    const val ALTAR_INTERVAL_IN_BIOME = 3

    // Elemental Type Chart
    const val TYPE_EFFECTIVE_MULTIPLIER = 1.5f
    const val TYPE_RESISTED_MULTIPLIER = 0.7f
    const val TYPE_NEUTRAL_MULTIPLIER = 1.0f

    // Damage Calculation
    const val BASE_DAMAGE_VARIANCE_MIN = 0.92f
    const val BASE_DAMAGE_VARIANCE_MAX = 1.08f
    const val CRIT_CHANCE = 0.08f
    const val CRIT_MULTIPLIER = 1.5f
    const val MIN_DAMAGE = 1

    // Capture / Seal Rules
    const val BOSS_CAPTURE_HP_THRESHOLD = 0.30f
    const val BASE_CAPTURE_RATE_COMMON = 0.45f
    const val BASE_CAPTURE_RATE_UNCOMMON = 0.35f
    const val BASE_CAPTURE_RATE_RARE = 0.25f
    const val BASE_CAPTURE_RATE_BOSS = 0.18f

    // Wear OS Rotary Input
    const val ROTARY_PIXELS_PER_DETENT = 48f
}
