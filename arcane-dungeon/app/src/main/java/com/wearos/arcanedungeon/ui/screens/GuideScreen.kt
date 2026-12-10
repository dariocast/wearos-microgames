package com.wearos.arcanedungeon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.wearos.arcanedungeon.data.SpriteRepository
import com.wearos.arcanedungeon.domain.model.MagicSchool
import com.wearos.arcanedungeon.ui.components.PixelIcon
import com.wearos.arcanedungeon.ui.components.schoolIconFileName
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

/**
 * Scrollable on-demand reference guide opened from `?` in Battle, Base Camp, or Starter screens.
 */
@Composable
fun GuideScreen(
    spriteRepository: SpriteRepository,
    onClose: () -> Unit,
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
            item(key = "guide_header") {
                ListHeader {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "GUIDA RAPIDA",
                            color = ArcaneColors.GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = "Regole & Simboli",
                            color = ArcaneColors.TextMuted,
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            item(key = "guide_controls") {
                GuideControlsCard()
            }

            item(key = "guide_actions") {
                GuideActionsCard(spriteRepository = spriteRepository)
            }

            item(key = "guide_schools") {
                GuideSchoolsCard(spriteRepository = spriteRepository)
            }

            item(key = "guide_symbols") {
                GuideSymbolsCard(spriteRepository = spriteRepository)
            }

            item(key = "guide_progression") {
                GuideProgressionCard()
            }

            item(key = "guide_close") {
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcaneColors.GoldAccent,
                        contentColor = ArcaneColors.OledBlack,
                    ),
                ) {
                    Text(
                        text = "Chiudi",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun GuideControlsCard(modifier: Modifier = Modifier) {
    GuideSectionCard(
        title = "Comandi in Battaglia",
        accentColor = ArcaneColors.GoldAccent,
        modifier = modifier,
    ) {
        Text(
            text = "1. Gira la corona (o tocca un'icona in basso) per selezionare l'azione.",
            color = ArcaneColors.TextPrimary,
            fontSize = 10.sp,
        )
        Text(
            text = "2. Tocca la barra al centro (o due volte la stessa icona) per confermare.",
            color = ArcaneColors.TextPrimary,
            fontSize = 10.sp,
        )
        Text(
            text = "Salvataggio automatico a ogni turno: puoi chiudere e riprendere quando vuoi.",
            color = ArcaneColors.TextMuted,
            fontSize = 9.sp,
        )
    }
}

@Composable
internal fun GuideActionsCard(
    spriteRepository: SpriteRepository,
    modifier: Modifier = Modifier,
) {
    GuideSectionCard(
        title = "Le 4 Azioni",
        accentColor = ArcaneColors.Frost,
        modifier = modifier,
    ) {
        GuideIconLine(
            spriteRepository = spriteRepository,
            iconFile = "action_attack.png",
            fallbackColor = ArcaneColors.GoldAccent,
            title = "Attacca",
            detail = "Danno base della tua scuola e +1 carica Speciale (max 3 ●).",
        )
        GuideIconLine(
            spriteRepository = spriteRepository,
            iconFile = "action_special.png",
            fallbackColor = ArcaneColors.Flame,
            title = "Speciale (3●)",
            detail = "Incantesimo potenziato. Richiede 3 cariche piene (●●●).",
        )
        GuideIconLine(
            spriteRepository = spriteRepository,
            iconFile = "action_seal.png",
            fallbackColor = ArcaneColors.Frost,
            title = "Sigillo / Cattura",
            detail = "Usa 1 Runa per catturare il nemico. Più efficace con HP bassi; Boss solo ≤30% HP.",
        )
        GuideIconLine(
            spriteRepository = spriteRepository,
            iconFile = "action_party.png",
            fallbackColor = ArcaneColors.Nature,
            title = "Squadra / Cura",
            detail = "Cambia alleato vivo, usa 1 Elisir (+50% HP a un vivo) o ritirati.",
        )
    }
}

@Composable
internal fun GuideSchoolsCard(
    spriteRepository: SpriteRepository,
    modifier: Modifier = Modifier,
) {
    GuideSectionCard(
        title = "Scuole Magiche (x1.5 / x0.7)",
        accentColor = ArcaneColors.Flame,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                MagicSchool.FLAME,
                MagicSchool.NATURE,
                MagicSchool.STORM,
                MagicSchool.FROST,
                MagicSchool.SHADOW,
            ).forEach { school ->
                val color = ArcaneColors.schoolColor(school)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PixelIcon(
                        bitmap = spriteRepository.getIconBitmap(schoolIconFileName(school), color),
                        contentDescription = ArcaneColors.schoolNameIt(school),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = ArcaneColors.schoolNameIt(school).take(3),
                        color = color,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = "Fiamma > Natura > Tempesta > Gelo > Fiamma (x1.5 forte, x0.7 debole).",
            color = ArcaneColors.TextPrimary,
            fontSize = 10.sp,
        )
        Text(
            text = "Ombra ↔ Ombra è x1.5 reciproco; neutrale (x1.0) con le altre 4.",
            color = ArcaneColors.TextMuted,
            fontSize = 9.sp,
        )
    }
}

@Composable
internal fun GuideSymbolsCard(
    spriteRepository: SpriteRepository,
    modifier: Modifier = Modifier,
) {
    GuideSectionCard(
        title = "Simboli in Battaglia",
        accentColor = ArcaneColors.DangerRed,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(ArcaneColors.DangerRed, RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "!",
                    color = ArcaneColors.OledBlack,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Text(
                text = "Al prossimo turno il nemico lancia la sua Speciale: cura o cambia!",
                color = ArcaneColors.TextPrimary,
                fontSize = 10.sp,
            )
        }
        GuideIconLine(
            spriteRepository = spriteRepository,
            iconFile = "icon_rune.png",
            fallbackColor = ArcaneColors.Frost,
            title = "Rune di Vincolo",
            detail = "Servono per catturare creature (3 a inizio run, +2 agli Altari).",
        )
        GuideIconLine(
            spriteRepository = spriteRepository,
            iconFile = "icon_elixir.png",
            fallbackColor = ArcaneColors.Nature,
            title = "Elisir",
            detail = "Cura 50% HP di un alleato vivo. Non rianima gli esausti (0 HP).",
        )
        Text(
            text = "P1/P5 = Piano attuale · ●●○ = Cariche Speciale accumulate.",
            color = ArcaneColors.TextMuted,
            fontSize = 9.sp,
        )
    }
}

@Composable
internal fun GuideProgressionCard(modifier: Modifier = Modifier) {
    GuideSectionCard(
        title = "Crescita, Catture & Altari",
        accentColor = ArcaneColors.Nature,
        modifier = modifier,
    ) {
        Text(
            text = "• I nemici catturati entrano in squadra (max 3) o nel Grimorio. I duplicati danno Essenza (+XP e +Legame).",
            color = ArcaneColors.TextPrimary,
            fontSize = 10.sp,
        )
        Text(
            text = "• Lv 10 = Adepto · Lv 25 = Arcimago: stat potenziate, aura runica e nuove forme per gli Starter.",
            color = ArcaneColors.TextPrimary,
            fontSize = 10.sp,
        )
        Text(
            text = "• Boss ai Piani 5, 10, 15 (+ Abisso 16+) sbloccano Checkpoint. Altari al Piano 3 e dopo i Boss. Se perdi conservi XP, livelli e Grimorio.",
            color = ArcaneColors.TextMuted,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun GuideSectionCard(
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ArcaneColors.SurfaceDark, shape)
            .border(1.dp, accentColor.copy(alpha = 0.55f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}

@Composable
private fun GuideIconLine(
    spriteRepository: SpriteRepository,
    iconFile: String,
    fallbackColor: Color,
    title: String,
    detail: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PixelIcon(
            bitmap = spriteRepository.getIconBitmap(iconFile, fallbackColor),
            contentDescription = title,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(14.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ArcaneColors.TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = detail,
                color = ArcaneColors.TextMuted,
                fontSize = 9.sp,
            )
        }
    }
}
