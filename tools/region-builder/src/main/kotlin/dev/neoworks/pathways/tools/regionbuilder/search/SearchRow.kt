package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.PlaceCategory

/** One row of the `place` table in `search.sqlite`. */
internal data class SearchRow(
    /** `n123`, `w45` or `r6`. */
    val osmId: String,
    val name: String,
    val category: PlaceCategory,
    val point: GeoPoint,
    /** Display string such as `Obernstraße 12, Bremen`. */
    val address: String?,
    val rank: Int,
)
