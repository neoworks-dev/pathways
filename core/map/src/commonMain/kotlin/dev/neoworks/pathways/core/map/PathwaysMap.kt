package dev.neoworks.pathways.core.map

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.ui.Text

/** A pin on the map. */
data class MapMarker(val id: String, val point: GeoPoint, val label: String?)

/**
 * The offline map, drawn from the map tiles of all installed regions.
 *
 * Other modules only use this composable and [PathwaysMapState]; the map
 * engine (MapLibre) stays an implementation detail of this module.
 *
 * TODO(map): replace this placeholder with MapLibre.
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
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text("Map")
    }
}
