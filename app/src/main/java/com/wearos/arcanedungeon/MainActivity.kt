package com.wearos.arcanedungeon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.currentBackStackEntryAsState
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.wearos.arcanedungeon.data.CatalogRepository
import com.wearos.arcanedungeon.data.SaveRepository
import com.wearos.arcanedungeon.data.SpriteRepository
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.ui.GameViewModel
import com.wearos.arcanedungeon.ui.Routes
import com.wearos.arcanedungeon.ui.haptics.LocalWearHaptics
import com.wearos.arcanedungeon.ui.haptics.WearHapticsController
import com.wearos.arcanedungeon.ui.screens.BaseCampScreen
import com.wearos.arcanedungeon.ui.screens.BattleScreen
import com.wearos.arcanedungeon.ui.screens.GrimoireScreen
import com.wearos.arcanedungeon.ui.screens.GuideScreen
import com.wearos.arcanedungeon.ui.screens.StarterScreen
import com.wearos.arcanedungeon.ui.screens.TeamScreen
import com.wearos.arcanedungeon.ui.screens.TutorialScreen
import com.wearos.arcanedungeon.ui.theme.ArcaneColors
import com.wearos.arcanedungeon.ui.theme.ArcaneDungeonTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Wear OS entry point hosting `AppScaffold`, `SwipeDismissableNavHost`, and OLED game screens.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContext = applicationContext

        setContent {
            ArcaneDungeonTheme {
                val haptics = remember(appContext) { WearHapticsController(appContext) }
                val spriteRepository = remember(appContext) { SpriteRepository(appContext.assets) }
                val catalog by produceState<List<CharacterDef>?>(initialValue = null, appContext) {
                    value = withContext(Dispatchers.IO) {
                        CatalogRepository(appContext.assets).load()
                    }
                }

                CompositionLocalProvider(LocalWearHaptics provides haptics) {
                    val loadedCatalog = catalog
                    if (loadedCatalog == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ArcaneColors.OledBlack),
                        )
                    } else {
                        val saveRepository = remember(appContext, loadedCatalog) {
                            SaveRepository(
                                context = appContext,
                                validCharacterIds = loadedCatalog.map { it.id }.toSet(),
                            )
                        }
                        val gameViewModel: GameViewModel = viewModel(
                            factory = GameViewModel.factory(
                                saveStore = saveRepository,
                                catalogLoader = { loadedCatalog },
                                haptics = haptics,
                            ),
                        )
                        ArcaneDungeonApp(
                            viewModel = gameViewModel,
                            spriteRepository = spriteRepository,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcaneDungeonApp(
    viewModel: GameViewModel,
    spriteRepository: SpriteRepository,
) {
    val uiState by viewModel.uiState.collectAsState()

    if (!uiState.isLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArcaneColors.OledBlack),
        )
        return
    }

    val navController = rememberSwipeDismissableNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: uiState.startDestination.route

    AppScaffold(
        containerColor = ArcaneColors.OledBlack,
        timeText = {
            if (currentRoute != Routes.BATTLE) {
                TimeText()
            }
        },
    ) {
        SwipeDismissableNavHost(
            navController = navController,
            startDestination = uiState.startDestination.route,
            userSwipeEnabled = currentRoute != Routes.BATTLE,
        ) {
            composable(Routes.TUTORIAL) {
                LaunchedEffect(uiState.save.hasSeenTutorial) {
                    if (uiState.save.hasSeenTutorial) {
                        val nextRoute = GameViewModel.postTutorialRoute(uiState.save)
                        navController.navigate(nextRoute) {
                            popUpTo(Routes.TUTORIAL) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                TutorialScreen(
                    spriteRepository = spriteRepository,
                    onFinish = viewModel::completeTutorial,
                )
            }

            composable(Routes.GUIDE) {
                GuideScreen(
                    spriteRepository = spriteRepository,
                    onClose = { navController.popBackStack() },
                )
            }

            composable(Routes.STARTER) {
                LaunchedEffect(uiState.save.hasStarter, uiState.save.activeRun) {
                    if (uiState.save.hasStarter && uiState.save.activeRun != null) {
                        navController.navigate(Routes.BATTLE) {
                            popUpTo(Routes.STARTER) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                StarterScreen(
                    catalog = uiState.catalog,
                    spriteRepository = spriteRepository,
                    onSelectStarter = viewModel::chooseStarter,
                    onOpenGuide = {
                        navController.navigate(Routes.GUIDE) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(Routes.CAMP) {
                BaseCampScreen(
                    save = uiState.save,
                    catalogMap = uiState.catalogMap,
                    overlayMessage = uiState.overlayMessage,
                    spriteRepository = spriteRepository,
                    onResumeRun = {
                        navController.navigate(Routes.BATTLE) {
                            launchSingleTop = true
                        }
                    },
                    onStartRun = { checkpointFloor ->
                        viewModel.startRun(checkpointFloor)
                        navController.navigate(Routes.BATTLE) {
                            launchSingleTop = true
                        }
                    },
                    onOpenTeam = {
                        navController.navigate(Routes.TEAM) {
                            launchSingleTop = true
                        }
                    },
                    onOpenGrimoire = {
                        navController.navigate(Routes.GRIMOIRE) {
                            launchSingleTop = true
                        }
                    },
                    onOpenGuide = {
                        navController.navigate(Routes.GUIDE) {
                            launchSingleTop = true
                        }
                    },
                    onDismissSummary = viewModel::consumeSummaryBanner,
                )
            }

            composable(Routes.TEAM) {
                TeamScreen(
                    save = uiState.save,
                    catalog = uiState.catalog,
                    catalogMap = uiState.catalogMap,
                    spriteRepository = spriteRepository,
                    onSwapTeamSlot = viewModel::swapTeamSlot,
                )
            }

            composable(Routes.GRIMOIRE) {
                GrimoireScreen(
                    save = uiState.save,
                    catalog = uiState.catalog,
                    spriteRepository = spriteRepository,
                )
            }

            composable(Routes.BATTLE) {
                LaunchedEffect(uiState.save.activeRun, uiState.isAnimating) {
                    if (uiState.save.activeRun == null && !uiState.isAnimating) {
                        val popped = navController.popBackStack(Routes.CAMP, inclusive = false)
                        if (!popped) {
                            navController.navigate(Routes.CAMP) {
                                popUpTo(Routes.BATTLE) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
                BattleScreen(
                    uiState = uiState,
                    spriteRepository = spriteRepository,
                    onBattleAction = viewModel::submitBattleAction,
                    onAltarChoice = viewModel::applyAltarChoice,
                    onRetreat = viewModel::retreatFromRun,
                )
            }
        }
    }
}
