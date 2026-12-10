package com.wearos.arcanedungeon.ui

import com.wearos.arcanedungeon.data.SaveStore
import com.wearos.arcanedungeon.domain.engine.AltarChoice
import com.wearos.arcanedungeon.domain.engine.BattleAction
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.BattleEnemyState
import com.wearos.arcanedungeon.domain.model.CatalogRoot
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.OwnedCharacter
import com.wearos.arcanedungeon.domain.model.RunMemberState
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.File
import java.io.IOException
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeSaveStore(initial: SaveState = SaveState()) : SaveStore {
    private val state = MutableStateFlow(initial)
    val savedHistory = mutableListOf<SaveState>()
    var nextSaveError: Throwable? = null

    override val saveFlow: Flow<SaveState> = state

    override suspend fun save(state: SaveState) {
        nextSaveError?.let { error ->
            nextSaveError = null
            throw error
        }
        savedHistory += state
        this.state.value = state
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun loadCatalog(): List<CharacterDef> {
        val raw = File("src/main/assets/catalog.json").readText()
        return Json.decodeFromString<CatalogRoot>(raw).characters
    }

    private fun createViewModel(
        initialSave: SaveState,
        catalog: List<CharacterDef> = loadCatalog(),
        random: Random = Random(42),
    ): Pair<GameViewModel, FakeSaveStore> {
        val fakeStore = FakeSaveStore(initialSave)
        val vm = GameViewModel(
            saveStore = fakeStore,
            catalogLoader = { catalog },
            ioDispatcher = mainDispatcherRule.dispatcher,
            random = random,
        )
        return vm to fakeStore
    }

    @Test
    fun initialRouteResolvesToTutorialStarterBattleOrBaseCamp() = runTest {
        val (tutorialVm, _) = createViewModel(SaveState(hasSeenTutorial = false, hasStarter = false))
        assertTrue(tutorialVm.uiState.value.isLoaded)
        assertEquals(StartDestination.TUTORIAL, tutorialVm.uiState.value.startDestination)

        val (starterVm, _) = createViewModel(SaveState(hasSeenTutorial = true, hasStarter = false, activeRun = null))
        assertTrue(starterVm.uiState.value.isLoaded)
        assertEquals(StartDestination.STARTER, starterVm.uiState.value.startDestination)

        val activeRun = ActiveRunState(
            floor = 4,
            startCheckpoint = 1,
            team = listOf(RunMemberState("ember_apprentice", 20, 28, 1)),
            activeIndex = 0,
            enemy = BattleEnemyState("living_tome", 4, 24, 30, 1, false),
            runes = 3,
            elixirs = 2,
        )
        val (battleVm, _) = createViewModel(
            SaveState(
                hasSeenTutorial = true,
                hasStarter = true,
                teamIds = listOf("ember_apprentice"),
                owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", 25, 0)),
                activeRun = activeRun,
            ),
        )
        assertTrue(battleVm.uiState.value.isLoaded)
        assertEquals(StartDestination.BATTLE, battleVm.uiState.value.startDestination)

        val (campVm, _) = createViewModel(
            SaveState(
                hasSeenTutorial = true,
                hasStarter = true,
                teamIds = listOf("ember_apprentice"),
                owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", 25, 0)),
                activeRun = null,
            ),
        )
        assertTrue(campVm.uiState.value.isLoaded)
        assertEquals(StartDestination.BASE_CAMP, campVm.uiState.value.startDestination)
    }

    @Test
    fun completeTutorialPersistsFlagAndResolvesPostTutorialRoute() = runTest {
        val (freshVm, freshStore) = createViewModel(SaveState(hasSeenTutorial = false, hasStarter = false))
        freshVm.completeTutorial()
        assertEquals(1, freshStore.savedHistory.size)
        assertTrue(freshStore.savedHistory.single().hasSeenTutorial)
        assertTrue(freshVm.uiState.value.save.hasSeenTutorial)
        assertEquals(Routes.STARTER, GameViewModel.postTutorialRoute(freshVm.uiState.value.save))

        val activeRun = ActiveRunState(
            floor = 2,
            startCheckpoint = 1,
            team = listOf(RunMemberState("ember_apprentice", 20, 28, 1)),
            activeIndex = 0,
            enemy = BattleEnemyState("living_tome", 2, 20, 30, 0, false),
            runes = 3,
            elixirs = 2,
        )
        val existingSave = SaveState(
            hasSeenTutorial = false,
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", 25, 0)),
            activeRun = activeRun,
        )
        val (existingVm, existingStore) = createViewModel(existingSave)
        assertEquals(StartDestination.TUTORIAL, existingVm.uiState.value.startDestination)
        existingVm.completeTutorial()
        assertEquals(1, existingStore.savedHistory.size)
        assertTrue(existingVm.uiState.value.save.hasSeenTutorial)
        assertEquals(Routes.BATTLE, GameViewModel.postTutorialRoute(existingVm.uiState.value.save))
    }

    @Test
    fun chooseStarterPersistsSaveStateWithActiveRunAtFloor1() = runTest {
        val (vm, store) = createViewModel(SaveState())

        vm.chooseStarter("frost_apprentice")

        assertEquals(1, store.savedHistory.size)
        val saved = store.savedHistory.single()
        assertTrue(saved.hasStarter)
        assertEquals(listOf("frost_apprentice"), saved.teamIds)
        assertNotNull(saved.activeRun)
        assertEquals(1, saved.activeRun!!.floor)
        assertEquals(saved, vm.uiState.value.save)
    }

    @Test
    fun submitBattleActionIgnoresConcurrentInputsWhileAnimatingAndPersistsImmediately() = runTest {
        val initialSave = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 100, bond = 0)),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 120, maxHp = 120, specialCharges = 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("stone_gargoyle", level = 2, currentHp = 200, maxHp = 200, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )
        val (vm, store) = createViewModel(initialSave)

        vm.submitBattleAction(BattleAction.Attack)

        // Immediately after turn resolution, animation is active AND SaveState is already persisted.
        assertTrue(vm.uiState.value.isAnimating)
        assertEquals(1, store.savedHistory.size)
        val persistedAfterFirst = store.savedHistory.single()
        assertTrue(persistedAfterFirst.activeRun!!.enemy.currentHp < 200)
        assertEquals(1, persistedAfterFirst.activeRun!!.team[0].specialCharges)

        // Concurrent input while animating must be ignored.
        vm.submitBattleAction(BattleAction.Attack)
        assertEquals(1, store.savedHistory.size)

        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAnimating)
        assertEquals(persistedAfterFirst, vm.uiState.value.save)

        // Next turn is accepted once animation finishes.
        vm.submitBattleAction(BattleAction.Attack)
        assertEquals(2, store.savedHistory.size)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAnimating)
    }

    @Test
    fun retreatFromRunClearsActiveRunAndPersistsWithoutLosingPermanentProgress() = runTest {
        val owned = mapOf(
            "ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 240, bond = 2),
            "living_tome" to OwnedCharacter("living_tome", xp = 90, bond = 1),
        )
        val initialSave = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 6,
            highestFloorReached = 8,
            teamIds = listOf("ember_apprentice", "living_tome"),
            owned = owned,
            activeRun = ActiveRunState(
                floor = 7,
                startCheckpoint = 6,
                team = listOf(
                    RunMemberState("ember_apprentice", 25, 45, 2),
                    RunMemberState("living_tome", 18, 36, 1),
                ),
                activeIndex = 0,
                enemy = BattleEnemyState("spore_imp", 7, 30, 40, 1, false),
                runes = 2,
                elixirs = 1,
            ),
        )
        val (vm, store) = createViewModel(initialSave)

        vm.retreatFromRun()

        assertEquals(1, store.savedHistory.size)
        val retreated = store.savedHistory.single()
        assertNull(retreated.activeRun)
        assertNull(vm.uiState.value.save.activeRun)
        assertEquals(owned, retreated.owned)
        assertEquals(6, retreated.unlockedCheckpointFloor)
        assertEquals(8, retreated.highestFloorReached)
        assertEquals(listOf("ember_apprentice", "living_tome"), retreated.teamIds)
    }

    @Test
    fun swapTeamSlotAndAltarChoicePersistState() = runTest {
        val initialSave = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 1,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf(
                "ember_apprentice" to OwnedCharacter("ember_apprentice", 40, 0),
                "living_tome" to OwnedCharacter("living_tome", 40, 0),
            ),
            activeRun = ActiveRunState(
                floor = 3,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", 15, 28, 1)),
                activeIndex = 0,
                enemy = BattleEnemyState("living_tome", 3, 0, 30, 0, false),
                runes = 1,
                elixirs = 2,
                pendingAltar = true,
            ),
        )
        val (vm, store) = createViewModel(initialSave)

        vm.applyAltarChoice(AltarChoice.GAIN_RUNES)
        assertEquals(1, store.savedHistory.size)
        assertEquals(3, store.savedHistory.last().activeRun!!.runes)
        assertEquals(4, store.savedHistory.last().activeRun!!.floor)
        assertFalse(store.savedHistory.last().activeRun!!.pendingAltar)

        vm.retreatFromRun()
        assertEquals(2, store.savedHistory.size)

        vm.swapTeamSlot(1, "living_tome")
        assertEquals(3, store.savedHistory.size)
        assertEquals(listOf("ember_apprentice", "living_tome"), store.savedHistory.last().teamIds)
    }

    @Test
    fun defeatEmitsSummaryBannerAndConsumeSummaryBannerClearsIt() = runTest {
        val initialSave = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 1,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 0, bond = 0)),
            activeRun = ActiveRunState(
                floor = 5,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 1, maxHp = 28, specialCharges = 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("cellar_alchemist_boss", level = 5, currentHp = 200, maxHp = 200, chargeCount = 0, isBoss = true),
                runes = 3,
                elixirs = 0,
            ),
        )
        val (vm, store) = createViewModel(initialSave)

        vm.submitBattleAction(BattleAction.Attack)
        assertEquals(1, store.savedHistory.size)
        assertNull(store.savedHistory.single().activeRun)

        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAnimating)
        val summary = vm.uiState.value.overlayMessage as? UiOverlayMessage.DefeatSummary
        assertNotNull(summary)
        assertEquals(5, summary!!.floorReached)

        vm.consumeSummaryBanner()
        assertNull(vm.uiState.value.overlayMessage)
    }

    @Test
    fun submitBattleActionRecoversFromSaveIOExceptionAndAllowsSubsequentActions() = runTest {
        val initialSave = SaveState(
            hasStarter = true,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 100, bond = 0)),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 120, maxHp = 120, specialCharges = 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("stone_gargoyle", level = 2, currentHp = 200, maxHp = 200, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )
        val (vm, store) = createViewModel(initialSave)
        store.nextSaveError = IOException("Simulated DataStore write failure")

        vm.submitBattleAction(BattleAction.Attack)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isAnimating)
        assertTrue(store.savedHistory.isEmpty())
        val hpAfterFirstTurn = vm.uiState.value.activeBattleRun!!.enemy.currentHp
        assertTrue(hpAfterFirstTurn < 200)

        // Subsequent action must be accepted and persisted normally.
        vm.submitBattleAction(BattleAction.Attack)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isAnimating)
        assertEquals(1, store.savedHistory.size)
        assertTrue(store.savedHistory.single().activeRun!!.enemy.currentHp < hpAfterFirstTurn)
    }

    @Test
    fun commitImmediateSaveDoesNotCrashViewModelScopeOnIOException() = runTest {
        val initialSave = SaveState(
            hasStarter = true,
            unlockedCheckpointFloor = 1,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 40, bond = 0)),
            activeRun = ActiveRunState(
                floor = 2,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", 25, 28, 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("living_tome", 2, 20, 30, 0, false),
                runes = 2,
                elixirs = 1,
            ),
        )
        val (vm, store) = createViewModel(initialSave)
        store.nextSaveError = IOException("Simulated DataStore write failure")

        vm.retreatFromRun()
        advanceUntilIdle()

        assertNull(vm.uiState.value.save.activeRun)
        assertTrue(store.savedHistory.isEmpty())

        vm.startRun(1)
        advanceUntilIdle()
        assertEquals(1, store.savedHistory.size)
        assertNotNull(store.savedHistory.single().activeRun)
    }

    @Test
    fun victoryEmitsXpAndLevelUpBannerWhenLevelBoundaryCrossed() = runTest {
        val initialSave = SaveState(
            hasSeenTutorial = true,
            hasStarter = true,
            unlockedCheckpointFloor = 1,
            teamIds = listOf("ember_apprentice"),
            owned = mapOf("ember_apprentice" to OwnedCharacter("ember_apprentice", xp = 0, bond = 0)),
            activeRun = ActiveRunState(
                floor = 1,
                startCheckpoint = 1,
                team = listOf(RunMemberState("ember_apprentice", currentHp = 28, maxHp = 28, specialCharges = 0)),
                activeIndex = 0,
                enemy = BattleEnemyState("living_tome", level = 1, currentHp = 1, maxHp = 24, chargeCount = 0, isBoss = false),
                runes = 3,
                elixirs = 2,
            ),
        )
        val (vm, _) = createViewModel(initialSave)

        vm.submitBattleAction(BattleAction.Attack)
        var banner: UiOverlayMessage.VictoryBanner? = null
        repeat(20) {
            if (banner == null) {
                advanceTimeBy(100)
                banner = vm.uiState.value.overlayMessage as? UiOverlayMessage.VictoryBanner
            }
        }

        assertNotNull(banner)
        assertEquals(28, banner!!.xpActive)
        assertEquals(2, banner.leveledUpTo)
        assertNull(banner.newRank)

        advanceUntilIdle()
        assertFalse(vm.uiState.value.isAnimating)
        assertEquals(2, vm.uiState.value.save.activeRun?.floor)
    }
}
