package dev.neoworks.pathways.core.map.style

import dev.neoworks.pathways.core.model.RegionId
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Light or dark look of the map. */
internal enum class MapTheme { Light, Dark }

/** The tiles of one installed region: an absolute path to its `map.pmtiles`. */
internal data class RegionTiles(val regionId: RegionId, val tilesPath: String)

/** Where MapLibre finds the sprite sheet and glyph ranges, as `file://` URLs. */
internal data class StyleResources(val spriteUrl: String, val glyphsUrl: String)

/**
 * Turns the bundled OpenMapTiles style [template] into a complete MapLibre style for
 * the regions that are installed right now.
 *
 * The template's layers all read from one source named [TEMPLATE_SOURCE]. A MapLibre
 * layer reads exactly one source, so each region gets its own source and a copy of
 * every layer. Copies of one template layer stay next to each other, which keeps the
 * drawing order of the template (roads over land, labels over roads) across regions.
 *
 * Pure: no I/O, so it is easy to test.
 */
internal class MapStyleBuilder(private val template: JsonObject) {
    private val templateLayers: List<JsonObject> = template.getValue("layers").jsonArray.map { it.jsonObject }

    /**
     * @param resources null when the sprite and glyph files could not be installed; the map
     *   then draws without icons and labels instead of failing.
     */
    fun build(regions: List<RegionTiles>, resources: StyleResources?, theme: MapTheme): String {
        val sorted = regions.sortedBy { it.regionId.value }
        val style = buildJsonObject {
            put("version", STYLE_VERSION)
            put("name", "Pathways ${theme.name.lowercase()}")
            template["metadata"]?.let { put("metadata", it) }
            if (resources != null) {
                put("sprite", resources.spriteUrl)
                put("glyphs", resources.glyphsUrl)
            }
            put("sources", JsonObject(sorted.associate { sourceId(it.regionId) to vectorSource(it) }))
            put("layers", JsonArray(layers(sorted, theme)))
        }
        return style.toString()
    }

    private fun layers(regions: List<RegionTiles>, theme: MapTheme): List<JsonElement> = templateLayers.flatMap { layer ->
        val themed = if (theme == MapTheme.Dark) DarkStyle.convert(layer) else layer
        if (layer["source"]?.jsonPrimitive?.content == TEMPLATE_SOURCE) {
            regions.map { regionLayer(themed, it.regionId) }
        } else {
            listOf(themed)
        }
    }

    private fun regionLayer(layer: JsonObject, regionId: RegionId): JsonObject {
        val id = layer.getValue("id").jsonPrimitive.content
        return JsonObject(layer + mapOf("id" to JsonPrimitive("$id@$regionId"), "source" to JsonPrimitive(sourceId(regionId))))
    }

    private fun vectorSource(tiles: RegionTiles): JsonObject = buildJsonObject {
        put("type", "vector")
        put("url", "pmtiles://${fileUrl(tiles.tilesPath)}")
    }

    companion object {
        /** The source every layer of the bundled template refers to. */
        const val TEMPLATE_SOURCE = "openmaptiles"

        private const val STYLE_VERSION = 8

        fun sourceId(regionId: RegionId): String = "region:$regionId"
    }
}
