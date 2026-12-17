package dev.neoworks.pathways.core.map.layers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.map.geo.toPosition
import dev.neoworks.pathways.core.model.Route
import kotlinx.serialization.json.JsonObject
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString

/** The planned [route] as a casing and a line on top of the map; nothing when it is null or has fewer than two points. */
@Composable
@MaplibreComposable
internal fun RouteLayers(route: Route?, lineColor: Color) {
    val data = remember(route) { GeoJsonData.Features(routeFeatures(route)) }
    val source = rememberGeoJsonSource(data)
    LineLayer(
        id = "route-casing",
        source = source,
        color = const(Color.White),
        width = const(CASING_WIDTH),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )
    LineLayer(
        id = "route-line",
        source = source,
        color = const(lineColor),
        width = const(LINE_WIDTH),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )
}

private fun routeFeatures(route: Route?): FeatureCollection<LineString, JsonObject?> {
    val points = route?.points.orEmpty()
    if (points.size < 2) return FeatureCollection()
    val line = LineString(points.map { it.toPosition() })
    return FeatureCollection(listOf(Feature<LineString, JsonObject?>(line, null)))
}

private val CASING_WIDTH = 9.dp
private val LINE_WIDTH = 6.dp
