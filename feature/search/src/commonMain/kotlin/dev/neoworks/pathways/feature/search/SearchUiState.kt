package dev.neoworks.pathways.feature.search

import androidx.compose.runtime.Immutable
import dev.neoworks.pathways.core.model.Place

/** What the search screen shows below the query field. */
internal enum class SearchStatus {
    /** No installed region has a search index: there is nothing to search. */
    NoRegions,

    /** Waiting for the user to type. */
    Idle,

    /** The query changed and its results are not in yet. */
    Searching,

    Results,

    NoResults,
}

/** A found place with how far it is from the user, when the position is known. */
@Immutable
internal data class SearchResult(val place: Place, val distanceMeters: Double?)

@Immutable
internal data class SearchUiState(
    val query: String = "",
    val status: SearchStatus = SearchStatus.Idle,
    /** The latest results; kept on screen while a newer query is still being searched. */
    val results: List<SearchResult> = emptyList(),
)
