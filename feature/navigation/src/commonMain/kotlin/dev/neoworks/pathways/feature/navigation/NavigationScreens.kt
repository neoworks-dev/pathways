package dev.neoworks.pathways.feature.navigation

import androidx.compose.runtime.Composable
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.ui.Button
import dev.neoworks.ui.Text

// TODO(navigation): travel mode, route preview on the map, distance/time, start button.
@Composable
internal fun RoutePlannerScreen(destination: GeoPoint, destinationName: String?, onBack: () -> Unit, onStartGuidance: () -> Unit) {
    Button(onClick = onBack) { Text("Route planner — back") }
}

// TODO(navigation): next maneuver banner, remaining distance/time, rerouting, arrival.
@Composable
internal fun GuidanceScreen(onExit: () -> Unit) {
    Button(onClick = onExit) { Text("Guidance — exit") }
}
