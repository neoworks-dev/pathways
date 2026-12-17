package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.feature.navigation.geo.GeoMath

/** A [Route]'s line with the distance from the start precomputed at every point. */
internal class RouteGeometry(val route: Route) {
    val points: List<GeoPoint> = route.points

    /** Metres along the line from its start to each point; the first is 0. */
    val cumulativeMeters: DoubleArray = DoubleArray(points.size).also { cumulative ->
        for (index in 1 until points.size) {
            cumulative[index] = cumulative[index - 1] + GeoMath.distanceMeters(points[index - 1], points[index])
        }
    }

    /** Length of the line itself (which can differ a little from [Route.distanceMeters]). */
    val totalMeters: Double get() = cumulativeMeters.lastOrNull() ?: 0.0

    /** The line is made of this many straight pieces between consecutive points. */
    val segmentCount: Int get() = (points.size - 1).coerceAtLeast(0)

    fun bearingOfSegment(segment: Int): Double = GeoMath.bearingDegrees(points[segment], points[segment + 1])

    /** Metres from the line's start to the point at [pointIndex]. */
    fun metersTo(pointIndex: Int): Double = cumulativeMeters[pointIndex.coerceIn(0, points.lastIndex)]
}
