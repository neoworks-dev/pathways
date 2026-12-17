package dev.neoworks.pathways.core.model

import kotlinx.serialization.Serializable

/** A WGS84 coordinate in degrees. */
@Serializable
data class GeoPoint(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude out of range: $latitude" }
        require(longitude in -180.0..180.0) { "longitude out of range: $longitude" }
    }
}

/**
 * A rectangle in WGS84 degrees. In JSON it is the GeoJSON-style array
 * `[west, south, east, north]` (see [BoundingBoxSerializer]).
 */
@Serializable(with = BoundingBoxSerializer::class)
data class BoundingBox(val west: Double, val south: Double, val east: Double, val north: Double) {
    val center: GeoPoint get() = GeoPoint((south + north) / 2, (west + east) / 2)

    operator fun contains(point: GeoPoint): Boolean = point.latitude in south..north && point.longitude in west..east
}

/** A position fix from the device. */
data class Location(
    val point: GeoPoint,
    val accuracyMeters: Float?,
    /** Direction of travel in degrees clockwise from north, if known. */
    val bearingDegrees: Float?,
    val speedMetersPerSecond: Float?,
    val timestampMillis: Long,
)
