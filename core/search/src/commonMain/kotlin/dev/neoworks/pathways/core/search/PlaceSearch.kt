package dev.neoworks.pathways.core.search

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Place

/** Offline search over the search indexes of all installed regions. */
interface PlaceSearch {
    /** Places matching [query], closest to [near] first among equally good matches. */
    suspend fun search(query: String, near: GeoPoint?, limit: Int = 30): List<Place>

    /** The nearest named place or address to [point], for long-press on the map. */
    suspend fun reverse(point: GeoPoint): Place?
}
