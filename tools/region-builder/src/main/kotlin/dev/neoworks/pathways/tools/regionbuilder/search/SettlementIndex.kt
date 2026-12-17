package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.GeoPoint
import kotlin.math.cos
import kotlin.math.floor

/** A city, town or village, used as the "locality" shown after a street name. */
internal data class Settlement(val name: String, val point: GeoPoint)

/** Finds the nearest [Settlement] to a point, using a grid so lookups stay fast with thousands of settlements. */
internal class SettlementIndex(settlements: List<Settlement>) {
    private val cells: Map<Cell, List<Settlement>> = settlements.groupBy { cellOf(it.point) }

    /** The closest settlement within [maxDistanceMeters], or null in the middle of nowhere. */
    fun nearest(point: GeoPoint, maxDistanceMeters: Double = DEFAULT_MAX_DISTANCE_METERS): Settlement? {
        val center = cellOf(point)
        val searchRadius = (maxDistanceMeters / CELL_METERS).toInt() + 1
        var best: Settlement? = null
        var bestDistance = maxDistanceMeters
        for (dLat in -searchRadius..searchRadius) {
            for (dLon in -searchRadius..searchRadius) {
                for (candidate in cells[Cell(center.row + dLat, center.column + dLon)].orEmpty()) {
                    val distance = distanceMeters(point, candidate.point)
                    if (distance < bestDistance) {
                        best = candidate
                        bestDistance = distance
                    }
                }
            }
        }
        return best
    }

    private data class Cell(val row: Int, val column: Int)

    private fun cellOf(point: GeoPoint) = Cell(floor(point.latitude / CELL_DEGREES).toInt(), floor(point.longitude / CELL_DEGREES).toInt())

    private fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        val dLat = (a.latitude - b.latitude) * METERS_PER_DEGREE
        val dLon = (a.longitude - b.longitude) * METERS_PER_DEGREE * cos(Math.toRadians((a.latitude + b.latitude) / 2))
        return Math.hypot(dLat, dLon)
    }

    private companion object {
        const val CELL_DEGREES = 0.05
        const val METERS_PER_DEGREE = 111_320.0
        const val CELL_METERS = CELL_DEGREES * METERS_PER_DEGREE
        const val DEFAULT_MAX_DISTANCE_METERS = 25_000.0
    }
}
