package dev.neoworks.pathways.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.map.MapMarker
import dev.neoworks.pathways.core.map.PathwaysMap
import dev.neoworks.pathways.core.map.PathwaysMapState
import dev.neoworks.pathways.core.model.GeoPoint

// The map draws its attribution along the bottom edge: keep the overlays above it.
private val AttributionClearance = 28.dp

/**
 * The home screen without logic: the map with a search bar on top and, at the bottom, the
 * my-location button and either the empty-state card or the card of the selected place.
 */
@Composable
internal fun MapContent(
    state: MapUiState,
    mapState: PathwaysMapState,
    onOpenSearch: () -> Unit,
    onOpenRegions: () -> Unit,
    onMyLocationClick: () -> Unit,
    onLongPress: (GeoPoint) -> Unit,
    onMapClick: () -> Unit,
    onRoute: (SelectedPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    val markers = remember(state.selected) { listOfNotNull(state.selected?.toMarker()) }
    Box(modifier.fillMaxSize()) {
        PathwaysMap(
            state = mapState,
            modifier = Modifier.fillMaxSize(),
            markers = markers,
            userLocation = state.userLocation,
            onLongPress = onLongPress,
            onMapClick = { onMapClick() },
        )
        MapTopBar(onOpenSearch, onOpenRegions, Modifier.statusBarsPadding().padding(12.dp))
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp + AttributionClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MyLocationButton(mapState.followMode, onMyLocationClick, Modifier.align(Alignment.End))
            BottomCard(state, onOpenRegions, onRoute, onClose = onMapClick)
        }
    }
}

@Composable
private fun BottomCard(state: MapUiState, onOpenRegions: () -> Unit, onRoute: (SelectedPlace) -> Unit, onClose: () -> Unit) {
    val selected = state.selected
    when {
        selected != null -> PlaceCard(selected, onRoute = { onRoute(selected) }, onClose = onClose, modifier = Modifier.fillMaxWidth())
        state.regions == RegionsStatus.None -> EmptyRegionsCard(onOpenRegions, Modifier.fillMaxWidth())
    }
}

private fun SelectedPlace.toMarker() = MapMarker(id = SELECTED_MARKER_ID, point = point, label = name)

private const val SELECTED_MARKER_ID = "selected"
