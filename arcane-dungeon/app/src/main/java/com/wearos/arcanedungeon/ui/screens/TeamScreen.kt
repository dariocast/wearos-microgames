package com.wearos.arcanedungeon.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.wearos.arcanedungeon.data.SpriteRepository
import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.engine.AscensionRules
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.SaveState
import com.wearos.arcanedungeon.ui.components.PixelIcon
import com.wearos.arcanedungeon.ui.components.PixelSprite
import com.wearos.arcanedungeon.ui.components.schoolIconFileName
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

/**
 * Active 3-slot party selector backed by owned characters in the Grimoire.
 */
@Composable
fun TeamScreen(
    save: SaveState,
    catalog: List<CharacterDef>,
    catalogMap: Map<String, CharacterDef>,
    spriteRepository: SpriteRepository,
    onSwapTeamSlot: (slotIndex: Int, characterId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingSlot by remember { mutableStateOf<Int?>(null) }
    val listState = rememberScalingLazyListState()

    val slotCount = (save.teamIds.size + 1).coerceAtMost(GameBalance.MAX_TEAM_SIZE)
    val ownedDefs = remember(save.owned, catalog) {
        catalog.filter { it.id in save.owned }
            .sortedByDescending { def ->
                save.owned[def.id]?.xp ?: 0
            }
    }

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
            if (editingSlot == null) {
                item {
                    ListHeader {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "SQUADRA ATTIVA",
                                color = ArcaneColors.GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = "Tocca uno slot per cambiare",
                                color = ArcaneColors.TextMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }

                items(slotCount, key = { "slot_$it" }) { slotIndex ->
                    val memberId = save.teamIds.getOrNull(slotIndex)
                    val def = memberId?.let { catalogMap[it] }
                    val owned = memberId?.let { save.owned[it] }
                    val slotTitle = if (slotIndex == 0) "Slot 1 · Leader" else "Slot ${slotIndex + 1} · Panchina"

                    Card(
                        onClick = { editingSlot = slotIndex },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = ArcaneColors.SurfaceDark,
                            contentColor = ArcaneColors.TextPrimary,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (slotIndex == 0) ArcaneColors.GoldAccent.copy(alpha = 0.65f) else ArcaneColors.BorderSubtle,
                        ),
                    ) {
                        if (def != null && owned != null) {
                            val stats = AscensionRules.effectiveStats(def, owned)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PixelSprite(
                                    bitmap = spriteRepository.getCharacterBitmap(
                                        spriteBase = def.spriteBase,
                                        rank = stats.rank,
                                        school = def.school,
                                    ),
                                    rank = stats.rank,
                                    school = def.school,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slotTitle,
                                        color = ArcaneColors.TextMuted,
                                        fontSize = 8.sp,
                                        maxLines = 1,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        PixelIcon(
                                            bitmap = spriteRepository.getIconBitmap(
                                                iconFileName = schoolIconFileName(def.school),
                                                fallbackColor = ArcaneColors.schoolColor(def.school),
                                            ),
                                            contentDescription = ArcaneColors.schoolNameIt(def.school),
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Text(
                                            text = def.name,
                                            color = ArcaneColors.TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = "Lv.${stats.level} · HP ${stats.maxHp} · ATK ${stats.atk}",
                                        color = ArcaneColors.schoolColor(def.school),
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "$slotTitle · Vuoto",
                                color = ArcaneColors.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Text(
                                text = "Tocca per aggiungere dal Grimorio",
                                color = ArcaneColors.GoldAccent,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            } else {
                val targetSlot = editingSlot!!
                item {
                    ListHeader {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "SCEGLI PER SLOT ${targetSlot + 1}",
                                color = ArcaneColors.GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            CompactButton(
                                onClick = { editingSlot = null },
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Text(text = "Annulla", fontSize = 10.sp)
                            }
                        }
                    }
                }

                items(ownedDefs, key = { it.id }) { def ->
                    val owned = save.owned[def.id] ?: return@items
                    val stats = AscensionRules.effectiveStats(def, owned)
                    val activeSlotIdx = save.teamIds.indexOf(def.id)
                    val schoolColor = ArcaneColors.schoolColor(def.school)

                    Card(
                        onClick = {
                            onSwapTeamSlot(targetSlot, def.id)
                            editingSlot = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = ArcaneColors.SurfaceDark,
                            contentColor = ArcaneColors.TextPrimary,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (activeSlotIdx == targetSlot) ArcaneColors.GoldAccent else schoolColor.copy(alpha = 0.45f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PixelSprite(
                                bitmap = spriteRepository.getCharacterBitmap(
                                    spriteBase = def.spriteBase,
                                    rank = stats.rank,
                                    school = def.school,
                                ),
                                rank = stats.rank,
                                school = def.school,
                                modifier = Modifier.size(30.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    PixelIcon(
                                        bitmap = spriteRepository.getIconBitmap(
                                            iconFileName = schoolIconFileName(def.school),
                                            fallbackColor = schoolColor,
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = def.name,
                                        color = ArcaneColors.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                val slotTag = if (activeSlotIdx >= 0) " · Slot ${activeSlotIdx + 1}" else ""
                                Text(
                                    text = "Lv.${stats.level} · HP ${stats.maxHp}$slotTag",
                                    color = ArcaneColors.TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
