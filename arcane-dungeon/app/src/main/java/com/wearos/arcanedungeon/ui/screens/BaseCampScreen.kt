package com.wearos.arcanedungeon.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.wearos.arcanedungeon.data.SpriteRepository
import com.wearos.arcanedungeon.domain.engine.AscensionRules
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.SaveState
import com.wearos.arcanedungeon.ui.UiOverlayMessage
import com.wearos.arcanedungeon.ui.components.PixelIcon
import com.wearos.arcanedungeon.ui.components.PixelSprite
import com.wearos.arcanedungeon.ui.components.schoolIconFileName
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

private val CHECKPOINT_FLOORS = listOf(1, 6, 11, 16)

/**
 * Hub screen between dungeon runs with active-team preview, checkpoint launch, Team, and Grimoire.
 */
@Composable
fun BaseCampScreen(
    save: SaveState,
    catalogMap: Map<String, CharacterDef>,
    overlayMessage: UiOverlayMessage?,
    spriteRepository: SpriteRepository,
    onResumeRun: () -> Unit,
    onStartRun: (Int) -> Unit,
    onOpenTeam: () -> Unit,
    onOpenGrimoire: () -> Unit,
    onOpenGuide: () -> Unit,
    onDismissSummary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unlockedCheckpoints = remember(save.unlockedCheckpointFloor) {
        CHECKPOINT_FLOORS.filter { it <= save.unlockedCheckpointFloor }
    }
    val checkpointRows = remember(unlockedCheckpoints) {
        unlockedCheckpoints.chunked(2)
    }
    var selectedCheckpoint by remember(save.unlockedCheckpointFloor) {
        mutableIntStateOf(unlockedCheckpoints.lastOrNull() ?: 1)
    }

    val listState = rememberScalingLazyListState()
    val defeatSummary = overlayMessage as? UiOverlayMessage.DefeatSummary

    ScreenScaffold(
        scrollState = listState,
        modifier = modifier.fillMaxSize(),
        scrollIndicator = { ScrollIndicator(state = listState) },
    ) { contentPadding ->
        ScalingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                ListHeader {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "CAMPO BASE",
                            color = ArcaneColors.GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = "Record: Piano ${save.highestFloorReached} · ${save.owned.size} Vincolati",
                            color = ArcaneColors.TextMuted,
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (defeatSummary != null) {
                item {
                    Card(
                        onClick = onDismissSummary,
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = ArcaneColors.SurfaceElevated,
                            contentColor = ArcaneColors.TextPrimary,
                        ),
                        border = BorderStroke(1.dp, ArcaneColors.DangerRed.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = "Squadra esausta al Piano ${defeatSummary.floorReached}",
                            color = ArcaneColors.DangerRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "XP, ranghi e Grimorio salvati. Tocca per chiudere.",
                            color = ArcaneColors.TextMuted,
                            fontSize = 9.sp,
                            maxLines = 2,
                        )
                    }
                }
            }

            if (save.activeRun != null) {
                item {
                    Button(
                        onClick = onResumeRun,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcaneColors.GoldAccent,
                            contentColor = ArcaneColors.OledBlack,
                        ),
                    ) {
                        Text(
                            text = "Riprendi Piano ${save.activeRun.floor}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                // Active team mini-sprite strip
                Card(
                    onClick = onOpenTeam,
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = ArcaneColors.SurfaceDark,
                        contentColor = ArcaneColors.TextPrimary,
                    ),
                    border = BorderStroke(1.dp, ArcaneColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        save.teamIds.forEach { memberId ->
                            val def = catalogMap[memberId]
                            val owned = save.owned[memberId]
                            if (def != null && owned != null) {
                                val level = AscensionRules.levelForXp(owned.xp)
                                val rank = AscensionRules.rankForLevel(level)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    PixelSprite(
                                        bitmap = spriteRepository.getCharacterBitmap(
                                            spriteBase = def.spriteBase,
                                            rank = rank,
                                            school = def.school,
                                        ),
                                        rank = rank,
                                        school = def.school,
                                        modifier = Modifier.size(26.dp),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        PixelIcon(
                                            bitmap = spriteRepository.getIconBitmap(
                                                iconFileName = schoolIconFileName(def.school),
                                                fallbackColor = ArcaneColors.schoolColor(def.school),
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(9.dp),
                                        )
                                        Text(
                                            text = "Lv$level",
                                            color = ArcaneColors.TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (unlockedCheckpoints.size > 1) {
                items(checkpointRows, key = { row -> "checkpoint_row_${row.first()}" }) { rowFloors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        rowFloors.forEach { floor ->
                            val isSelected = floor == selectedCheckpoint
                            CompactButton(
                                onClick = { selectedCheckpoint = floor },
                                colors = if (isSelected) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = ArcaneColors.GoldAccent,
                                        contentColor = ArcaneColors.OledBlack,
                                    )
                                } else {
                                    ButtonDefaults.filledTonalButtonColors(
                                        containerColor = ArcaneColors.SurfaceElevated,
                                        contentColor = ArcaneColors.TextPrimary,
                                    )
                                },
                            ) {
                                Text(
                                    text = "P$floor",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { onStartRun(selectedCheckpoint) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcaneColors.Flame,
                        contentColor = ArcaneColors.OledBlack,
                    ),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Scendi nel Dungeon",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = "Inizia da Piano $selectedCheckpoint",
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenTeam,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ArcaneColors.SurfaceElevated,
                        contentColor = ArcaneColors.TextPrimary,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PixelIcon(
                            bitmap = spriteRepository.getIconBitmap("action_party.png", ArcaneColors.Frost),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Squadra (${save.teamIds.size}/3)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenGrimoire,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ArcaneColors.SurfaceElevated,
                        contentColor = ArcaneColors.TextPrimary,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PixelIcon(
                            bitmap = spriteRepository.getIconBitmap("icon_rune.png", ArcaneColors.Shadow),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Grimorio (${save.owned.size}/${catalogMap.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenGuide,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ArcaneColors.SurfaceDark,
                        contentColor = ArcaneColors.GoldAccent,
                    ),
                ) {
                    Text(
                        text = "? Guida e Regole",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
