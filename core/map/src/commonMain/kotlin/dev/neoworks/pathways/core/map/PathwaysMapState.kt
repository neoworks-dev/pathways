package dev.neoworks.pathways.core.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.map.geo.toBoundingBox
import dev.neoworks.pathways.core.map.geo.toPosition
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import org.maplibre.compose.camera.CameraState
import org.maplibre.compose.camera.rememberCameraState
import kotlin.time.Duration.Companion.milliseconds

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
 * Moving the map by hand ends any follow mode, so the map never fights the user.
 */
@Stable
class PathwaysMapState internal constructor(internal val camera: CameraState) {
    /** What the camera does when the user location changes. Set back to [FollowMode.None] when the user pans. */
    var followMode: FollowMode by mutableStateOf(FollowMode.None)

    /** The zoom level now on screen. */
    val zoom: Double get() = camera.position.zoom

    /**
     * Moves the camera to [point] at [zoom] (0 = world, ~16 = streets); keeps the current zoom
     * when [zoom] is null. Ends any follow mode. Suspends until the map is on screen and the move is done.
     */
    suspend fun animateTo(point: GeoPoint, zoom: Double? = null) {
        followMode = FollowMode.None
        camera.animateTo(
            camera.position.copy(target = point.toPosition(), zoom = zoom ?: camera.position.zoom),
            MOVE_DURATION,
        )
    }

    /** Fits [bounds] on screen. Ends any follow mode. */
    suspend fun animateTo(bounds: BoundingBox) {
        followMode = FollowMode.None
        camera.animateTo(boundingBox = bounds.toBoundingBox(), padding = PaddingValues(FIT_PADDING), duration = MOVE_DURATION)
    }

    private companion object {
        val MOVE_DURATION = 800.milliseconds
        val FIT_PADDING = 48.dp
    }
}

/** Creates a [PathwaysMapState] that survives recomposition and configuration changes. */
@Composable
fun rememberPathwaysMapState(): PathwaysMapState {
    val camera = rememberCameraState()
    return remember(camera) { PathwaysMapState(camera) }
}
