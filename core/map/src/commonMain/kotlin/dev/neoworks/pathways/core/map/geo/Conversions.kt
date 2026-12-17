package dev.neoworks.pathways.core.map.geo

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import org.maplibre.compose.location.BearingWithAccuracy
import org.maplibre.compose.location.PositionWithAccuracy
import org.maplibre.spatialk.geojson.Position
import org.maplibre.spatialk.units.Bearing
import org.maplibre.spatialk.units.extensions.degrees
import org.maplibre.spatialk.units.extensions.meters
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import org.maplibre.compose.location.Location as MapLibreLocation
import org.maplibre.spatialk.geojson.BoundingBox as MapLibreBoundingBox

/** The map library's position type; it takes longitude first. */
internal fun GeoPoint.toPosition(): Position = Position(longitude, latitude)

/** A tapped position as an app coordinate; wraps longitudes the map reports beyond ±180 when panned around the globe. */
internal fun Position.toGeoPoint(): GeoPoint {
    val wrapped = ((longitude + 180.0).mod(360.0)) - 180.0
    return GeoPoint(latitude.coerceIn(-90.0, 90.0), wrapped)
}

internal fun BoundingBox.toBoundingBox(): MapLibreBoundingBox = MapLibreBoundingBox(west, south, east, north)

/** The device location in the form [org.maplibre.compose.location.LocationPuck] draws. */
internal fun Location.toMapLibreLocation(nowMillis: Long = Clock.System.now().toEpochMilliseconds()): MapLibreLocation {
    val ageMillis = (nowMillis - timestampMillis).coerceAtLeast(0)
    return MapLibreLocation(
        position = PositionWithAccuracy(point.toPosition(), accuracyMeters?.toDouble()?.meters),
        course = bearingDegrees?.let { BearingWithAccuracy(Bearing.North + it.toDouble().degrees, accuracy = null) },
        timestamp = TimeSource.Monotonic.markNow() - ageMillis.milliseconds,
    )
}
