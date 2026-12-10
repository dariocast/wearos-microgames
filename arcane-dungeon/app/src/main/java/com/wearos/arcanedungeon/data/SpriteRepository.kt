package com.wearos.arcanedungeon.data

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.wearos.arcanedungeon.domain.model.AscensionRank
import com.wearos.arcanedungeon.domain.model.MagicSchool
import java.util.concurrent.ConcurrentHashMap

/**
 * Decodes and caches character sprites and UI icons from assets, falling back to
 * deterministic 16x16 procedural pixel-art bitmaps when an asset is missing or unreadable.
 */
class SpriteRepository(private val assetManager: AssetManager) {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun getCharacterBitmap(
        spriteBase: String,
        rank: AscensionRank,
        school: MagicSchool,
    ): ImageBitmap {
        val cacheKey = "char:$spriteBase:${rank.name}:${school.name}"
        return cache.computeIfAbsent(cacheKey) {
            var decoded: ImageBitmap? = null
            SpritePathResolver.resolveExisting(spriteBase, rank) { path ->
                decoded = decodeAssetBitmap(path)
                decoded != null
            }
            decoded ?: createProceduralCharacterBitmap(school = school, rank = rank)
        }
    }

    fun getIconBitmap(
        iconFileName: String,
        fallbackColor: Color,
    ): ImageBitmap {
        val cacheKey = "icon:$iconFileName:${fallbackColor.toArgb()}"
        return cache.computeIfAbsent(cacheKey) {
            decodeAssetBitmap("icons/$iconFileName") ?: createProceduralShieldBitmap(fallbackColor)
        }
    }

    private fun decodeAssetBitmap(path: String): ImageBitmap? = try {
        val options = BitmapFactory.Options().apply {
            inScaled = false
        }
        assetManager.open(path).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }

    private fun createProceduralCharacterBitmap(
        school: MagicSchool,
        rank: AscensionRank,
    ): ImageBitmap {
        val base = schoolFallbackColor(school)
        val dark = darken(base, 0.35f)
        val mid = base
        val light = lighten(base, 0.45f)
        val core = lighten(base, 0.78f)
        val gold = Color(0xFFFFD54F)

        val pattern = when (rank) {
            AscensionRank.NOVICE -> CHARACTER_ORB_NOVICE
            AscensionRank.ADEPT -> CHARACTER_ORB_ADEPT
            AscensionRank.ARCHMAGE -> CHARACTER_ORB_ARCHMAGE
        }

        val palette = mapOf(
            '.' to 0,
            'D' to dark.toArgb(),
            'M' to mid.toArgb(),
            'L' to light.toArgb(),
            'C' to core.toArgb(),
            'G' to gold.toArgb(),
        )
        return renderPixelPattern(pattern, palette)
    }

    private fun createProceduralShieldBitmap(fallbackColor: Color): ImageBitmap {
        val dark = darken(fallbackColor, 0.35f)
        val light = lighten(fallbackColor, 0.45f)
        val core = lighten(fallbackColor, 0.75f)
        val palette = mapOf(
            '.' to 0,
            'D' to dark.toArgb(),
            'M' to fallbackColor.toArgb(),
            'L' to light.toArgb(),
            'C' to core.toArgb(),
        )
        return renderPixelPattern(SHIELD_ICON_PATTERN, palette)
    }

    private fun renderPixelPattern(
        rows: List<String>,
        palette: Map<Char, Int>,
    ): ImageBitmap {
        val bitmap = Bitmap.createBitmap(FALLBACK_SIZE, FALLBACK_SIZE, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(FALLBACK_SIZE * FALLBACK_SIZE)
        for (y in 0 until FALLBACK_SIZE) {
            val row = rows[y]
            for (x in 0 until FALLBACK_SIZE) {
                pixels[y * FALLBACK_SIZE + x] = palette[row[x]] ?: 0
            }
        }
        bitmap.setPixels(pixels, 0, FALLBACK_SIZE, 0, 0, FALLBACK_SIZE, FALLBACK_SIZE)
        return bitmap.asImageBitmap()
    }

    private fun schoolFallbackColor(school: MagicSchool): Color = when (school) {
        MagicSchool.FLAME -> Color(0xFFE85D3F)
        MagicSchool.FROST -> Color(0xFF4FB8E8)
        MagicSchool.NATURE -> Color(0xFF4CAF50)
        MagicSchool.STORM -> Color(0xFFF2C94C)
        MagicSchool.SHADOW -> Color(0xFF9B51E0)
    }

    private fun darken(color: Color, factor: Float): Color = Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = color.alpha,
    )

    private fun lighten(color: Color, amount: Float): Color = Color(
        red = (color.red + (1f - color.red) * amount).coerceIn(0f, 1f),
        green = (color.green + (1f - color.green) * amount).coerceIn(0f, 1f),
        blue = (color.blue + (1f - color.blue) * amount).coerceIn(0f, 1f),
        alpha = color.alpha,
    )

    private companion object {
        const val FALLBACK_SIZE = 16

        val CHARACTER_ORB_NOVICE = listOf(
            "................",
            ".......GG.......",
            ".....DDDDDD.....",
            "....DLLLLLLD....",
            "...DLCCCCCCLD...",
            "..DLCCMMMMCCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DDMMMMMMMMDD..",
            "...DMMMMMMMMD...",
            "....DMMMMMMD....",
            ".....DDDDDD.....",
            "................",
            "................",
        )

        val CHARACTER_ORB_ADEPT = listOf(
            "................",
            ".....GG..GG.....",
            ".....DDDDDD.....",
            "....DLLLLLLD....",
            "...DLCCCCCCLD...",
            "..DLCCMMMMCCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DDMMMMMMMMDD..",
            "...DMMMMMMMMD...",
            "....DMMMMMMD....",
            ".....DDDDDD.....",
            "................",
            "................",
        )

        val CHARACTER_ORB_ARCHMAGE = listOf(
            "................",
            "....GG.GG.GG....",
            ".....DDDDDD.....",
            "....DLLLLLLD....",
            "...DLCCCCCCLD...",
            "..DLCCMMMMCCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DLCMMMMMMCLD..",
            "..DDMMMMMMMMDD..",
            "...DMMMMMMMMD...",
            "....DMMMMMMD....",
            ".....DDDDDD.....",
            "................",
            "................",
        )

        val SHIELD_ICON_PATTERN = listOf(
            "................",
            "...DDDDDDDDDD...",
            "..DLLLLLLLLLLD..",
            "..DLCCCCCCCCMD..",
            "..DLCCMMMMMMMD..",
            "..DLCMMMMMMMMD..",
            "..DLCMMMMMMMMD..",
            "..DLCMMMMMMMMD..",
            "...DMMMMMMMMD...",
            "...DMMMMMMMMD...",
            "....DMMMMMMD....",
            ".....DMMMMD.....",
            "......DMMD......",
            ".......DD.......",
            "................",
            "................",
        )
    }
}
