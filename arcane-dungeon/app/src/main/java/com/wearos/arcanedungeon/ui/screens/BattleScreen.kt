package com.wearos.arcanedungeon.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.wearos.arcanedungeon.domain.GameBalance
import com.wearos.arcanedungeon.domain.engine.AltarChoice
import com.wearos.arcanedungeon.domain.engine.AscensionRules
import com.wearos.arcanedungeon.domain.engine.BattleAction
import com.wearos.arcanedungeon.domain.engine.CaptureCalculator
import com.wearos.arcanedungeon.domain.engine.TurnResolver
import com.wearos.arcanedungeon.domain.engine.TypeChart
import com.wearos.arcanedungeon.domain.model.ActiveRunState
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.CharacterDef
import com.wearos.arcanedungeon.domain.model.SaveState
import com.wearos.arcanedungeon.ui.GameUiState
import com.wearos.arcanedungeon.ui.UiOverlayMessage
import com.wearos.arcanedungeon.ui.components.HpBar
import com.wearos.arcanedungeon.ui.components.PixelIcon
import com.wearos.arcanedungeon.ui.components.PixelSprite
import com.wearos.arcanedungeon.ui.components.RotaryArcMenu
import com.wearos.arcanedungeon.ui.components.XpBar
import com.wearos.arcanedungeon.ui.components.schoolIconFileName
import com.wearos.arcanedungeon.ui.theme.ArcaneColors
import kotlin.math.roundToInt

/**
 * Primary circular OLED Wear OS combat screen, embedding [AltarScreen] and the Squadra/Cura overlay.
 */
@Composable
fun BattleScreen(
    uiState: GameUiState,
    spriteRepository: SpriteRepository,
    onBattleAction: (BattleAction) -> Unit,
    onAltarChoice: (AltarChoice) -> Unit,
    onRetreat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val run = uiState.activeBattleRun ?: uiState.save.activeRun
    if (run == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ArcaneColors.OledBlack),
        )
        return
    }

    if (run.pendingAltar) {
        AltarScreen(
            floorCleared = run.floor,
            currentRunes = run.runes,
            spriteRepository = spriteRepository,
            onSelectChoice = onAltarChoice,
            modifier = modifier,
        )
        return
    }

    val save = uiState.save
    val catalogMap = uiState.catalogMap
    val enemyDef = catalogMap[run.enemy.characterId]
    val activeMember = run.team.getOrNull(run.activeIndex)
    val playerDef = activeMember?.let { catalogMap[it.characterId] }

    if (enemyDef == null || activeMember == null || playerDef == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ArcaneColors.OledBlack),
        )
        return
    }

    var selectedActionIndex by remember { mutableIntStateOf(0) }
    var showPartyOverlay by remember { mutableStateOf(false) }
    var showGuideOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(run.needsForcedSwitch) {
        if (run.needsForcedSwitch) {
            showPartyOverlay = true
        }
    }

    if (showGuideOverlay) {
        GuideScreen(
            spriteRepository = spriteRepository,
            onClose = { showGuideOverlay = false },
            modifier = modifier,
        )
        return
    }

    if (showPartyOverlay || run.needsForcedSwitch) {
        PartyBattleOverlay(
            run = run,
            save = save,
            catalogMap = catalogMap,
            spriteRepository = spriteRepository,
            onSwitch = { idx ->
                onBattleAction(BattleAction.Switch(idx))
                showPartyOverlay = false
            },
            onUseElixir = { idx ->
                onBattleAction(BattleAction.UseElixir(idx))
                showPartyOverlay = false
            },
            onRetreat = {
                showPartyOverlay = false
                onRetreat()
            },
            onDismiss = {
                if (!run.needsForcedSwitch) {
                    showPartyOverlay = false
                }
            },
            modifier = modifier,
        )
        return
    }

    val playerOwned = save.owned[activeMember.characterId]
    val playerXp = playerOwned?.xp ?: 0
    val playerLevel = AscensionRules.levelForXp(playerXp)
    val playerRank = AscensionRules.rankForLevel(playerLevel)
    val currentLevelFloorXp = AscensionRules.xpRequiredForLevel(playerLevel)
    val nextLevelXp = AscensionRules.xpRequiredForLevel((playerLevel + 1).coerceAtMost(GameBalance.MAX_LEVEL))
    val playerXpFraction = if (playerLevel >= GameBalance.MAX_LEVEL || nextLevelXp <= currentLevelFloorXp) {
        1f
    } else {
        ((playerXp - currentLevelFloorXp).toFloat() / (nextLevelXp - currentLevelFloorXp).toFloat()).coerceIn(0f, 1f)
    }
    val matchup = TypeChart.multiplier(playerDef.school, enemyDef.school)
    val enemyRank = AscensionRules.rankForLevel(run.enemy.level)
    val enemyTelegraphed = TurnResolver.isEnemySpecialTelegraphed(run.enemy)
    val isBossBlockedForSeal = run.enemy.isBoss && !CaptureCalculator.canAttemptSeal(run.enemy)

    val density = LocalDensity.current
    val lungePx = with(density) { 10.dp.toPx() }
    val shakePx = with(density) { 5.dp.toPx() }

    val playerOffsetX by animateFloatAsState(
        targetValue = when {
            uiState.playerLunging -> lungePx
            uiState.playerShaking -> -shakePx
            else -> 0f
        },
        animationSpec = tween(durationMillis = 120),
        label = "playerOffset",
    )
    val enemyOffsetX by animateFloatAsState(
        targetValue = when {
            uiState.enemyLunging -> -lungePx
            uiState.enemyShaking -> shakePx
            else -> 0f
        },
        animationSpec = tween(durationMillis = 120),
        label = "enemyOffset",
    )

    val confirmIndex: (Int) -> Unit = { index ->
        if (!uiState.isAnimating) {
            when (index) {
                0 -> onBattleAction(BattleAction.Attack)
                1 -> if (activeMember.specialCharges >= GameBalance.MAX_SPECIAL_CHARGES) {
                    onBattleAction(BattleAction.Special)
                }
                2 -> if (run.runes > 0 && !isBossBlockedForSeal) {
                    onBattleAction(BattleAction.Seal)
                }
                3 -> showPartyOverlay = true
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ArcaneColors.OledBlack),
    ) {
        val compact = maxWidth < 210.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 14.dp, bottom = if (compact) 6.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Enemy HUD + Sprite (Top chord inset for circular bezel safety)
            Column(
                modifier = Modifier
                    .padding(horizontal = if (compact) 44.dp else 42.dp)
                    .widthIn(max = if (compact) 112.dp else 136.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "P${run.floor}",
                        color = ArcaneColors.GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    PixelIcon(
                        bitmap = spriteRepository.getIconBitmap(
                            iconFileName = schoolIconFileName(enemyDef.school),
                            fallbackColor = ArcaneColors.schoolColor(enemyDef.school),
                        ),
                        contentDescription = ArcaneColors.schoolNameIt(enemyDef.school),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Lv.${run.enemy.level} ${enemyDef.name}",
                        color = ArcaneColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    HpBar(
                        current = run.enemy.currentHp,
                        max = run.enemy.maxHp,
                        accentColor = hpAccent(run.enemy.currentHp, run.enemy.maxHp),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${run.enemy.currentHp}/${run.enemy.maxHp}",
                        color = ArcaneColors.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    if (enemyTelegraphed) {
                        Box(
                            modifier = Modifier
                                .background(ArcaneColors.DangerRed, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp),
                        ) {
                            Text(
                                text = "!",
                                color = ArcaneColors.OledBlack,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                PixelSprite(
                    bitmap = spriteRepository.getCharacterBitmap(
                        spriteBase = enemyDef.spriteBase,
                        rank = enemyRank,
                        school = enemyDef.school,
                    ),
                    rank = enemyRank,
                    school = enemyDef.school,
                    offsetX = enemyOffsetX,
                    hitFlashColor = if (uiState.hitFlashOnEnemy) {
                        uiState.hitFlashSchool?.let { ArcaneColors.schoolColor(it) }
                    } else {
                        null
                    },
                    modifier = Modifier.size(
                        if (compact) {
                            if (run.enemy.isBoss) 32.dp else 26.dp
                        } else {
                            if (run.enemy.isBoss) 40.dp else 32.dp
                        },
                    ),
                )
            }

            // 2. Center Tap-to-Confirm Arena & ? Help Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 14.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CenterBattleFeedback(
                    uiState = uiState,
                    run = run,
                    enemyDef = enemyDef,
                    playerDef = playerDef,
                    selectedActionIndex = selectedActionIndex,
                    isBossBlockedForSeal = isBossBlockedForSeal,
                    compact = compact,
                    spriteRepository = spriteRepository,
                    onTapConfirm = { confirmIndex(selectedActionIndex) },
                    modifier = Modifier.weight(1f),
                )
                HelpCircleButton(
                    enabled = !uiState.isAnimating,
                    onClick = { showGuideOverlay = true },
                )
            }

            // 3. Active Player Sprite + HP + Special Pips + Resources
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 22.dp else 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PixelSprite(
                        bitmap = spriteRepository.getCharacterBitmap(
                            spriteBase = playerDef.spriteBase,
                            rank = playerRank,
                            school = playerDef.school,
                        ),
                        rank = playerRank,
                        school = playerDef.school,
                        offsetX = playerOffsetX,
                        hitFlashColor = if (!uiState.hitFlashOnEnemy) {
                            uiState.hitFlashSchool?.let { ArcaneColors.schoolColor(it) }
                        } else {
                            null
                        },
                        modifier = Modifier.size(if (compact) 28.dp else 34.dp),
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PixelIcon(
                                bitmap = spriteRepository.getIconBitmap(
                                    iconFileName = schoolIconFileName(playerDef.school),
                                    fallbackColor = ArcaneColors.schoolColor(playerDef.school),
                                ),
                                contentDescription = ArcaneColors.schoolNameIt(playerDef.school),
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Lv.$playerLevel",
                                color = ArcaneColors.GoldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            HpBar(
                                current = activeMember.currentHp,
                                max = activeMember.maxHp,
                                accentColor = hpAccent(activeMember.currentHp, activeMember.maxHp),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${activeMember.currentHp}/${activeMember.maxHp}",
                                color = ArcaneColors.TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        XpBar(
                            fraction = playerXpFraction,
                            accentColor = ArcaneColors.Frost,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                SpecialChargePips(
                                    charges = activeMember.specialCharges,
                                    maxCharges = GameBalance.MAX_SPECIAL_CHARGES,
                                )
                                if (matchup != GameBalance.TYPE_NEUTRAL_MULTIPLIER) {
                                    val isStrong = matchup >= GameBalance.TYPE_EFFECTIVE_MULTIPLIER
                                    Text(
                                        text = if (isStrong) "▲x1.5" else "▼x0.7",
                                        color = if (isStrong) ArcaneColors.GoldAccent else ArcaneColors.DangerRed,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PixelIcon(
                                        bitmap = spriteRepository.getIconBitmap("icon_rune.png", ArcaneColors.Frost),
                                        contentDescription = "Rune",
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "${run.runes}",
                                        color = ArcaneColors.Frost,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PixelIcon(
                                        bitmap = spriteRepository.getIconBitmap("icon_elixir.png", ArcaneColors.Nature),
                                        contentDescription = "Elisir",
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "${run.elixirs}",
                                        color = ArcaneColors.Nature,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Bottom Rotary Crown Action Arc
            RotaryArcMenu(
                selectedIndex = selectedActionIndex,
                specialCharges = activeMember.specialCharges,
                runes = run.runes,
                isBossBlockedForSeal = isBossBlockedForSeal,
                onSelectIndex = { selectedActionIndex = it },
                onConfirmIndex = confirmIndex,
                iconProvider = { fileName ->
                    spriteRepository.getIconBitmap(fileName, ArcaneColors.GoldAccent)
                },
            )
        }
    }
}

@Composable
private fun CenterBattleFeedback(
    uiState: GameUiState,
    run: ActiveRunState,
    enemyDef: CharacterDef,
    playerDef: CharacterDef,
    selectedActionIndex: Int,
    isBossBlockedForSeal: Boolean,
    compact: Boolean,
    spriteRepository: SpriteRepository,
    onTapConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeMember = run.team[run.activeIndex]
    val sealStep = uiState.sealPulseStep

    val selectedIconFile = when (selectedActionIndex) {
        0 -> "action_attack.png"
        1 -> "action_special.png"
        2 -> "action_seal.png"
        else -> "action_party.png"
    }

    val (promptText, promptColor, enabled) = when (selectedActionIndex) {
        0 -> Triple("${playerDef.basicMoveName} (+1●)", ArcaneColors.GoldAccent, true)
        1 -> if (activeMember.specialCharges >= GameBalance.MAX_SPECIAL_CHARGES) {
            Triple("${playerDef.specialMoveName} (3●)", ArcaneColors.GoldAccent, true)
        } else {
            Triple(
                "Speciale (${activeMember.specialCharges}/${GameBalance.MAX_SPECIAL_CHARGES}●)",
                ArcaneColors.TextMuted,
                false,
            )
        }
        2 -> when {
            isBossBlockedForSeal -> Triple("Boss HP > 30%", ArcaneColors.DangerRed, false)
            run.runes <= 0 -> Triple("0 Rune", ArcaneColors.TextMuted, false)
            else -> {
                val pct = (CaptureCalculator.sealProbability(run.enemy, enemyDef) * 100f).roundToInt()
                Triple("Cattura ($pct%)", ArcaneColors.Frost, true)
            }
        }
        else -> Triple("Squadra / Cura", ArcaneColors.TextPrimary, true)
    }

    Box(
        modifier = modifier
            .height(if (compact) 28.dp else 32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ArcaneColors.SurfaceDark.copy(alpha = 0.90f), RoundedCornerShape(16.dp))
            .border(
                width = 1.dp,
                color = when {
                    sealStep > 0 -> ArcaneColors.Frost
                    uiState.overlayMessage is UiOverlayMessage.VictoryBanner -> ArcaneColors.GoldAccent
                    enabled && !uiState.isAnimating -> promptColor.copy(alpha = 0.75f)
                    else -> ArcaneColors.BorderSubtle
                },
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                enabled = !uiState.isAnimating && enabled,
                role = Role.Button,
                onClick = onTapConfirm,
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (val overlay = uiState.overlayMessage) {
            is UiOverlayMessage.DamagePopup -> {
                val multTag = when {
                    overlay.multiplier >= GameBalance.TYPE_EFFECTIVE_MULTIPLIER -> " x1.5!"
                    overlay.multiplier <= GameBalance.TYPE_RESISTED_MULTIPLIER -> " x0.7"
                    else -> ""
                }
                val targetPrefix = if (overlay.targetIsEnemy) "Tu: -" else "Subiti -"
                val dmgColor = when {
                    !overlay.targetIsEnemy -> ArcaneColors.DangerRed
                    overlay.multiplier >= GameBalance.TYPE_EFFECTIVE_MULTIPLIER -> ArcaneColors.GoldAccent
                    overlay.multiplier <= GameBalance.TYPE_RESISTED_MULTIPLIER -> ArcaneColors.TextMuted
                    else -> ArcaneColors.TextPrimary
                }
                Text(
                    text = "$targetPrefix${overlay.amount}$multTag",
                    color = dmgColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            is UiOverlayMessage.HealPopup -> {
                Text(
                    text = "+${overlay.amount} HP",
                    color = ArcaneColors.Nature,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            is UiOverlayMessage.SealFeedback -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!overlay.finished) {
                        SealRunicCircle(
                            pulseStep = sealStep.coerceAtLeast(overlay.pulseIndex),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Sigillo ${overlay.pulseIndex}/3",
                            color = ArcaneColors.Frost,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    } else {
                        Text(
                            text = if (overlay.captured) "Vincolato!" else "Sigillo spezzato!",
                            color = if (overlay.captured) ArcaneColors.GoldAccent else ArcaneColors.DangerRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            is UiOverlayMessage.CaptureBanner -> {
                Text(
                    text = if (overlay.infusedDuplicate) {
                        "Essenza +1 Legame!"
                    } else {
                        "${overlay.characterName} Lv.${overlay.level}!"
                    },
                    color = ArcaneColors.GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            is UiOverlayMessage.VictoryBanner -> {
                val text = when {
                    overlay.newRank != null -> "${overlay.newRank.titleIt}! Lv.${overlay.leveledUpTo}"
                    overlay.leveledUpTo != null -> "LEVEL UP! Lv.${overlay.leveledUpTo} (+${overlay.xpActive})"
                    else -> "+${overlay.xpActive} XP"
                }
                Text(
                    text = text,
                    color = if (overlay.leveledUpTo != null) ArcaneColors.GoldAccent else ArcaneColors.Frost,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            else -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PixelIcon(
                        bitmap = spriteRepository.getIconBitmap(selectedIconFile, promptColor),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = promptText,
                        color = promptColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpCircleButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(ArcaneColors.SurfaceDark.copy(alpha = 0.92f), CircleShape)
            .border(1.dp, ArcaneColors.GoldAccent.copy(alpha = 0.7f), CircleShape)
            .semantics { contentDescription = "Guida e regole" }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "?",
            color = ArcaneColors.GoldAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SealRunicCircle(
    pulseStep: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f - 1.dp.toPx()
        drawCircle(
            color = ArcaneColors.Frost.copy(alpha = 0.45f),
            radius = radius,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        val innerRadius = (radius * (0.35f + 0.2f * pulseStep.coerceIn(1, 3))).coerceAtMost(radius)
        drawCircle(
            color = ArcaneColors.GoldAccent,
            radius = innerRadius,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        drawCircle(
            color = ArcaneColors.Frost,
            radius = 2.dp.toPx(),
            center = Offset(size.width / 2f, size.height / 2f),
        )
    }
}

@Composable
private fun SpecialChargePips(
    charges: Int,
    maxCharges: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until maxCharges) {
            val filled = i < charges
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(
                        color = if (filled) ArcaneColors.GoldAccent else Color.Transparent,
                        shape = CircleShape,
                    )
                    .border(
                        width = 1.dp,
                        color = if (filled) ArcaneColors.GoldAccent else ArcaneColors.TextMuted,
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun PartyBattleOverlay(
    run: ActiveRunState,
    save: SaveState,
    catalogMap: Map<String, CharacterDef>,
    spriteRepository: SpriteRepository,
    onSwitch: (Int) -> Unit,
    onUseElixir: (Int) -> Unit,
    onRetreat: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmRetreat by remember { mutableStateOf(false) }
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
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                ListHeader {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (run.needsForcedSwitch) "SCEGLI SOSTITUTO" else "SQUADRA / CURA",
                            color = if (run.needsForcedSwitch) ArcaneColors.DangerRed else ArcaneColors.GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        PixelIcon(
                            bitmap = spriteRepository.getIconBitmap("icon_elixir.png", ArcaneColors.Nature),
                            contentDescription = "Elisir",
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${run.elixirs}",
                            color = ArcaneColors.Nature,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            items(run.team.size, key = { index -> "party_$index" }) { index ->
                val member = run.team[index]
                val def = catalogMap[member.characterId] ?: return@items
                val isActive = index == run.activeIndex
                val isAlive = member.currentHp > 0
                val owned = save.owned[member.characterId]
                val rank = owned?.let { AscensionRules.rankForLevel(AscensionRules.levelForXp(it.xp)) }
                    ?: AscensionRank.NOVICE
                val canSwitch = isAlive && !isActive
                val canElixir = isAlive && member.currentHp < member.maxHp && run.elixirs > 0 && !run.needsForcedSwitch

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ArcaneColors.SurfaceDark, RoundedCornerShape(10.dp))
                        .border(
                            width = 1.dp,
                            color = when {
                                isActive -> ArcaneColors.GoldAccent
                                isAlive -> ArcaneColors.BorderSubtle
                                else -> ArcaneColors.DangerRed.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(10.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PixelSprite(
                            bitmap = spriteRepository.getCharacterBitmap(def.spriteBase, rank, def.school),
                            rank = rank,
                            school = def.school,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = def.name,
                                color = if (isAlive) ArcaneColors.TextPrimary else ArcaneColors.TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                HpBar(
                                    current = member.currentHp,
                                    max = member.maxHp,
                                    accentColor = hpAccent(member.currentHp, member.maxHp),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${member.currentHp}/${member.maxHp}",
                                    color = ArcaneColors.TextMuted,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isActive) {
                            Text(
                                text = if (isAlive) "In campo" else "Esausto",
                                color = if (isAlive) ArcaneColors.GoldAccent else ArcaneColors.DangerRed,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else if (canSwitch) {
                            CompactButton(onClick = { onSwitch(index) }) {
                                Text(text = "Scambia", fontSize = 9.sp)
                            }
                        } else {
                            Text(
                                text = "Esausto",
                                color = ArcaneColors.DangerRed,
                                fontSize = 9.sp,
                            )
                        }

                        if (!run.needsForcedSwitch && isAlive) {
                            CompactButton(
                                onClick = { onUseElixir(index) },
                                enabled = canElixir,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = ArcaneColors.Nature.copy(alpha = 0.25f),
                                    contentColor = ArcaneColors.Nature,
                                ),
                            ) {
                                Text(text = "Elisir", fontSize = 9.sp)
                            }
                        }
                    }
                }
            }

            if (!run.needsForcedSwitch) {
                item(key = "retreat_button") {
                    Button(
                        onClick = {
                            if (confirmRetreat) {
                                onRetreat()
                            } else {
                                confirmRetreat = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = if (confirmRetreat) {
                            ButtonDefaults.buttonColors(
                                containerColor = ArcaneColors.DangerRed,
                                contentColor = ArcaneColors.OledBlack,
                            )
                        } else {
                            ButtonDefaults.outlinedButtonColors(
                                contentColor = ArcaneColors.DangerRed,
                            )
                        },
                        border = BorderStroke(1.dp, ArcaneColors.DangerRed.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = if (confirmRetreat) "Conferma Ritirata" else "Ritirati al Campo Base",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }

                item(key = "dismiss_button") {
                    CompactButton(onClick = onDismiss) {
                        Text(text = "Chiudi", fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

private fun hpAccent(current: Int, max: Int): Color {
    val ratio = if (max > 0) current.toFloat() / max.toFloat() else 0f
    return when {
        ratio > 0.50f -> ArcaneColors.HpHigh
        ratio > 0.25f -> ArcaneColors.HpMid
        else -> ArcaneColors.HpLow
    }
}
