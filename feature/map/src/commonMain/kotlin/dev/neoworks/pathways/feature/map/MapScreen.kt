package dev.neoworks.pathways.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.map.PathwaysMap
import dev.neoworks.pathways.core.map.rememberPathwaysMapState
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.ui.Button
import dev.neoworks.ui.Text

// TODO(map): search bar, my-location button, place card with "Route" for the focused or long-pressed point.
@Composable
internal fun MapScreen(
    focus: GeoPoint?,
    focusName: String?,
    onOpenRegions: () -> Unit,
    onOpenSearch: () -> Unit,
    onPlanRoute: (destination: GeoPoint, name: String?) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        PathwaysMap(state = rememberPathwaysMapState(), modifier = Modifier.fillMaxSize())
        Column(Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
            Button(onClick = onOpenSearch) { Text("Search") }
            Button(onClick = onOpenRegions) { Text("Regions") }
        }
    }
}
