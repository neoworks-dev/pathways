package dev.neoworks.pathways.core.map

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.spatialk.geojson.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FollowCameraTest {
    private val location =
        Location(GeoPoint(53.07, 8.8), accuracyMeters = 5f, bearingDegrees = 90f, speedMetersPerSecond = 3f, timestampMillis = 0)
    private val camera = CameraPosition(bearing = 123.0, target = Position(0.0, 0.0), tilt = 30.0, zoom = 10.0)

    @Test
    fun notFollowingLeavesTheCameraAlone() {
        assertNull(followPosition(FollowMode.None, location, camera))
    }

    @Test
    fun positionModeCentersNorthUpAndFlat() {
        val target = followPosition(FollowMode.Position, location, camera)

        assertEquals(Position(8.8, 53.07), target?.target)
        assertEquals(0.0, target?.bearing)
        assertEquals(0.0, target?.tilt)
        assertEquals(15.0, target?.zoom)
    }

    @Test
    fun positionModeKeepsAClosererZoom() {
        val target = followPosition(FollowMode.Position, location, camera.copy(zoom = 17.5))

        assertEquals(17.5, target?.zoom)
    }

    @Test
    fun navigationModeRotatesToTheHeadingAndTilts() {
        val target = followPosition(FollowMode.Navigation, location, camera)

        assertEquals(90.0, target?.bearing)
        assertEquals(55.0, target?.tilt)
    }

    @Test
    fun navigationModeKeepsTheBearingWhenThereIsNoHeading() {
        val target = followPosition(FollowMode.Navigation, location.copy(bearingDegrees = null), camera)

        assertEquals(123.0, target?.bearing)
    }
}
