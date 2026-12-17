package dev.neoworks.pathways.core.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.map.geo.toGeoPoint
import dev.neoworks.pathways.core.map.geo.toMapLibreLocation
import dev.neoworks.pathways.core.map.layers.MarkerLayers
import dev.neoworks.pathways.core.map.layers.RouteLayers
import dev.neoworks.pathways.core.map.style.MapStyleProvider
import dev.neoworks.pathways.core.map.style.MapTheme
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.ui.NeoTheme
import org.koin.compose.koinInject
import org.maplibre.compose.location.LocationPuck
import org.maplibre.compose.map.MapOptions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.OrnamentOptions
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.ClickResult

/** A pin on the map. */
data class MapMarker(val id: String, val point: GeoPoint, val label: String?)

/**
 * The offline map, drawn from the map tiles of all installed regions.
 *
 * Other modules only use this composable and [PathwaysMapState]; the map
 * engine (MapLibre) stays an implementation detail of this module. Without installed
 * regions it draws an empty background.
 *
 * @param route The planned route, drawn as a line.
 * @param userLocation The device position, drawn as a dot with a heading arrow.
 * @param onLongPress Called with the pressed position.
 * @param onMapClick Called when the map itself is tapped, not a marker.
 * @param contentPadding Keeps the map's attribution clear of what the caller draws over the map.
 */
@Composable
fun PathwaysMap(
    state: PathwaysMapState,
    modifier: Modifier = Modifier,
    route: Route? = null,
    markers: List<MapMarker> = emptyList(),
    userLocation: Location? = null,
    onLongPress: (GeoPoint) -> Unit = {},
    onMarkerClick: (MapMarker) -> Unit = {},
    onMapClick: (GeoPoint) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = NeoTheme.colors
    val baseStyle = rememberBaseStyle(darkTheme = colors.canvas.luminance() < 0.5f)

    Box(modifier) {
        MaplibreMap(
            baseStyle = baseStyle,
            cameraState = state.camera,
            options = MapOptions(ornamentOptions = OrnamentOptions.AllDisabled),
            onMapClick = { position, _ ->
                onMapClick(position.toGeoPoint())
                ClickResult.Pass
            },
            onMapLongClick = { position, _ ->
                onLongPress(position.toGeoPoint())
                ClickResult.Consume
            },
        ) {
            RouteLayers(route, lineColor = colors.lake)
            MarkerLayers(
                markers = markers,
                pinColor = colors.rock,
                outlineColor = colors.surface,
                labelColor = colors.text,
                labelHaloColor = colors.surface,
                onMarkerClick = onMarkerClick,
            )
            LocationPuck(
                idPrefix = "user-location",
                location = remember(userLocation) { userLocation?.toMapLibreLocation() },
                cameraState = state.camera,
            )
        }
        FollowCameraEffect(state, userLocation)
        MapAttribution(
            Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(contentPadding)
                .padding(4.dp),
        )
    }
}

/** The MapLibre style for the installed regions; an empty one until the first is built. */
@Composable
private fun rememberBaseStyle(darkTheme: Boolean): BaseStyle {
    val provider = koinInject<MapStyleProvider>()
    val theme = if (darkTheme) MapTheme.Dark else MapTheme.Light
    val json by remember(provider, theme) { provider.styles(theme) }.collectAsState(initial = null)
    return json?.let(BaseStyle::Json) ?: BaseStyle.Empty
}
