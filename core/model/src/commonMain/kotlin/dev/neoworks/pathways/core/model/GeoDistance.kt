package dev.neoworks.pathways.core.model

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_METERS = 6_371_008.8

/** The great-circle distance to [other] in meters (haversine formula, spherical Earth). */
fun GeoPoint.distanceMetersTo(other: GeoPoint): Double {
    val latitudeDelta = (other.latitude - latitude).toRadians()
    val longitudeDelta = (other.longitude - longitude).toRadians()
    val a = sin(latitudeDelta / 2).pow(2) +
        cos(latitude.toRadians()) * cos(other.latitude.toRadians()) * sin(longitudeDelta / 2).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

private fun Double.toRadians(): Double = this * (kotlin.math.PI / 180.0)
