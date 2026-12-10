package com.wearos.arcanedungeon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.wearos.arcanedungeon.data.SpriteRepository
import com.wearos.arcanedungeon.ui.theme.ArcaneColors

private const val TUTORIAL_STEPS = 4

/**
 * First-launch 4-step interactive tutorial explaining controls, 4 actions, schools, and progression.
 */
@Composable
fun TutorialScreen(
    spriteRepository: SpriteRepository,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberScalingLazyListState()

    LaunchedEffect(stepIndex) {
        listState.scrollToItem(0)
    }

    val stepTitle = when (stepIndex) {
        0 -> "Comandi rapidi"
        1 -> "Le 4 Azioni"
        2 -> "Scuole & Avviso !"
        else -> "Crescita & Dungeon"
    }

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
            item(key = "tutorial_header") {
                ListHeader {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "TUTORIAL · ${stepIndex + 1}/$TUTORIAL_STEPS",
                            color = ArcaneColors.GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = stepTitle,
                            color = ArcaneColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            when (stepIndex) {
                0 -> item(key = "tutorial_card_0") { GuideControlsCard() }
                1 -> item(key = "tutorial_card_1") { GuideActionsCard(spriteRepository = spriteRepository) }
                2 -> {
                    item(key = "tutorial_card_2a") { GuideSchoolsCard(spriteRepository = spriteRepository) }
                    item(key = "tutorial_card_2b") { GuideSymbolsCard(spriteRepository = spriteRepository) }
                }
                else -> item(key = "tutorial_card_3") { GuideProgressionCard() }
            }

            item(key = "tutorial_next") {
                Button(
                    onClick = {
                        if (stepIndex < TUTORIAL_STEPS - 1) {
                            stepIndex += 1
                        } else {
                            onFinish()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcaneColors.GoldAccent,
                        contentColor = ArcaneColors.OledBlack,
                    ),
                ) {
                    Text(
                        text = if (stepIndex < TUTORIAL_STEPS - 1) "Avanti" else "Inizia!",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            if (stepIndex < TUTORIAL_STEPS - 1) {
                item(key = "tutorial_skip") {
                    CompactButton(
                        onClick = onFinish,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = ArcaneColors.SurfaceElevated,
                            contentColor = ArcaneColors.TextMuted,
                        ),
                    ) {
                        Text(
                            text = "Salta",
                            fontSize = 10.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
