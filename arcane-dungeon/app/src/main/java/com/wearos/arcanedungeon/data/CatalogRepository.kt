package com.wearos.arcanedungeon.data

import android.content.res.AssetManager
import com.wearos.arcanedungeon.domain.model.CatalogRoot
import com.wearos.arcanedungeon.domain.model.CharacterDef
import kotlinx.serialization.json.Json

/**
 * Loads the bundled character catalog from `assets/catalog.json`.
 */
class CatalogRepository(private val assetManager: AssetManager) {
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): List<CharacterDef> {
        val raw = assetManager.open(CATALOG_ASSET_PATH).bufferedReader().use { it.readText() }
        return json.decodeFromString<CatalogRoot>(raw).characters
    }

    private companion object {
        const val CATALOG_ASSET_PATH = "catalog.json"
    }
}
