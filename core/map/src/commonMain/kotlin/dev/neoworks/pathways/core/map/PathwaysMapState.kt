package dev.neoworks.pathways.core.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint

/** How the camera follows the user. */
enum class FollowMode {
    /** The user moves the map freely. */
    None,

    /** Centered on the user, north up. */
    Position,

    /** Centered on the user, rotated to their heading, tilted: for guidance. */
    Navigation,
}

/**
 * Camera control for [PathwaysMap], created with [rememberPathwaysMapState].
 *
 * TODO(map): back this with the MapLibre camera state.
 */
@Stable
class PathwaysMapState internal constructor() {
    var followMode: FollowMode = FollowMode.None

    /** Moves the camera to [point] at [zoom] (0 = world, ~16 = streets). */
    suspend fun animateTo(point: GeoPoint, zoom: Double? = null) {}

    /** Fits [bounds] on screen. */
    suspend fun animateTo(bounds: BoundingBox) {}
}

@Composable
fun rememberPathwaysMapState(): PathwaysMapState = remember { PathwaysMapState() }
