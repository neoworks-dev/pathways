package dev.neoworks.pathways.core.search

import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Place
import dev.neoworks.pathways.core.model.distanceMetersTo
import kotlinx.coroutines.withContext

/** [PlaceSearch] over the `search.sqlite` of every installed region. */
internal class SqlitePlaceSearch(private val indexes: SearchIndexes, private val dispatchers: AppDispatchers) : PlaceSearch {
    override suspend fun search(query: String, near: GeoPoint?, limit: Int): List<Place> {
        val match = ftsQuery(query) ?: return emptyList()
        // Ask each region for more than [limit]: the best places overall may all be in one region,
        // and the ranking below also weighs importance and distance, which the text match doesn't.
        val perRegion = maxOf(limit * CANDIDATE_FACTOR, MIN_CANDIDATES)
        val hits = withContext(dispatchers.io) {
            indexes.use { all -> all.flatMap { it.search(match, perRegion) } }
        }
        return PlaceRanker.rank(hits, near, limit)
    }

    override suspend fun reverse(point: GeoPoint): Place? {
        for (radiusMeters in REVERSE_RADII_METERS) {
            val hits = withContext(dispatchers.io) {
                indexes.use { all -> all.flatMap { it.around(point, radiusMeters, REVERSE_CANDIDATES) } }
            }
            val nearest = hits
                .map { it.place to it.place.location.distanceMetersTo(point) }
                .filter { (_, distance) -> distance <= radiusMeters }
                .minByOrNull { (_, distance) -> distance }
            if (nearest != null) return nearest.first
        }
        return null
    }

    private companion object {
        const val CANDIDATE_FACTOR = 4
        const val MIN_CANDIDATES = 50

        // Widened step by step so that a precise long-press finds the building, not a bigger neighbour.
        val REVERSE_RADII_METERS = listOf(30.0, 100.0, 300.0)
        const val REVERSE_CANDIDATES = 20
    }
}
