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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.wearos.arcanedungeon.data.SpriteRepository
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.Rarity
import com.wearos.arcanedungeon.ui.components.PixelIcon
import com.wearos.arcanedungeon.ui.components.PixelSprite
import com.wearos.arcanedungeon.ui.components.schoolIconFileName
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

/**
 * First-launch onboarding screen presenting the 3 starter apprentices.
 */
@Composable
fun StarterScreen(
    catalog: List<CharacterDef>,
    spriteRepository: SpriteRepository,
    onSelectStarter: (String) -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val starters = catalog.filter { it.rarity == Rarity.STARTER }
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
            item {
                ListHeader {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "ARCANE DUNGEON",
                            color = ArcaneColors.GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = "Scegli Apprendista",
                            color = ArcaneColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            items(starters, key = { it.id }) { starter ->
                val schoolColor = ArcaneColors.schoolColor(starter.school)
                Card(
                    onClick = { onSelectStarter(starter.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = ArcaneColors.SurfaceDark,
                        contentColor = ArcaneColors.TextPrimary,
                    ),
                    border = BorderStroke(1.dp, schoolColor.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PixelSprite(
                            bitmap = spriteRepository.getCharacterBitmap(
                                spriteBase = starter.spriteBase,
                                rank = AscensionRank.NOVICE,
                                school = starter.school,
                            ),
                            rank = AscensionRank.NOVICE,
                            school = starter.school,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = starter.name,
                                color = ArcaneColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                PixelIcon(
                                    bitmap = spriteRepository.getIconBitmap(
                                        iconFileName = schoolIconFileName(starter.school),
                                        fallbackColor = schoolColor,
                                    ),
                                    contentDescription = ArcaneColors.schoolNameIt(starter.school),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = ArcaneColors.schoolNameIt(starter.school),
                                    color = schoolColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = "HP ${starter.baseHp} · ATK ${starter.baseAtk} · ${starter.basicMoveName}",
                                color = ArcaneColors.TextMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
            item(key = "starter_guide") {
                CompactButton(
                    onClick = onOpenGuide,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ArcaneColors.SurfaceElevated,
                        contentColor = ArcaneColors.GoldAccent,
                    ),
                ) {
                    Text(
                        text = "? Regole",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
