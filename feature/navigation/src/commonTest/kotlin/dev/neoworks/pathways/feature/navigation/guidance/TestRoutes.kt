package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.core.model.RouteInstruction
import dev.neoworks.pathways.core.model.TravelMode
import kotlin.math.cos

private const val METERS_PER_DEGREE_LATITUDE = 111_195.0
private val origin = GeoPoint(53.0, 8.8)

/** A point [north] and [east] metres from a fixed origin near Bremen. Close enough to flat for test routes. */
internal fun pointAt(north: Double, east: Double): GeoPoint = GeoPoint(
    origin.latitude + north / METERS_PER_DEGREE_LATITUDE,
    origin.longitude + east / (METERS_PER_DEGREE_LATITUDE * cos(origin.latitude * kotlin.math.PI / 180)),
)

internal fun fix(point: GeoPoint, speed: Float? = 14f, accuracy: Float? = 5f, bearing: Float? = null, timestampMillis: Long = 0) =
    Location(point, accuracy, bearing, speed, timestampMillis)

/**
 * A route that goes 1000 m north on "Nordstraße", turns right and goes 500 m east on "Oststraße" to the
 * destination. Points every 100 m; the turn is at point 10, the destination at point 15.
 */
internal fun lShapedRoute(mode: TravelMode = TravelMode.Car): Route {
    val points = (0..10).map { pointAt(north = it * 100.0, east = 0.0) } + (1..5).map { pointAt(north = 1000.0, east = it * 100.0) }
    return Route(
        points = points,
        distanceMeters = 1500.0,
        durationSeconds = 108.0,
        instructions = listOf(
            RouteInstruction(Maneuver.Depart, "Nordstraße", 1000.0, 72.0, pointIndex = 0),
            RouteInstruction(Maneuver.Right, "Oststraße", 500.0, 36.0, pointIndex = 10),
            RouteInstruction(Maneuver.Arrive, null, 0.0, 0.0, pointIndex = 15),
        ),
        mode = mode,
    )
}

/** Positions along [route]'s straight pieces every [stepMeters], starting at [startMeters]. */
internal fun walkAlong(route: Route, stepMeters: Double, startMeters: Double = 0.0): List<GeoPoint> {
    val geometry = RouteGeometry(route)
    val positions = mutableListOf<GeoPoint>()
    var distance = startMeters
    while (distance <= geometry.totalMeters) {
        positions += pointAlong(geometry, distance)
        distance += stepMeters
    }
    positions += route.points.last()
    return positions
}

internal fun pointAlong(geometry: RouteGeometry, meters: Double): GeoPoint {
    val segment = (0 until geometry.segmentCount).lastOrNull { geometry.metersTo(it) <= meters } ?: 0
    val length = geometry.metersTo(segment + 1) - geometry.metersTo(segment)
    val fraction = ((meters - geometry.metersTo(segment)) / length).coerceIn(0.0, 1.0)
    val from = geometry.points[segment]
    val to = geometry.points[segment + 1]
    return GeoPoint(from.latitude + (to.latitude - from.latitude) * fraction, from.longitude + (to.longitude - from.longitude) * fraction)
}
