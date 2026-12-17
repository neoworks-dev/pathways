package dev.neoworks.pathways.feature.navigation.geo

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint

/**
 * The smallest box around these points, for fitting the map to a route; null for no points. A box
 * narrower than [minimumSpanDegrees] (a route of one point, or a few metres) is widened around its
 * centre, because a map cannot zoom to a point.
 */
internal fun List<GeoPoint>.boundingBox(minimumSpanDegrees: Double = DEFAULT_MINIMUM_SPAN_DEGREES): BoundingBox? {
    if (isEmpty()) return null
    var west = first().longitude
    var east = west
    var south = first().latitude
    var north = south
    for (point in this) {
        west = minOf(west, point.longitude)
        east = maxOf(east, point.longitude)
        south = minOf(south, point.latitude)
        north = maxOf(north, point.latitude)
    }
    val widenLongitude = ((minimumSpanDegrees - (east - west)) / 2).coerceAtLeast(0.0)
    val widenLatitude = ((minimumSpanDegrees - (north - south)) / 2).coerceAtLeast(0.0)
    return BoundingBox(west - widenLongitude, south - widenLatitude, east + widenLongitude, north + widenLatitude)
}

private const val DEFAULT_MINIMUM_SPAN_DEGREES = 0.002
