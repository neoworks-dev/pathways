package dev.neoworks.pathways.core.search

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Place
import dev.neoworks.pathways.core.model.distanceMetersTo
import kotlin.math.exp

/** A place found in one region's index, with what the index knows about how well it matched. */
internal data class IndexHit(
    val place: Place,
    /** FTS5's `bm25()`: lower (more negative) is a better text match. */
    val bm25: Double,
    /** The place's `rank` column: higher is more important. Expected to range from 0 to about 100. */
    val importance: Int,
)

/**
 * Orders hits from all regions: the text match counts most, the place's importance and its
 * distance from the user break ties between similar matches. Constants are in bm25 units,
 * where a good name match scores around 5 to 15.
 */
internal object PlaceRanker {
    private const val IMPORTANCE_WEIGHT = 2.0
    private const val IMPORTANCE_HALF_POINT = 30.0
    private const val PROXIMITY_WEIGHT = 3.0
    private const val PROXIMITY_DECAY_METERS = 25_000.0

    /** Higher is better. */
    fun score(hit: IndexHit, near: GeoPoint?): Double {
        val importance = hit.importance.coerceAtLeast(0).let { it / (it + IMPORTANCE_HALF_POINT) }
        val proximity = near?.let { exp(-hit.place.location.distanceMetersTo(it) / PROXIMITY_DECAY_METERS) } ?: 0.0
        return -hit.bm25 + IMPORTANCE_WEIGHT * importance + PROXIMITY_WEIGHT * proximity
    }

    /**
     * The best [limit] places, best first. A place in two overlapping regions appears once,
     * with its best score.
     */
    fun rank(hits: List<IndexHit>, near: GeoPoint?, limit: Int): List<Place> = hits.map { it to score(it, near) }
        .sortedByDescending { (_, score) -> score }
        .distinctBy { (hit, _) -> hit.place.osmId }
        .take(limit)
        .map { (hit, _) -> hit.place }
}
