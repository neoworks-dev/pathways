package dev.neoworks.pathways.core.map.style

import dev.neoworks.pathways.core.model.RegionId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MapStyleBuilderTest {
    private val template = Json.parseToJsonElement(
        """
        {
          "version": 8,
          "name": "Test",
          "metadata": {"license": "x"},
          "layers": [
            {"id": "background", "type": "background", "paint": {"background-color": "#ffffff"}},
            {"id": "water", "type": "fill", "source": "openmaptiles", "source-layer": "water",
             "paint": {"fill-color": "rgb(158,189,255)"}},
            {"id": "road", "type": "line", "source": "openmaptiles", "source-layer": "transportation",
             "paint": {"line-color": {"stops": [[5, "#fff"], [10, "hsl(0, 0%, 50%)"]]}, "line-width": 2}}
          ]
        }
        """.trimIndent(),
    ).jsonObject
    private val builder = MapStyleBuilder(template)
    private val resources = StyleResources(spriteUrl = "file:///a/sprite", glyphsUrl = "file:///a/{fontstack}/{range}.pbf")

    private val bremen = RegionTiles(RegionId("europe/germany/bremen"), "/data/regions/europe/germany/bremen/map.pmtiles")
    private val hamburg = RegionTiles(RegionId("europe/germany/hamburg"), "/data/regions/europe/germany/hamburg/map.pmtiles")

    private fun style(regions: List<RegionTiles>, theme: MapTheme = MapTheme.Light, withResources: Boolean = true): JsonObject =
        Json.parseToJsonElement(builder.build(regions, resources.takeIf { withResources }, theme)).jsonObject

    private fun layerIds(style: JsonObject): List<String> =
        style.getValue("layers").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }

    @Test
    fun withoutRegionsOnlyLayersWithoutASourceRemain() {
        val style = style(emptyList())

        assertEquals(listOf("background"), layerIds(style))
        assertTrue(style.getValue("sources").jsonObject.isEmpty())
    }

    @Test
    fun everyRegionGetsAPmtilesSourceAndACopyOfEachLayer() {
        val style = style(listOf(hamburg, bremen))

        val sources = style.getValue("sources").jsonObject
        assertEquals(setOf("region:europe/germany/bremen", "region:europe/germany/hamburg"), sources.keys)
        assertEquals(
            "pmtiles://file:///data/regions/europe/germany/bremen/map.pmtiles",
            sources.getValue("region:europe/germany/bremen").jsonObject.getValue("url").jsonPrimitive.content,
        )
        assertEquals(
            listOf(
                "background",
                "water@europe/germany/bremen",
                "water@europe/germany/hamburg",
                "road@europe/germany/bremen",
                "road@europe/germany/hamburg",
            ),
            layerIds(style),
        )
    }

    @Test
    fun layerCopiesPointAtTheirOwnRegionSource() {
        val layers = style(listOf(bremen, hamburg)).getValue("layers").jsonArray.map { it.jsonObject }

        val sourcesByLayer = layers.associate { it.getValue("id").jsonPrimitive.content to it["source"]?.jsonPrimitive?.content }
        assertEquals("region:europe/germany/hamburg", sourcesByLayer["road@europe/germany/hamburg"])
        assertNull(sourcesByLayer["background"])
    }

    @Test
    fun layerIdsAreUnique() {
        val ids = layerIds(style(listOf(bremen, hamburg)))

        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun spriteAndGlyphsComeFromTheInstalledResources() {
        val style = style(listOf(bremen))

        assertEquals("file:///a/sprite", style.getValue("sprite").jsonPrimitive.content)
        assertEquals("file:///a/{fontstack}/{range}.pbf", style.getValue("glyphs").jsonPrimitive.content)
    }

    @Test
    fun withoutResourcesTheStyleHasNoSpriteOrGlyphs() {
        val style = style(listOf(bremen), withResources = false)

        assertFalse("sprite" in style)
        assertFalse("glyphs" in style)
    }

    @Test
    fun darkThemeChangesColorsButNotStructure() {
        val light = style(listOf(bremen), MapTheme.Light)
        val dark = style(listOf(bremen), MapTheme.Dark)

        assertEquals(layerIds(light), layerIds(dark))
        val lightBackground = light.getValue("layers").jsonArray[0].jsonObject.getValue("paint").jsonObject.getValue("background-color")
        val darkBackground = dark.getValue("layers").jsonArray[0].jsonObject.getValue("paint").jsonObject.getValue("background-color")
        assertTrue(lightBackground != darkBackground)
        assertEquals("rgba(", darkBackground.jsonPrimitive.content.take(5))
    }

    @Test
    fun darkThemeConvertsColorsInsideZoomStopsAndLeavesNumbersAlone() {
        val dark = style(listOf(bremen), MapTheme.Dark)

        val road = dark.getValue("layers").jsonArray.map {
            it.jsonObject
        }.first { it.getValue("id").jsonPrimitive.content.startsWith("road") }
        val paint = road.getValue("paint").jsonObject
        val stops = paint.getValue("line-color").jsonObject.getValue("stops").jsonArray
        assertEquals("5", stops[0].jsonArray[0].toString())
        assertTrue(stops[0].jsonArray[1].jsonPrimitive.content.startsWith("rgba("))
        assertEquals("2", paint.getValue("line-width").toString())
    }
}
