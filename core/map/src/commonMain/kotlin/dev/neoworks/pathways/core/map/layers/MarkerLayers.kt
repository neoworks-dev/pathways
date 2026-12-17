package dev.neoworks.pathways.core.map.layers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.neoworks.pathways.core.map.MapMarker
import dev.neoworks.pathways.core.map.geo.toPosition
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.offset
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.ClickResult
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point

/** Font of the bundled glyphs, see `files/map/glyphs`. */
internal const val LABEL_FONT = "roboto-medium"

private const val ID_PROPERTY = "id"
private const val LABEL_PROPERTY = "label"

/** Draws [markers] as dots with their label underneath; a tap on a dot calls [onMarkerClick]. */
@Composable
@MaplibreComposable
internal fun MarkerLayers(
    markers: List<MapMarker>,
    pinColor: Color,
    outlineColor: Color,
    labelColor: Color,
    labelHaloColor: Color,
    onMarkerClick: (MapMarker) -> Unit,
) {
    val data = remember(markers) { GeoJsonData.Features(markerFeatures(markers)) }
    val source = rememberGeoJsonSource(data)
    CircleLayer(
        id = "markers",
        source = source,
        radius = const(PIN_RADIUS),
        color = const(pinColor),
        strokeColor = const(outlineColor),
        strokeWidth = const(PIN_OUTLINE),
        onClick = { clicked ->
            val id = clicked.firstOrNull()?.properties?.get(ID_PROPERTY)?.jsonPrimitive?.contentOrNull
            val marker = markers.firstOrNull { it.id == id }
            if (marker == null) {
                ClickResult.Pass
            } else {
                onMarkerClick(marker)
                ClickResult.Consume
            }
        },
    )
    SymbolLayer(
        id = "marker-labels",
        source = source,
        textField = feature[LABEL_PROPERTY].asString().cast(),
        textFont = const(listOf(LABEL_FONT)),
        textSize = const(13.sp),
        textColor = const(labelColor),
        textHaloColor = const(labelHaloColor),
        textHaloWidth = const(1.5.dp),
        textAnchor = const(SymbolAnchor.Top),
        textOffset = offset(0.sp, 1.2.sp),
    )
}

private fun markerFeatures(markers: List<MapMarker>): FeatureCollection<Point, JsonObject?> = FeatureCollection(
    markers.map { marker ->
        val properties = buildJsonObject {
            put(ID_PROPERTY, marker.id)
            put(LABEL_PROPERTY, marker.label.orEmpty())
        }
        Feature<Point, JsonObject?>(Point(marker.point.toPosition()), properties)
    },
)

private val PIN_RADIUS = 8.dp
private val PIN_OUTLINE = 3.dp
