package com.wearos.arcanedungeon.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.ButtonDefaults
import androidx.wear.protolayout.material3.CardDefaults
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.material3.titleCard
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.LayoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import com.wearos.arcanedungeon.MainActivity
import com.wearos.arcanedungeon.data.CatalogRepository
import com.wearos.arcanedungeon.data.SaveRepository
import com.wearos.arcanedungeon.domain.engine.AscensionRules
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.SaveState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal data class TileSummary(
    val title: String,
    val subtitle: String,
)

internal fun buildTileSummary(
    save: SaveState,
    catalogMap: Map<String, CharacterDef>,
): TileSummary {
    val activeRun = save.activeRun
    val activeMember = activeRun?.let { run ->
        run.team.getOrNull(run.activeIndex) ?: run.team.firstOrNull()
    }
    val leaderId = activeMember?.characterId ?: save.teamIds.firstOrNull()
    val leaderDef = leaderId?.let(catalogMap::get)
    val leaderLevel = leaderId?.let(save.owned::get)?.let { AscensionRules.levelForXp(it.xp) } ?: 1
    val leaderLabel = leaderDef?.let { "${it.name} · Lv $leaderLevel" }

    return when {
        activeRun != null -> TileSummary(
            title = leaderLabel ?: "Arcane Dungeon",
            subtitle = "Run in corso • Piano ${activeRun.floor}",
        )
        save.hasStarter && leaderLabel != null -> TileSummary(
            title = leaderLabel,
            subtitle = "Record: Piano ${save.highestFloorReached}",
        )
        else -> TileSummary(
            title = "Pronto all'avventura",
            subtitle = "Scegli il tuo primo Eroe",
        )
    }
}

/**
 * Quick-launch Wear OS Tile showing the active leader, dungeon progress, and a single-tap Gioca CTA.
 */
class DungeonTileService : Material3TileService(
    allowDynamicTheme = false,
    defaultColorScheme = ArcaneTileColorScheme,
) {
    override suspend fun MaterialScope.tileResponse(
        requestParams: RequestBuilders.TileRequest,
    ): TileBuilders.Tile {
        val (catalogMap, save) = withContext(Dispatchers.IO) {
            val catalog = CatalogRepository(applicationContext.assets).load()
            val map = catalog.associateBy { it.id }
            val currentSave = SaveRepository(applicationContext, map.keys).saveFlow.first()
            map to currentSave
        }

        val summary = buildTileSummary(save = save, catalogMap = catalogMap)
        val launchAction = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(context.packageName)
                    .setClassName(MainActivity::class.java.name)
                    .build(),
            )
            .build()
        val launchClickable = clickable(action = launchAction, id = "launch_arcane_dungeon")

        val layout = primaryLayout(
            titleSlot = {
                text(
                    text = LayoutString("ARCANE DUNGEON"),
                    typography = Typography.LABEL_MEDIUM,
                    color = colorScheme.primary,
                    maxLines = 1,
                )
            },
            mainSlot = {
                titleCard(
                    onClick = launchClickable,
                    colors = with(CardDefaults) { filledCardColors() },
                    horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER,
                    title = {
                        text(
                            text = LayoutString(summary.title),
                            typography = Typography.TITLE_SMALL,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                        )
                    },
                    content = {
                        text(
                            text = LayoutString(summary.subtitle),
                            typography = Typography.BODY_SMALL,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    },
                )
            },
            bottomSlot = {
                textEdgeButton(
                    onClick = launchClickable,
                    colors = with(ButtonDefaults) { filledButtonColors() },
                ) {
                    text(
                        text = LayoutString("Gioca"),
                    )
                }
            },
        )

        return TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(TILE_FRESHNESS_INTERVAL_MS)
            .setTileTimeline(
                TimelineBuilders.Timeline.fromLayoutElement(layout),
            )
            .build()
    }

    private companion object {
        const val RESOURCES_VERSION = "1"
        const val TILE_FRESHNESS_INTERVAL_MS = 300_000L

        val ArcaneTileColorScheme = ColorScheme(
            primary = LayoutColor(0xFFFFD54F.toInt(), null),
            primaryDim = LayoutColor(0xFFC8A435.toInt(), null),
            primaryContainer = LayoutColor(0xFF2B2240.toInt(), null),
            onPrimary = LayoutColor(0xFF000000.toInt(), null),
            onPrimaryContainer = LayoutColor(0xFFF5F2FF.toInt(), null),
            secondary = LayoutColor(0xFF9B51E0.toInt(), null),
            secondaryDim = LayoutColor(0xFF6B35A0.toInt(), null),
            secondaryContainer = LayoutColor(0xFF241B35.toInt(), null),
            onSecondary = LayoutColor(0xFFF5F2FF.toInt(), null),
            onSecondaryContainer = LayoutColor(0xFFF5F2FF.toInt(), null),
            tertiary = LayoutColor(0xFF4FB8E8.toInt(), null),
            tertiaryDim = LayoutColor(0xFF3184AB.toInt(), null),
            tertiaryContainer = LayoutColor(0xFF172736.toInt(), null),
            onTertiary = LayoutColor(0xFF000000.toInt(), null),
            onTertiaryContainer = LayoutColor(0xFFF5F2FF.toInt(), null),
            surfaceContainerLow = LayoutColor(0xFF100E18.toInt(), null),
            surfaceContainer = LayoutColor(0xFF100E18.toInt(), null),
            surfaceContainerHigh = LayoutColor(0xFF1A1626.toInt(), null),
            onSurface = LayoutColor(0xFFF5F2FF.toInt(), null),
            onSurfaceVariant = LayoutColor(0xFFA8A0BC.toInt(), null),
            outline = LayoutColor(0xFF2E2740.toInt(), null),
            outlineVariant = LayoutColor(0xFF211C30.toInt(), null),
            background = LayoutColor(0xFF000000.toInt(), null),
            onBackground = LayoutColor(0xFFF5F2FF.toInt(), null),
            error = LayoutColor(0xFFFF5252.toInt(), null),
            onError = LayoutColor(0xFF000000.toInt(), null),
        )
    }
}
