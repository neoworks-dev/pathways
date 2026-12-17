package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.PlaceCategory

/** Turns located [Candidate]s into [SearchRow]s: resolves each one's locality, merges street segments. */
internal class RowBuilder(private val settlements: SettlementIndex) {
    fun build(candidates: List<Candidate>): List<SearchRow> {
        val rows = ArrayList<SearchRow>(candidates.size)
        val streets = HashMap<StreetKey, Candidate>()
        for (candidate in candidates) {
            if (candidate.isStreet) {
                mergeStreet(streets, candidate)
            } else {
                rows += row(candidate)
            }
        }
        streets.values.mapTo(rows, ::streetRow)
        return rows
    }

    /** Segments of one street share a name; the ones in the same locality are one search result. */
    private fun mergeStreet(streets: MutableMap<StreetKey, Candidate>, candidate: Candidate) {
        val name = checkNotNull(candidate.name)
        val key = StreetKey(name.lowercase(), locality(candidate))
        val known = streets[key]
        if (known == null || rank(candidate) > rank(known)) streets[key] = candidate
    }

    private fun streetRow(candidate: Candidate): SearchRow {
        val classification = checkNotNull(candidate.classification)
        return SearchRow(
            candidate.osmId,
            checkNotNull(candidate.name),
            classification.category,
            candidate.point,
            locality(candidate),
            classification.rank,
        )
    }

    private fun row(candidate: Candidate): SearchRow {
        val classification = candidate.classification
        val locality = locality(candidate)
        if (candidate.name != null && classification != null) {
            val address = if (classification.category in SETTLEMENT_CATEGORIES) null else displayAddress(candidate.address, locality)
            return SearchRow(candidate.osmId, candidate.name, classification.category, candidate.point, address, classification.rank)
        }
        return SearchRow(
            osmId = candidate.osmId,
            name = houseAddressName(candidate.address),
            category = PlaceCategory.Address,
            point = candidate.point,
            address = displayAddress(candidate.address, locality),
            rank = TagClassifier.ADDRESS_RANK,
        )
    }

    private fun locality(candidate: Candidate): String? = candidate.address.city ?: settlements.nearest(candidate.point)?.name

    private fun rank(candidate: Candidate): Int = candidate.classification?.rank ?: 0

    private data class StreetKey(val lowercaseName: String, val locality: String?)

    private companion object {
        val SETTLEMENT_CATEGORIES = setOf(PlaceCategory.City, PlaceCategory.Town, PlaceCategory.Village)
    }
}
