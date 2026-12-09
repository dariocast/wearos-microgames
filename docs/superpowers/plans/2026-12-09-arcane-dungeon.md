# Arcane Dungeon Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build *Arcane Dungeon* (v1), a standalone offline-first Wear OS turn-based fantasy RPG & creature collector for Pixel Watch 4 featuring 33 Antigravity-generated pixel art assets, rotary crown + haptic controls, atomic per-turn DataStore persistence, and a quick-launch Wear OS Tile.

**Architecture:** A pure Kotlin `domain/` game engine (100% JVM unit-tested) decoupled from Android `data/` (`catalog.json`, `DataStore`, `SpriteRepository`) and Wear OS Compose `ui/` (`Canvas` with `FilterQuality.None`, custom rotary arc menu, `SwipeDismissableNavHost`), plus a ProtoLayout `tile/` launcher. All pixel art sources live in `art/raw/` (generated via `image-generator`) and are processed deterministically into `app/src/main/assets/` via `tools/process_sprites.py`.

**Tech Stack:** Kotlin `2.1.21`, Gradle `8.14` (cached at `/Users/dariocastellano/.gradle/wrapper/dists/gradle-8.14-all/c2qonpi39x1mddn7hk5gh9iqj/gradle-8.14/bin/gradle`), AGP `8.10.1`, OpenJDK 21, `androidx.compose:compose-bom:2025.12.00`, `androidx.wear.compose:compose-foundation:1.7.2`, `androidx.wear.compose:compose-material3:1.7.2`, `androidx.wear.compose:compose-navigation:1.7.2`, `androidx.datastore:datastore-preferences:1.3.0`, `kotlinx-serialization-json:1.8.1`, `androidx.wear.tiles:tiles:1.6.2`, `androidx.wear.protolayout:protolayout-material3:1.4.2`, JUnit 4 + `kotlinx-coroutines-test`, Python 3.12 + Pillow via `uv run`.

**Spec:** [`arcane-dungeon/docs/superpowers/specs/2026-12-08-arcane-dungeon-design.md`](../specs/2026-12-08-arcane-dungeon-design.md)

## Global Constraints

- Independent project folder: `wearos-microgames/arcane-dungeon/`, provisional package `com.wearos.arcanedungeon`.
- Target hardware: Pixel Watch 4 (Wear OS 5+, circular OLED `#000000`, haptic rotating crown); `minSdk = 30`, `compileSdk = 36`, `targetSdk = 35`; standalone (`com.google.android.wearable.standalone=true`), zero smartphone companion, zero network, zero Health Services / step sensors, zero audio.
- Pixel art rendered exclusively with `FilterQuality.None` (nearest-neighbor); data-driven via `assets/catalog.json`, `assets/sprites/`, `assets/icons/`; fallback procedural pixel sprite if any PNG is missing/corrupt.
- Original fantasy-medieval magic world: zero copyrighted Harry Potter proper nouns or references.
- Atomic auto-save after every resolved turn and camp/party change; runtime smoothness always verified on `release` build (R8 enabled with serialization keep rules).

## Review Focus

1. **Corrupted DataStore JSON / unknown `schemaVersion` / stale `characterId` removed from `catalog.json`** → must recover cleanly without crashing (pinned in Task 4: `SaveStateCodecTest`).
2. **High-frequency sub-threshold crown micro-deltas & large flick bursts** → `RotaryAccumulator` must accumulate cleanly across fractional events and wrap safely across 4 actions without skipping or OOB (pinned in Task 6: `RotaryAccumulatorTest`).
3. **Active fighter fainting mid-turn & full-party wipe** → forced switch to a living teammate must NOT grant the enemy a free extra attack; when all party members hit `0 HP`, run ends cleanly while preserving all permanent XP/levels/roster/checkpoints (pinned in Task 3: `TurnResolverTest`, `RunManagerTest`).
4. **Invalid battle actions** (`Speciale` with `< 3` charges, `Sigillo` with `0` runes or Boss `HP > 30%`, `Elisir` on `0 HP` ally or with `0` elixirs, switching to self or `0 HP` ally) → rejected as no-ops without consuming turns, charges, resources, or triggering enemy attack (pinned in Task 3: `TurnResolverTest`).
5. **Missing or corrupt sprite/icon PNG or missing `_r2`/`_r3` evolution file** → `_r3` falls back to `_r2` → base PNG → procedural pixel-art fallback colored by `MagicSchool`, never throwing (pinned in Task 4: `SpritePathResolverTest`).

## File Structure Map

```text
arcane-dungeon/
├── .gitignore
├── build.gradle.kts / settings.gradle.kts / gradle/libs.versions.toml / gradlew
├── README.md
├── art/raw/                              # High-res generated artwork sources (excluded from APK)
├── tools/
│   ├── process_sprites.py                # Flood-fill chroma removal, centered square crop, nearest-neighbor PNG export
│   ├── test_process_sprites.py           # Unit tests for sprite processing pipeline
│   ├── generate_ui_icons.py              # Crisp 16x16 UI/school/resource pixel icons generator/refiner
│   └── audit_assets.py                   # Verifies all 33 Art Manifest files, sizes, RGBA alpha, and catalog.json sync
└── app/
    ├── build.gradle.kts / proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── assets/
        │   │   ├── catalog.json          # 15 characters (3 starters + 9 biome creatures + 3 bosses)
        │   │   ├── sprites/*.png         # 21 sprites (18 @ 32x32, 3 bosses @ 48x48)
        │   │   └── icons/*.png           # 11 HUD/school/resource icons (@ 16x16)
        │   ├── res/mipmap-*/             # Wear OS launcher icon generated from ic_launcher_source.png
        │   └── java/com/wearos/arcanedungeon/
        │       ├── MainActivity.kt
        │       ├── domain/
        │       │   ├── GameBalance.kt
        │       │   ├── model/GameModels.kt
        │       │   └── engine/           # TypeChart, AscensionRules, DamageCalculator, CaptureCalculator, EncounterGenerator, RunManager, TurnResolver
        │       ├── data/                 # CatalogRepository, SaveStateCodec, SaveRepository, SpritePathResolver, SpriteRepository
        │       ├── ui/
        │       │   ├── GameViewModel.kt
        │       │   ├── theme/Theme.kt
        │       │   ├── haptics/WearHapticsController.kt
        │       │   ├── components/       # PixelSprite, HpBar, RotaryAccumulator, RotaryArcMenu
        │       │   └── screens/          # StarterScreen, BattleScreen, AltarScreen, BaseCampScreen, TeamScreen, GrimoireScreen
        │       └── tile/DungeonTileService.kt
        └── test/java/com/wearos/arcanedungeon/  # Pure JVM unit tests for domain, data, and UI state
```

---

### Task 1: Project Scaffold, Gradle Wrapper, Domain Models & `catalog.json`

**Files:**
- Create: `arcane-dungeon/.gitignore`
- Create: `arcane-dungeon/settings.gradle.kts`
- Create: `arcane-dungeon/build.gradle.kts`
- Create: `arcane-dungeon/gradle/libs.versions.toml`
- Create: `arcane-dungeon/app/build.gradle.kts`
- Create: `arcane-dungeon/app/proguard-rules.pro`
- Create: `arcane-dungeon/app/src/main/AndroidManifest.xml`
- Create: `arcane-dungeon/app/src/main/assets/catalog.json`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/model/GameModels.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/GameBalance.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/CatalogSchemaTest.kt`

**Interfaces:**
- Consumes: Spec Section 3 (SDK config), Section 5 (mechanics constants), Section 6.3–6.4 (`catalog.json` schema & 15 roster definitions).
- Produces:
  - `enum class MagicSchool { FLAME, FROST, NATURE, STORM, SHADOW }`
  - `enum class Rarity { STARTER, COMMON, UNCOMMON, RARE, BOSS }`
  - `enum class AscensionRank(val rankNumber: Int, val titleIt: String)` (`NOVICE`, `ADEPT`, `ARCHMAGE`)
  - `@Serializable data class CharacterDef(...)`, `CatalogRoot(val version: Int, val characters: List<CharacterDef>)`
  - `@Serializable data class OwnedCharacter(val characterId: String, val xp: Int, val bond: Int)`
  - `@Serializable data class RunMemberState(val characterId: String, val currentHp: Int, val maxHp: Int, val specialCharges: Int)`
  - `@Serializable data class BattleEnemyState(val characterId: String, val level: Int, val currentHp: Int, val maxHp: Int, val chargeCount: Int, val isBoss: Boolean)`
  - `@Serializable data class ActiveRunState(val floor: Int, val startCheckpoint: Int, val team: List<RunMemberState>, val activeIndex: Int, val enemy: BattleEnemyState, val runes: Int, val elixirs: Int, val pendingAltar: Boolean = false, val needsForcedSwitch: Boolean = false)`
  - `@Serializable data class SaveState(val schemaVersion: Int = 1, val hasStarter: Boolean = false, val unlockedCheckpointFloor: Int = 1, val highestFloorReached: Int = 1, val teamIds: List<String> = emptyList(), val owned: Map<String, OwnedCharacter> = emptyMap(), val activeRun: ActiveRunState? = null)`
  - `object GameBalance` (all XP curve, damage, capture, starting resource, heal %, and rotary threshold constants).

- [ ] **Step 1: Initialize standalone git repo & Gradle wrapper in `arcane-dungeon/`**

Run `git init` in `arcane-dungeon/`, write `.gitignore` (ignore `.gradle/`, `build/`, `local.properties`, `.idea/`, `*.apk`, `*.aab`), `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml` (Kotlin `2.1.21`, AGP `8.10.1`, Compose BOM `2025.12.00`, Wear Compose `1.7.2`, DataStore `1.3.0`, Serialization `1.8.1`, Tiles `1.6.2`, ProtoLayout `1.4.2`), `app/build.gradle.kts` (`minSdk = 30`, `compileSdk = 36`, `targetSdk = 35`, `isMinifyEnabled = true` on `release`, Compose + Serialization plugins), `app/proguard-rules.pro` (keep `@Serializable` classes & companion serializers), and `AndroidManifest.xml` (`uses-feature android.hardware.type.watch`, `meta-data com.google.android.wearable.standalone=true`, `WAKE_LOCK` / `VIBRATE`). Generate wrapper with `/Users/dariocastellano/.gradle/wrapper/dists/gradle-8.14-all/c2qonpi39x1mddn7hk5gh9iqj/gradle-8.14/bin/gradle wrapper --gradle-version 8.14`.

- [ ] **Step 2: Write `GameModels.kt`, `GameBalance.kt`, and `assets/catalog.json`**

Create all `@Serializable` domain models above and `GameBalance` (constants: `MAX_LEVEL = 50`, `MAX_TEAM_SIZE = 3`, `MAX_SPECIAL_CHARGES = 3`, `STARTING_RUNES = 3`, `STARTING_ELIXIRS = 2`, `POST_FLOOR_HEAL_RATIO = 0.15f`, `ELIXIR_HEAL_RATIO = 0.50f`, `ALTAR_HEAL_RATIO = 0.50f`, `ALTAR_REVIVE_RATIO = 0.30f`, `BOSS_CAPTURE_HP_THRESHOLD = 0.30f`, `ROTARY_PIXELS_PER_DETENT = 48f`). Populate `app/src/main/assets/catalog.json` with all 15 characters from Section 6.4 (`ember_apprentice`, `frost_apprentice`, `grove_apprentice`, `living_tome`, `stone_gargoyle`, `cellar_alchemist_boss`, `spore_imp`, `mist_owl`, `rune_wolf`, `thorn_sentinel`, `elder_stag_boss`, `amber_golem`, `storm_conjurer`, `shade_knight`, `astral_archmage_boss`) with Italian names/lore, original moves, and balanced base stats.

- [ ] **Step 3: Write the failing `CatalogSchemaTest.kt`**

```kotlin
class CatalogSchemaTest {
    @Test fun catalogHas15ValidCharactersAnd3StartersAnd3Bosses() {
        val raw = File("src/main/assets/catalog.json").readText()
        val catalog = Json.decodeFromString<CatalogRoot>(raw)
        assertEquals(15, catalog.characters.size)
        assertEquals(15, catalog.characters.map { it.id }.toSet().size)
        assertEquals(15, catalog.characters.map { it.spriteBase }.toSet().size)
        val starters = catalog.characters.filter { it.rarity == Rarity.STARTER }
        assertEquals(setOf(MagicSchool.FLAME, MagicSchool.FROST, MagicSchool.NATURE), starters.map { it.school }.toSet())
        val bosses = catalog.characters.filter { it.isBoss }.associateBy { it.minFloor }
        assertEquals(setOf(5, 10, 15), bosses.keys)
        assertTrue(catalog.characters.all { it.baseHp > 0 && it.baseAtk > 0 && it.baseDef > 0 && it.baseSpd > 0 && it.specialMultiplier > 1.0f })
    }
}
```

- [ ] **Step 4: Run tests to verify build & schema test pass**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.CatalogSchemaTest"`
Expected: `BUILD SUCCESSFUL` and `1 test, 0 failures`. (If `test` first fails due to missing asset working directory in Gradle, ensure `testOptions.unitTests.all { workingDir = projectDir }` or use `File("app/src/main/assets/catalog.json")` / `File("src/main/assets/catalog.json")` consistently via Gradle's module dir.)

- [ ] **Step 5: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "feat: scaffold Wear OS project, domain models, and 15-character catalog"
```

---

### Task 2: Combat Math, Ascension & Encounter Engine (Pure Kotlin TDD)

**Files:**
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/engine/TypeChart.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/engine/AscensionRules.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/engine/DamageCalculator.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/engine/CaptureCalculator.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/engine/EncounterGenerator.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/domain/engine/CombatMathTest.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/domain/engine/EncounterGeneratorTest.kt`

**Interfaces:**
- Consumes: `domain/model/GameModels.kt`, `domain/GameBalance.kt`.
- Produces:
  - `data class EffectiveStats(val maxHp: Int, val atk: Int, val def: Int, val spd: Int, val level: Int, val rank: AscensionRank)`
  - `data class DamageResult(val damage: Int, val multiplier: Float, val isCritical: Boolean)`
  - `object TypeChart { fun multiplier(attacker: MagicSchool, defender: MagicSchool): Float }`
  - `object AscensionRules { fun levelForXp(xp: Int): Int; fun xpRequiredForLevel(level: Int): Int; fun rankForLevel(level: Int): AscensionRank; fun effectiveStats(def: CharacterDef, level: Int, bond: Int): EffectiveStats; fun effectiveStats(def: CharacterDef, owned: OwnedCharacter): EffectiveStats }`
  - `object DamageCalculator { fun compute(atk: Int, def: Int, attackerSchool: MagicSchool, defenderSchool: MagicSchool, moveMultiplier: Float, random: Random): DamageResult }`
  - `object CaptureCalculator { fun canAttemptSeal(enemy: BattleEnemyState): Boolean; fun sealProbability(enemy: BattleEnemyState, def: CharacterDef): Float; fun attemptSeal(enemy: BattleEnemyState, def: CharacterDef, random: Random): Boolean }`
  - `object EncounterGenerator { fun generate(floor: Int, catalog: List<CharacterDef>, random: Random): BattleEnemyState }`

- [ ] **Step 1: Write failing unit tests in `CombatMathTest.kt` and `EncounterGeneratorTest.kt`**

Assert exact spec behavior:
- `TypeChart`: `FLAME > NATURE` (`1.5f`), `NATURE > STORM` (`1.5f`), `STORM > FROST` (`1.5f`), `FROST > FLAME` (`1.5f`), reversed matchups return `0.7f`, `SHADOW vs SHADOW` returns `1.5f`, `SHADOW` vs any elemental (and vice versa) returns `1.0f`.
- `AscensionRules`: Lv `1..9` → `NOVICE`, Lv `10..24` → `ADEPT` (+20% rank multiplier), Lv `25..50` → `ARCHMAGE` (+45% rank multiplier), XP capped cleanly at Lv `50`, `bond = 10` adds `+20%` (`bond > 10` clamps at `+20%`).
- `DamageCalculator`: always returns `damage >= 1`; `FLAME` attacking `NATURE` deals strictly more damage than `FLAME` attacking `FROST` at equal RNG seed; `specialMultiplier` scales output.
- `CaptureCalculator`: `canAttemptSeal` returns `false` for Boss when `currentHp / maxHp > 0.30f` and `true` at `<= 0.30f`; lower enemy HP yields strictly higher `sealProbability` clamped in `[0.05f, 0.95f]`.
- `EncounterGenerator`: floors `5`, `10`, `15` always spawn the biome Boss; floors `1..4`, `6..9`, `11..14` spawn non-boss characters matching `minFloor..maxFloor`; floor `16+` (Endless Abyss) scales `level >= floor` and spawns valid characters (with boss every 5th floor `20, 25, ...`).

- [ ] **Step 2: Run tests to verify they fail**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.domain.engine.*"`
Expected: FAIL with unresolved symbols (`TypeChart`, `AscensionRules`, etc.).

- [ ] **Step 3: Implement `TypeChart`, `AscensionRules`, `DamageCalculator`, `CaptureCalculator`, and `EncounterGenerator`**

Keep all functions pure, deterministic with injected `kotlin.random.Random`, and driven by `GameBalance` constants.

- [ ] **Step 4: Run tests to verify they pass**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.domain.engine.*"`
Expected: PASS (all cases green).

- [ ] **Step 5: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "feat(domain): implement type chart, ascension rules, combat math, and encounter generator"
```

---

### Task 3: Turn Resolver, Run Manager, Altars & Progression (Pure Kotlin TDD)

**Files:**
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/engine/RunManager.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/domain/engine/TurnResolver.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/domain/engine/RunManagerTest.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/domain/engine/TurnResolverTest.kt`

**Interfaces:**
- Consumes: `GameModels`, `GameBalance`, `TypeChart`, `AscensionRules`, `DamageCalculator`, `CaptureCalculator`, `EncounterGenerator`.
- Produces:
  - `sealed interface BattleAction { data object Attack; data object Special; data object Seal; data class Switch(val targetIndex: Int); data class UseElixir(val targetIndex: Int) }`
  - `enum class AltarChoice { GAIN_RUNES, HEAL_PARTY }`
  - `sealed interface BattleAnimEvent { data class PlayerStrike(val damage: Int, val multiplier: Float, val isSpecial: Boolean, val school: MagicSchool); data class EnemyStrike(val damage: Int, val multiplier: Float, val isSpecial: Boolean, val school: MagicSchool); data class SealAttempt(val captured: Boolean, val pulses: Int = 3); data class Heal(val memberIndex: Int, val amount: Int); data class SwitchMember(val newIndex: Int); data class Victory(val xpActive: Int, val xpBench: Int, val capturedId: String?, val infusedDuplicate: Boolean, val unlockedCheckpoint: Int?); data object Defeat }`
  - `data class TurnResolution(val accepted: Boolean, val saveState: SaveState, val events: List<BattleAnimEvent>, val runEnded: Boolean, val victoryFloorCleared: Int? = null)`
  - `object RunManager { fun chooseStarter(save: SaveState, starterId: String, catalogMap: Map<String, CharacterDef>, random: Random): SaveState; fun setTeam(save: SaveState, teamIds: List<String>): SaveState; fun startRun(save: SaveState, checkpointFloor: Int, catalog: List<CharacterDef>, random: Random): SaveState; fun applyAltar(save: SaveState, choice: AltarChoice, catalog: List<CharacterDef>, random: Random): SaveState; fun retreatFromRun(save: SaveState): SaveState }`
  - `object TurnResolver { fun isEnemySpecialTelegraphed(enemy: BattleEnemyState): Boolean; fun resolve(save: SaveState, action: BattleAction, catalog: List<CharacterDef>, random: Random): TurnResolution }`

- [ ] **Step 1: Write failing tests in `RunManagerTest.kt` and `TurnResolverTest.kt`**

Cover every spec mechanic plus Review Focus #3 and #4:
- `RunManagerTest`:
  - `chooseStarter` grants starter at Lv 1, adds to `teamIds`, starts Floor 1 run with `runes = 3`, `elixirs = 2`, 100% HP.
  - `startRun` only allows unlocked checkpoints (`1, 6, 11, 16` up to `unlockedCheckpointFloor`) and initializes `specialCharges = 0`.
  - `applyAltar`: `GAIN_RUNES` adds `+2` runes; `HEAL_PARTY` heals living allies by 50% and revives `0 HP` allies at 30% maxHp, clears `pendingAltar`, advances to next floor with 15% post-floor heal or starts next encounter.
- `TurnResolverTest`:
  - `Attack` applies elemental `TypeChart`, increments player `specialCharges` up to 3 (persisting across floors/switches).
  - `Special` consumes 3 charges; if `specialCharges < 3`, returns `accepted = false` without changing HP, enemy charges, or triggering enemy turn (**Review Focus #4**).
  - `Seal` with `runes == 0` or Boss `HP > 30%` returns `accepted = false` without consuming rune/turn (**Review Focus #4**).
  - `Seal` success when team `< 3` slots adds captured creature at **enemy's floor level** directly into free team slot at full HP; when team has 3 slots adds to `owned`; duplicate capture infuses Essence (`+XP` + `+1 bond` capped at 10); awards full XP (`100%` active, `40%` bench), advances floor, triggers Altar at Floor 3 / post-Boss, and unlocks next biome checkpoint if Boss (**Review Focus #3/Spec**).
  - `UseElixir` heals living target by 50% maxHp and consumes 1 elixir; targeting a `0 HP` ally or when `elixirs == 0` returns `accepted = false` (**Review Focus #4**).
  - `Switch` to self or `0 HP` ally returns `accepted = false`; valid switch preserves `specialCharges` of swapped member.
  - Enemy builds `+1` charge per normal attack and uses `Speciale` on the turn after `chargeCount == 3` (`isEnemySpecialTelegraphed == true`), resetting `chargeCount = 0`.
  - Active fighter fainting mid-turn with living bench teammate sets `needsForcedSwitch = true` (or forced `Switch` resolves without giving enemy an extra attack) (**Review Focus #3**).
  - Full party wipe (`all 0 HP`) sets `activeRun = null`, `runEnded = true`, emits `Defeat`, and preserves all gained XP, levels, captured characters, bonds, and `unlockedCheckpointFloor` (**Review Focus #3**).

- [ ] **Step 2: Run tests to verify they fail**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.domain.engine.*"`
Expected: FAIL with missing `RunManager` / `TurnResolver`.

- [ ] **Step 3: Implement `RunManager.kt` and `TurnResolver.kt`**

Ensure clean separation between turn validation, player action resolution, enemy counter-action (skipped if encounter ended or forced-switch is resolving), victory/capture reward distribution (including level-up `maxHp` recalculation in `owned`), and floor transition / Altar gating (`floor == 3` or `floor % 5 == 0`).

- [ ] **Step 4: Run tests to verify they pass**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.domain.engine.*"`
Expected: PASS (all unit tests green).

- [ ] **Step 5: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "feat(domain): implement TurnResolver, RunManager, capture/XP rewards, and altars"
```

---

### Task 4: Data Layer — `CatalogRepository`, `SaveRepository` (DataStore) & `SpriteRepository`

**Files:**
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/data/CatalogRepository.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/data/SaveStateCodec.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/data/SaveRepository.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/data/SpritePathResolver.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/data/SpriteRepository.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/data/SaveStateCodecTest.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/data/SpritePathResolverTest.kt`

**Interfaces:**
- Consumes: `domain/model/GameModels.kt`, `domain/engine/AscensionRules.kt`.
- Produces:
  - `class CatalogRepository(private val assetManager: AssetManager) { fun load(): List<CharacterDef> }`
  - `object SaveStateCodec { fun encode(state: SaveState): String; fun decodeOrDefault(raw: String?, validCharacterIds: Set<String>): SaveState }`
  - `class SaveRepository(private val context: Context, private val validCharacterIds: Set<String>) { val saveFlow: Flow<SaveState>; suspend fun save(state: SaveState) }`
  - `object SpritePathResolver { fun candidatePaths(spriteBase: String, rank: AscensionRank): List<String>; fun resolveExisting(spriteBase: String, rank: AscensionRank, exists: (String) -> Boolean): String? }`
  - `class SpriteRepository(private val assetManager: AssetManager) { fun getCharacterBitmap(spriteBase: String, rank: AscensionRank, school: MagicSchool): ImageBitmap; fun getIconBitmap(iconFileName: String, fallbackColor: Color): ImageBitmap }`

- [ ] **Step 1: Write failing tests in `SaveStateCodecTest.kt` and `SpritePathResolverTest.kt`**

Pin Review Focus #1 and #5:
- `SaveStateCodecTest`:
  - Round-trip `encode` → `decodeOrDefault` preserves full `SaveState` including `ActiveRunState`.
  - Corrupted JSON (`"{bad json"`) or blank string returns clean default `SaveState()` without throwing (**Review Focus #1**).
  - Unknown `schemaVersion = 99` resets safely to default `SaveState()` (**Review Focus #1**).
  - Stale `characterId` removed from `validCharacterIds` is pruned from `owned`, `teamIds`, and drops an invalid `activeRun` cleanly without crashing (**Review Focus #1**).
- `SpritePathResolverTest`:
  - `ARCHMAGE` checks `sprites/<base>_r3.png`, then `sprites/<base>_r2.png`, then `sprites/<base>.png` (**Review Focus #5**).
  - `ADEPT` checks `sprites/<base>_r2.png`, then `sprites/<base>.png`.
  - `NOVICE` checks `sprites/<base>.png`.
  - Returns `null` when none exist (triggering procedural fallback in `SpriteRepository`, **Review Focus #5**).

- [ ] **Step 2: Run tests to verify they fail**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.data.*"`
Expected: FAIL with missing `SaveStateCodec` / `SpritePathResolver`.

- [ ] **Step 3: Implement `CatalogRepository`, `SaveStateCodec`, `SaveRepository`, `SpritePathResolver`, and `SpriteRepository`**

`SaveRepository` uses `preferencesDataStore("arcane_dungeon_save")` and `stringPreferencesKey("save_json")` for atomic writes. `SpriteRepository` caches decoded `ImageBitmap` instances and renders a deterministic 16×16 procedural pixel-art shield/orb fallback bitmap colored by `MagicSchool` whenever an asset stream fails or is missing.

- [ ] **Step 4: Run tests to verify they pass**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.data.*"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "feat(data): implement DataStore save repository, catalog loader, and sprite fallback repository"
```

---

### Task 5: Pixel Art Processing Tooling & Antigravity Artwork Generation (33 Assets)

**Files:**
- Create: `arcane-dungeon/tools/process_sprites.py`
- Create: `arcane-dungeon/tools/test_process_sprites.py`
- Create: `arcane-dungeon/tools/generate_ui_icons.py`
- Create: `arcane-dungeon/tools/audit_assets.py`
- Create: `arcane-dungeon/art/raw/*.png` (21 character/boss/evolution raw sources + `ic_launcher_source.png`)
- Create: `arcane-dungeon/app/src/main/assets/sprites/*.png` (18 files @ `32×32` + 3 boss files @ `48×48`)
- Create: `arcane-dungeon/app/src/main/assets/icons/*.png` (11 files @ `16×16`)
- Create: `arcane-dungeon/app/src/main/res/mipmap-*/ic_launcher.png` & `ic_launcher_round.png`

**Interfaces:**
- Consumes: Spec Section 6 (Style Guide, 33-artwork Art Manifest, resolutions, chroma removal + nearest-neighbor rules), `app/src/main/assets/catalog.json`.
- Produces: Validated, transparent, crisp pixel-art PNGs at exact target paths expected by `CatalogRepository`, `SpriteRepository`, and `AndroidManifest.xml`.

- [ ] **Step 1: Write failing Python unit tests in `tools/test_process_sprites.py`**

Test `process_sprite(img, target_size)`:
- Flood-fills corner chroma background (`#FF00FF` or uniform corner color) to `alpha = 0`, preserving enclosed interior pixels of any color and preserving dark outlines (`#000000` / `#1A1020`).
- Auto-crops bounding box and centers inside a square canvas with uniform margin, then scales via `Image.Resampling.NEAREST` to exact `(target_size, target_size)`.
- Output has `mode == "RGBA"`, `size == (target_size, target_size)`, and strictly binary alpha (`0` or `255`).

- [ ] **Step 2: Run Python test to verify it fails**

Run: `cd arcane-dungeon && uv run --python 3.12 --with pillow --with pytest pytest tools/test_process_sprites.py -v`
Expected: FAIL (`ModuleNotFoundError: No module named 'process_sprites'`).

- [ ] **Step 3: Implement `tools/process_sprites.py`, `tools/generate_ui_icons.py`, and `tools/audit_assets.py`**

Implement `process_sprites.py` (CLI + importable functions), `generate_ui_icons.py` (generates all 11 crisp `16×16` RGBA pixel icons matching Section 6.4B with clean dark outlines for `#000000` OLED contrast), and `audit_assets.py` (reads `catalog.json`, checks all 21 character sprites + 11 icons + launcher mipmaps exist, verifies exact dimensions `32×32`/`48×48`/`16×16`, non-empty alpha, transparent corners, zero stray orphan files). Run `pytest tools/test_process_sprites.py -v` and confirm PASS.

- [ ] **Step 4: Generate all 21 character/evolution/boss sprites & app icon via `image-generator` in Antigravity and process them**

Invoke `image-generator` in batches following Section 6.1 Style Guide (16-bit/GBA fantasy-medieval pixel art, solid `#FF00FF` magenta background, front/3-4 RPG battle pose, clean dark outline, high-contrast colors for black OLED, zero copyrighted names) saving raw outputs to `art/raw/<name>.png`, run `process_sprites.py` to export `32×32` (18 sprites) and `48×48` (3 bosses) into `app/src/main/assets/sprites/`, generate `art/raw/ic_launcher_source.png` and export Android `mipmap-mdpi`/`hdpi`/`xhdpi`/`xxhdpi`/`xxxhdpi` launcher icons, run `generate_ui_icons.py`, visually inspect sample processed outputs with `read_file`, and regenerate any sprite whose silhouette or transparency is messy.

- [ ] **Step 5: Run full asset audit & verify**

Run: `cd arcane-dungeon && uv run --python 3.12 --with pillow python tools/audit_assets.py`
Expected: `AUDIT PASSED: 33/33 manifest assets verified (21 sprites, 11 icons, launcher mipmaps)`.

- [ ] **Step 6: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "art: add sprite pipeline tools and all 33 pixel art assets"
```

---

### Task 6: Wear OS UI Core — Theme, Haptics, `PixelSprite` Canvas & `RotaryArcMenu`

**Files:**
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/theme/Theme.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/haptics/WearHapticsController.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/components/PixelSprite.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/components/HpBar.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/components/RotaryAccumulator.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/components/RotaryArcMenu.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/ui/RotaryAccumulatorTest.kt`

**Interfaces:**
- Consumes: `MagicSchool`, `AscensionRank`, `GameBalance.ROTARY_PIXELS_PER_DETENT`, `SpriteRepository`.
- Produces:
  - `object ArcaneColors { val OledBlack: Color; fun schoolColor(school: MagicSchool): Color; fun schoolNameIt(school: MagicSchool): String }`
  - `@Composable fun ArcaneDungeonTheme(content: @Composable () -> Unit)`
  - `class WearHapticsController(context: Context) { fun tickDetent(); fun hitNormal(); fun hitSuperEffective(); fun hitTaken(); suspend fun playSealSequence(captured: Boolean) }`
  - `class RotaryAccumulator(private val itemCount: Int = 4, private val thresholdPx: Float = GameBalance.ROTARY_PIXELS_PER_DETENT) { fun onDelta(deltaPx: Float, currentIndex: Int): Int; fun reset() }`
  - `@Composable fun PixelSprite(bitmap: ImageBitmap, rank: AscensionRank, school: MagicSchool, modifier: Modifier = Modifier, offsetX: Float = 0f, scale: Float = 1f)`
  - `@Composable fun HpBar(current: Int, max: Int, accentColor: Color, modifier: Modifier = Modifier)`
  - `@Composable fun RotaryArcMenu(selectedIndex: Int, specialCharges: Int, runes: Int, isBossBlockedForSeal: Boolean, onSelectIndex: (Int) -> Unit, onConfirmIndex: (Int) -> Unit, iconProvider: (String) -> ImageBitmap)`

- [ ] **Step 1: Write failing `RotaryAccumulatorTest.kt`**

Pin Review Focus #2:
- Accumulates sub-threshold deltas (`15f + 15f + 20f = 50f >= 48f`) before stepping `+1` and carrying remainder.
- Negative deltas wrap cleanly from index `0` → `3`.
- Large flick burst (`500f`) clamps step delta to avoid unpredictable wild spinning / OOB index (stays strictly in `0 until itemCount`).

- [ ] **Step 2: Run test to verify it fails**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.ui.RotaryAccumulatorTest"`
Expected: FAIL (`Unresolved reference: RotaryAccumulator`).

- [ ] **Step 3: Implement `RotaryAccumulator`, `Theme.kt`, `WearHapticsController`, `PixelSprite`, `HpBar`, and `RotaryArcMenu`**

- `PixelSprite` draws `ImageBitmap` inside `Canvas` with `FilterQuality.None` and renders an animated pixel-art aura ring/sparks around the frame for `ADEPT` (R2) and double runic aura for `ARCHMAGE` (R3).
- `RotaryArcMenu` wires `.onRotaryScrollEvent { ... }` → `.focusRequester(focusRequester)` → `.focusable()` in the exact Wear Compose required order, re-requests focus on `ON_RESUME`, calls `tickDetent()` on selection change, shows disabled states (`Speciale` `< 3`, `Sigillo` `0` runes or Boss `> 30%` HP), and supports direct tap (selects if unselected, confirms if already selected).

- [ ] **Step 4: Run tests and debug APK build to verify compilation**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest assembleDebug`
Expected: `BUILD SUCCESSFUL` and all tests PASS.

- [ ] **Step 5: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "feat(ui): add OLED theme, haptics controller, pixel-perfect sprite Canvas, and rotary arc menu"
```

---

### Task 7: `GameViewModel`, All 6 Screens & `SwipeDismissableNavHost` Navigation

**Files:**
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/GameViewModel.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/screens/StarterScreen.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/screens/BattleScreen.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/screens/AltarScreen.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/screens/BaseCampScreen.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/screens/TeamScreen.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/ui/screens/GrimoireScreen.kt`
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/MainActivity.kt`
- Test: `arcane-dungeon/app/src/test/java/com/wearos/arcanedungeon/ui/GameViewModelTest.kt`

**Interfaces:**
- Consumes: `CatalogRepository`, `SaveRepository`, `SpriteRepository`, `RunManager`, `TurnResolver`, `WearHapticsController`, UI components from Task 6.
- Produces:
  - `sealed interface UiOverlayMessage` (damage popups, capture banner, defeat summary returned to camp).
  - `class GameViewModel(...)` exposing `uiState: StateFlow<GameUiState>` and actions (`chooseStarter`, `startRun`, `submitBattleAction`, `applyAltarChoice`, `retreatFromRun`, `swapTeamSlot`, `consumeSummaryBanner`), persisting every state mutation immediately via `SaveRepository.save`.
  - Complete `MainActivity` hosting `AppScaffold` + `SwipeDismissableNavHost` (`starter`, `camp`, `team`, `grimoire`, `battle` with `userSwipeEnabled = false` on `battle` route, and instant launch into `battle` if `save.activeRun != null`).

- [ ] **Step 1: Write failing `GameViewModelTest.kt`**

Verify using an in-memory fake save store and `UnconfinedTestDispatcher`:
- Initial route resolves to `Starter` when `hasStarter == false`, `Battle` when `activeRun != null`, and `BaseCamp` otherwise.
- `chooseStarter` persists `SaveState` with `activeRun != null` at Floor 1.
- `submitBattleAction` ignores concurrent inputs while turn animation is in progress (`isAnimating == true`) and persists updated `SaveState` immediately after turn resolution.
- `retreatFromRun` clears `activeRun` and persists without losing permanent progress.

- [ ] **Step 2: Run test to verify it fails**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest --tests "com.wearos.arcanedungeon.ui.GameViewModelTest"`
Expected: FAIL (`Unresolved reference: GameViewModel`).

- [ ] **Step 3: Implement `GameViewModel` and all 6 Wear OS screens + `MainActivity`**

Key layout & UX details pinned to spec:
- `BattleScreen`: circular OLED layout (`#000000`) matching the Section 5.5 sketch — enemy top (name, level, school icon, HP bar, `!` special telegraph), center tap-to-confirm area (showing selected action preview / floating damage numbers / 3-pulse Seal runic circle), active player sprite + Rank aura + HP + special pips (`●●○`), bottom `RotaryArcMenu`, and compact `Squadra / Cura` overlay (swap alive teammates, use Elixir on living teammates only, 1-tap-confirm `"Ritirati al Campo Base"`). Forced switch opens the `Squadra / Cura` overlay automatically when `needsForcedSwitch == true`.
- `AltarScreen`: shown inside `BattleScreen` when `activeRun.pendingAltar == true` with 2 crisp 1-tap cards (`+2 Rune di Vincolo` with `icon_rune.png` vs `Cura 50% + Rianima 30%` with `icon_elixir.png`).
- `StarterScreen`, `BaseCampScreen`, `TeamScreen`, `GrimoireScreen`: Wear Material 3 `ScreenScaffold` + `ScalingLazyColumn` / `TransformingLazyColumn` + `ScrollIndicator` with native rotary scrolling, showing 16×16 school badges and `?` silhouettes for undiscovered Grimoire entries.

- [ ] **Step 4: Run unit tests and assemble debug APK**

Run: `cd arcane-dungeon && ./gradlew testDebugUnitTest assembleDebug`
Expected: `BUILD SUCCESSFUL` and all tests PASS.

- [ ] **Step 5: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "feat(ui): implement GameViewModel, 6 Wear OS screens, and SwipeDismissable navigation"
```

---

### Task 8: Quick-Launch Wear OS Tile & Release Build / ADB Wi-Fi Verification

**Files:**
- Create: `arcane-dungeon/app/src/main/java/com/wearos/arcanedungeon/tile/DungeonTileService.kt`
- Modify: `arcane-dungeon/app/src/main/AndroidManifest.xml` (register `DungeonTileService` with `BIND_TILE_PROVIDER`)
- Create: `arcane-dungeon/README.md`

**Interfaces:**
- Consumes: `SaveRepository`, `CatalogRepository`, `MainActivity`.
- Produces: ProtoLayout Wear OS Tile displaying leader name/level, highest floor reached (or `"Run in corso • Piano X"`), and single-tap `Gioca` action launching `MainActivity`.

- [ ] **Step 1: Implement `DungeonTileService.kt` and register it in `AndroidManifest.xml`**

Use `TileService` + `androidx.wear.protolayout.material3` (`primaryLayout`, `textEdgeButton` / `compactChip`) reading current `SaveState` asynchronously (no sensors/permissions).

- [ ] **Step 2: Write `README.md`**

Document: (1) ADB Wi-Fi pairing/install commands (`adb pair`, `adb connect`, `./gradlew installRelease`), (2) how to add or customize sprites in `assets/sprites/` + `assets/catalog.json` or regenerate with `tools/process_sprites.py` + `tools/audit_assets.py`.

- [ ] **Step 3: Verify full test suite, asset audit, debug & R8 release builds**

Run:
```bash
cd arcane-dungeon
uv run --python 3.12 --with pillow python tools/audit_assets.py
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
Also verify the release APK contains `catalog.json`, all 21 `sprites/*.png`, all 11 `icons/*.png`, and `com.google.android.wearable.standalone` via `unzip -l app/build/outputs/apk/release/*.apk` (and `aapt2 dump badging` if available in build-tools `36.0.0`).

- [ ] **Step 4: Commit**

```bash
cd arcane-dungeon && git add -A && git commit -m "feat(tile): add quick-launch Wear OS Tile, README, and verify release APK"
```

---

## Self-Review Check (Completed)

1. **Spec coverage**: Every requirement in `2026-12-08-arcane-dungeon-design.md` maps cleanly to Tasks 1–8 (standalone Wear OS `minSdk=30`/`compileSdk=36`, 5 magic schools, 15 characters + 3 starter evolutions, capture/Bond infusion, Lv 1–50 & 3 Ranks, 3 biomes + Endless Abyss, Altars, rotary crown + haptics, DataStore per-turn persistence, 33 Antigravity pixel-art assets + `process_sprites.py`, 6 screens + `SwipeDismissableNavHost`, quick-launch Tile, release build verification).
2. **Step scan**: Each step names exact files, signatures, or verification commands with no vague placeholders.
3. **Type consistency**: `MagicSchool`, `AscensionRank`, `CharacterDef`, `OwnedCharacter`, `ActiveRunState`, `SaveState`, `BattleAction`, `TurnResolution`, `SpriteRepository`, and `SaveRepository` match verbatim across all `Interfaces` blocks.
4. **Review Focus**: All 5 high-risk failure modes are explicitly pinned by unit tests in Tasks 3, 4, and 6.
5. **Proportion**: Concise, modular 8-task roadmap proportionate to the spec.
