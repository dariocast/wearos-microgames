package com.wearos.arcanedungeon.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.wearos.arcanedungeon.domain.engine.AscensionRules
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.SaveState
import com.wearos.arcanedungeon.ui.components.PixelIcon
import com.wearos.arcanedungeon.ui.components.PixelSprite
import com.wearos.arcanedungeon.ui.components.schoolIconFileName
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

/**
 * Permanent Grimoire bestiary showing discovered characters and `?` silhouettes for locked ones.
 */
@Composable
fun GrimoireScreen(
    save: SaveState,
    catalog: List<CharacterDef>,
    spriteRepository: SpriteRepository,
    modifier: Modifier = Modifier,
) {
    var selectedCharacter by remember { mutableStateOf<CharacterDef?>(null) }
    val listState = rememberScalingLazyListState()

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
            val detail = selectedCharacter
            if (detail == null) {
                item {
                    ListHeader {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "GRIMORIO",
                                color = ArcaneColors.GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = "${save.owned.size}/${catalog.size} Scoperti",
                                color = ArcaneColors.TextMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }

                items(catalog, key = { it.id }) { def ->
                    val owned = save.owned[def.id]
                    val schoolColor = ArcaneColors.schoolColor(def.school)

                    if (owned != null) {
                        val stats = AscensionRules.effectiveStats(def, owned)
                        Card(
                            onClick = { selectedCharacter = def },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = ArcaneColors.SurfaceDark,
                                contentColor = ArcaneColors.TextPrimary,
                            ),
                            border = BorderStroke(1.dp, schoolColor.copy(alpha = 0.6f)),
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
                                        text = "Lv.${stats.level} · ${stats.rank.titleIt} · Legame +${owned.bond}",
                                        color = ArcaneColors.TextMuted,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    } else {
                        // Undiscovered entry silhouette with `?` badge
                        Card(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = ArcaneColors.OledBlack,
                                contentColor = ArcaneColors.TextMuted,
                            ),
                            border = BorderStroke(1.dp, ArcaneColors.BorderSubtle.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(ArcaneColors.SurfaceDark, RoundedCornerShape(6.dp))
                                        .border(1.dp, ArcaneColors.BorderSubtle, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "?",
                                        color = ArcaneColors.TextMuted,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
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
                                            contentDescription = ArcaneColors.schoolNameIt(def.school),
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Text(
                                            text = "???",
                                            color = ArcaneColors.TextMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = "Piani ${def.minFloor}-${def.maxFloor}",
                                        color = ArcaneColors.TextMuted.copy(alpha = 0.7f),
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val owned = save.owned[detail.id]
                if (owned != null) {
                    val stats = AscensionRules.effectiveStats(detail, owned)
                    val schoolColor = ArcaneColors.schoolColor(detail.school)
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PixelSprite(
                                bitmap = spriteRepository.getCharacterBitmap(
                                    spriteBase = detail.spriteBase,
                                    rank = stats.rank,
                                    school = detail.school,
                                ),
                                rank = stats.rank,
                                school = detail.school,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PixelIcon(
                                    bitmap = spriteRepository.getIconBitmap(
                                        iconFileName = schoolIconFileName(detail.school),
                                        fallbackColor = schoolColor,
                                    ),
                                    contentDescription = ArcaneColors.schoolNameIt(detail.school),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = detail.name,
                                    color = ArcaneColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Text(
                                text = "Lv.${stats.level} ${stats.rank.titleIt} · Legame +${owned.bond}",
                                color = schoolColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "HP ${stats.maxHp} · ATK ${stats.atk} · DEF ${stats.def} · SPD ${stats.spd}",
                                color = ArcaneColors.TextPrimary,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "${detail.basicMoveName} / ${detail.specialMoveName}",
                                color = ArcaneColors.GoldAccent,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = detail.lore,
                                color = ArcaneColors.TextMuted,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            CompactButton(onClick = { selectedCharacter = null }) {
                                Text(text = "Indietro", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
