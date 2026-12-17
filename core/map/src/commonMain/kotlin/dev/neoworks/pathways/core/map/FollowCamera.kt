package dev.neoworks.pathways.core.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.map.geo.toPosition
import dev.neoworks.pathways.core.model.Location
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.camera.CameraPosition
import kotlin.time.Duration.Companion.milliseconds

private const val POSITION_MIN_ZOOM = 15.0
private const val NAVIGATION_ZOOM = 17.0
private const val NAVIGATION_TILT = 55.0

// Pushes the user towards the bottom of the screen so the road ahead is visible.
private val NAVIGATION_PADDING = PaddingValues(top = 260.dp)

private val FOLLOW_MOVE = 900.milliseconds

/** Where the camera goes for [mode] given the user's [location]; null for [FollowMode.None]. */
internal fun followPosition(mode: FollowMode, location: Location, current: CameraPosition): CameraPosition? = when (mode) {
    FollowMode.None -> null
    FollowMode.Position -> current.copy(
        target = location.point.toPosition(),
        bearing = 0.0,
        tilt = 0.0,
        zoom = maxOf(current.zoom, POSITION_MIN_ZOOM),
        padding = PaddingValues(0.dp),
    )
    FollowMode.Navigation -> current.copy(
        target = location.point.toPosition(),
        bearing = location.bearingDegrees?.toDouble() ?: current.bearing,
        tilt = NAVIGATION_TILT,
        zoom = maxOf(current.zoom, NAVIGATION_ZOOM),
        padding = NAVIGATION_PADDING,
    )
}

/**
 * Keeps the camera on [userLocation] while [PathwaysMapState.followMode] asks for it, and
 * ends following when the user moves the map by hand.
 */
@Composable
internal fun FollowCameraEffect(state: PathwaysMapState, userLocation: Location?) {
    LaunchedEffect(state) {
        snapshotFlow { state.camera.isCameraMoving && state.camera.moveReason == CameraMoveReason.GESTURE }
            .collect { gesture -> if (gesture) state.followMode = FollowMode.None }
    }
    LaunchedEffect(state.followMode, userLocation) {
        val location = userLocation ?: return@LaunchedEffect
        val target = followPosition(state.followMode, location, state.camera.position) ?: return@LaunchedEffect
        state.camera.animateTo(target, FOLLOW_MOVE)
    }
}
