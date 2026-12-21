package com.wearos.arcanedungeon.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.wearos.arcanedungeon.data.SpriteRepository
import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.engine.AltarChoice
import com.wearos.arcanedungeon.ui.components.PixelIcon
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

/**
 * One-tap Altar blessing screen shown inside [BattleScreen] when `pendingAltar == true`.
 */
@Composable
fun AltarScreen(
    floorCleared: Int,
    currentRunes: Int,
    spriteRepository: SpriteRepository,
    onSelectChoice: (AltarChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberScalingLazyListState()

    ScreenScaffold(
        scrollState = listState,
        modifier = modifier
            .fillMaxSize()
            .background(ArcaneColors.OledBlack),
        scrollIndicator = { ScrollIndicator(state = listState) },
    ) { contentPadding ->
        ScalingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "altar_header") {
                ListHeader {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "ALTARE · PIANO $floorCleared",
                            color = ArcaneColors.GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        Text(
                            text = "Scegli una benedizione",
                            color = ArcaneColors.TextMuted,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }

            item(key = "altar_runes") {
                Card(
                    onClick = { onSelectChoice(AltarChoice.GAIN_RUNES) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = ArcaneColors.SurfaceDark,
                        contentColor = ArcaneColors.TextPrimary,
                    ),
                    border = BorderStroke(1.dp, ArcaneColors.Frost.copy(alpha = 0.75f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PixelIcon(
                            bitmap = spriteRepository.getIconBitmap("icon_rune.png", ArcaneColors.Frost),
                            contentDescription = "Rune di Vincolo",
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "+${GameBalance.ALTAR_BONUS_RUNES} Rune di Vincolo",
                                color = ArcaneColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Attuali: $currentRunes",
                                color = ArcaneColors.Frost,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            item(key = "altar_heal") {
                Card(
                    onClick = { onSelectChoice(AltarChoice.HEAL_PARTY) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = ArcaneColors.SurfaceDark,
                        contentColor = ArcaneColors.TextPrimary,
                    ),
                    border = BorderStroke(1.dp, ArcaneColors.Nature.copy(alpha = 0.75f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PixelIcon(
                            bitmap = spriteRepository.getIconBitmap("icon_elixir.png", ArcaneColors.Nature),
                            contentDescription = "Elisir Altare",
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cura 50% + Rianima 30%",
                                color = ArcaneColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Tutta la squadra",
                                color = ArcaneColors.Nature,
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
