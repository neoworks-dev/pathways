package dev.neoworks.pathways.core.search

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.SQLiteStatement
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Place
import dev.neoworks.pathways.core.model.PlaceCategory
import dev.neoworks.pathways.core.model.RegionId
import kotlin.math.cos

/**
 * One region's open `search.sqlite` (schema in docs/REGION_PACKAGES.md). Not thread-safe:
 * [SearchIndexes] lets one caller at a time in.
 *
 * A damaged database makes a query return nothing instead of failing the search of the
 * other regions.
 */
internal class RegionIndex(val regionId: RegionId, private val connection: SQLiteConnection) {
    /** Up to [limit] places matching the FTS5 expression [match], best text match first. */
    fun search(match: String, limit: Int): List<IndexHit> = query(SEARCH_SQL) { statement ->
        statement.bindText(1, match)
        statement.bindLong(2, limit.toLong())
    }

    /** Up to [limit] places in a box around [point] whose half sides are [radiusMeters], closest first. */
    fun around(point: GeoPoint, radiusMeters: Double, limit: Int): List<IndexHit> {
        val latitudeDelta = radiusMeters / METERS_PER_DEGREE
        // Meridians converge towards the poles; the floor keeps the box finite there.
        val longitudeScale = cos(point.latitude * DEGREES_TO_RADIANS).coerceAtLeast(MIN_LONGITUDE_SCALE)
        val longitudeDelta = latitudeDelta / longitudeScale
        return query(AROUND_SQL) { statement ->
            statement.bindDouble(1, point.latitude - latitudeDelta)
            statement.bindDouble(2, point.latitude + latitudeDelta)
            statement.bindDouble(3, point.longitude - longitudeDelta)
            statement.bindDouble(4, point.longitude + longitudeDelta)
            statement.bindDouble(5, point.latitude)
            statement.bindDouble(6, point.longitude)
            statement.bindDouble(7, longitudeScale)
            statement.bindLong(8, limit.toLong())
        }
    }

    fun close() = connection.close()

    private fun query(sql: String, bind: (SQLiteStatement) -> Unit): List<IndexHit> = try {
        connection.prepare(sql).use { statement ->
            bind(statement)
            buildList {
                while (statement.step()) add(statement.toHit())
            }
        }
    } catch (_: SQLiteException) {
        emptyList()
    }

    private fun SQLiteStatement.toHit(): IndexHit {
        val place = Place(
            osmId = getText(0),
            name = getText(1),
            category = categoryOf(getText(2)),
            location = GeoPoint(getDouble(3), getDouble(4)),
            address = if (isNull(5)) null else getText(5),
            regionId = regionId,
        )
        return IndexHit(place, bm25 = getDouble(7), importance = getLong(6).toInt())
    }

    private fun categoryOf(name: String): PlaceCategory = PlaceCategory.entries.firstOrNull { it.name == name } ?: PlaceCategory.Other

    private companion object {
        const val METERS_PER_DEGREE = 111_320.0
        const val DEGREES_TO_RADIANS = kotlin.math.PI / 180.0
        const val MIN_LONGITUDE_SCALE = 0.01

        // Name matches count ten times as much as address matches.
        const val SEARCH_SQL = """
            SELECT p.osm_id, p.name, p.category, p.lat, p.lon, p.address, p.rank, bm25(place_fts, 10.0, 1.0)
            FROM place_fts JOIN place p ON p.id = place_fts.rowid
            WHERE place_fts MATCH ?1
            ORDER BY bm25(place_fts, 10.0, 1.0)
            LIMIT ?2
        """

        // Squared distance in degrees, longitude scaled to match latitude: only used to pick the closest rows
        // so that LIMIT keeps the right ones; the caller measures real distances.
        const val AROUND_SQL = """
            SELECT osm_id, name, category, lat, lon, address, rank, 0.0
            FROM place
            WHERE lat BETWEEN ?1 AND ?2 AND lon BETWEEN ?3 AND ?4
            ORDER BY (lat - ?5) * (lat - ?5) + ((lon - ?6) * ?7) * ((lon - ?6) * ?7)
            LIMIT ?8
        """
    }
}
