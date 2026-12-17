package dev.neoworks.pathways.feature.navigation.geo

import dev.neoworks.pathways.core.model.GeoPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** The nearest point of a line segment to some other point, see [GeoMath.project]. */
internal data class SegmentProjection(
    val point: GeoPoint,
    /** Where on the segment [point] is: 0 at its start, 1 at its end. */
    val fraction: Double,
    val distanceMeters: Double,
)

/**
 * Geodesic helpers for guidance, accurate to centimetres over the few hundred metres between a
 * phone and the road it is on. They assume a spherical earth, which is plenty for navigation.
 */
internal object GeoMath {
    private const val EARTH_RADIUS_METERS = 6_371_008.8
    private const val DEGREES_IN_CIRCLE = 360.0
    private const val HALF_CIRCLE = 180.0

    /** Great-circle distance (haversine). */
    fun distanceMeters(from: GeoPoint, to: GeoPoint): Double {
        val fromLatitude = from.latitude.toRadians()
        val toLatitude = to.latitude.toRadians()
        val deltaLatitude = toLatitude - fromLatitude
        val deltaLongitude = (to.longitude - from.longitude).toRadians()
        val a = sin(deltaLatitude / 2) * sin(deltaLatitude / 2) +
            cos(fromLatitude) * cos(toLatitude) * sin(deltaLongitude / 2) * sin(deltaLongitude / 2)
        return 2 * EARTH_RADIUS_METERS * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Initial bearing from [from] to [to] in degrees clockwise from north, 0 until 360. */
    fun bearingDegrees(from: GeoPoint, to: GeoPoint): Double {
        val fromLatitude = from.latitude.toRadians()
        val toLatitude = to.latitude.toRadians()
        val deltaLongitude = (to.longitude - from.longitude).toRadians()
        val y = sin(deltaLongitude) * cos(toLatitude)
        val x = cos(fromLatitude) * sin(toLatitude) - sin(fromLatitude) * cos(toLatitude) * cos(deltaLongitude)
        return normalizeDegrees(atan2(y, x).toDegrees())
    }

    /** The smallest angle between two bearings, 0 until 180. */
    fun angleBetweenDegrees(first: Double, second: Double): Double {
        val difference = normalizeDegrees(first - second)
        return if (difference > HALF_CIRCLE) DEGREES_IN_CIRCLE - difference else difference
    }

    /**
     * The point of the segment [start] to [end] closest to [point]. Works in a flat plane around
     * [point], which is exact enough for segments of up to a few kilometres.
     */
    fun project(point: GeoPoint, start: GeoPoint, end: GeoPoint): SegmentProjection {
        val metersPerDegreeLongitude = METERS_PER_DEGREE * cos(point.latitude.toRadians())
        val startX = (start.longitude - point.longitude) * metersPerDegreeLongitude
        val startY = (start.latitude - point.latitude) * METERS_PER_DEGREE
        val endX = (end.longitude - point.longitude) * metersPerDegreeLongitude
        val endY = (end.latitude - point.latitude) * METERS_PER_DEGREE

        val segmentX = endX - startX
        val segmentY = endY - startY
        val lengthSquared = segmentX * segmentX + segmentY * segmentY
        // The point is the origin of this plane, so its offset from the start is (-startX, -startY).
        val fraction = if (lengthSquared == 0.0) 0.0 else ((-startX * segmentX - startY * segmentY) / lengthSquared).coerceIn(0.0, 1.0)

        val nearestX = startX + fraction * segmentX
        val nearestY = startY + fraction * segmentY
        val nearest = GeoPoint(
            latitude = start.latitude + (end.latitude - start.latitude) * fraction,
            longitude = start.longitude + (end.longitude - start.longitude) * fraction,
        )
        return SegmentProjection(nearest, fraction, hypot(nearestX, nearestY))
    }

    private fun normalizeDegrees(degrees: Double): Double = ((degrees % DEGREES_IN_CIRCLE) + DEGREES_IN_CIRCLE) % DEGREES_IN_CIRCLE

    private fun Double.toRadians(): Double = this / HALF_CIRCLE * PI

    private fun Double.toDegrees(): Double = this / PI * HALF_CIRCLE

    private const val METERS_PER_DEGREE = EARTH_RADIUS_METERS * PI / HALF_CIRCLE
}
