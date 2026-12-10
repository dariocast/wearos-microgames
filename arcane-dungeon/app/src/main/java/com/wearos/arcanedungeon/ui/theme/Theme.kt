package com.wearos.arcanedungeon.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import com.wearos.arcanedungeon.domain.model.MagicSchool

/**
 * OLED-first dark color palette and magic school styling for Arcane Dungeon.
 */
object ArcaneColors {
    val OledBlack = Color(0xFF000000)
    val SurfaceDark = Color(0xFF100E18)
    val SurfaceElevated = Color(0xFF1A1626)
    val BorderSubtle = Color(0xFF2E2740)

    val GoldAccent = Color(0xFFFFD54F)
    val TextPrimary = Color(0xFFF5F2FF)
    val TextMuted = Color(0xFFA8A0BC)

    val Flame = Color(0xFFE85D3F)
    val Frost = Color(0xFF4FB8E8)
    val Nature = Color(0xFF4CAF50)
    val Storm = Color(0xFFF2C94C)
    val Shadow = Color(0xFF9B51E0)

    val HpHigh = Color(0xFF4CAF50)
    val HpMid = Color(0xFFF2C94C)
    val HpLow = Color(0xFFE85D3F)
    val DangerRed = Color(0xFFFF5252)

    fun schoolColor(school: MagicSchool): Color = when (school) {
        MagicSchool.FLAME -> Flame
        MagicSchool.FROST -> Frost
        MagicSchool.NATURE -> Nature
        MagicSchool.STORM -> Storm
        MagicSchool.SHADOW -> Shadow
    }

    fun schoolNameIt(school: MagicSchool): String = when (school) {
        MagicSchool.FLAME -> "Fiamma"
        MagicSchool.FROST -> "Gelo"
        MagicSchool.NATURE -> "Natura"
        MagicSchool.STORM -> "Tempesta"
        MagicSchool.SHADOW -> "Ombra"
    }
}

private val ArcaneColorScheme = ColorScheme(
    primary = ArcaneColors.GoldAccent,
    primaryDim = Color(0xFFC8A435),
    onPrimary = ArcaneColors.OledBlack,
    secondary = ArcaneColors.Shadow,
    secondaryDim = Color(0xFF6B35A0),
    onSecondary = ArcaneColors.TextPrimary,
    tertiary = ArcaneColors.Frost,
    tertiaryDim = Color(0xFF3184AB),
    onTertiary = ArcaneColors.OledBlack,
    surfaceContainerLow = ArcaneColors.SurfaceDark,
    surfaceContainer = ArcaneColors.SurfaceDark,
    surfaceContainerHigh = ArcaneColors.SurfaceElevated,
    onSurface = ArcaneColors.TextPrimary,
    onSurfaceVariant = ArcaneColors.TextMuted,
    background = ArcaneColors.OledBlack,
    onBackground = ArcaneColors.TextPrimary,
    outline = ArcaneColors.BorderSubtle,
    outlineVariant = Color(0xFF211C30),
    error = ArcaneColors.DangerRed,
    onError = ArcaneColors.OledBlack,
)

@Composable
fun ArcaneDungeonTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ArcaneColorScheme,
        content = content,
    )
}
