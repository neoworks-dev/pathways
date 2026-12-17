package dev.neoworks.pathways.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.location.LocationProvider
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.distanceMetersTo
import dev.neoworks.pathways.core.search.PlaceSearch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/**
 * Searches while the user types: queries are debounced, so only a pause in typing starts a
 * search, and a newer query cancels an older one still running.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
internal class SearchViewModel(
    private val placeSearch: PlaceSearch,
    private val locationProvider: LocationProvider,
    installedRegions: InstalledRegionRepository,
    debounceMillis: Long = DEBOUNCE_MILLIS,
) : ViewModel() {
    private class Outcome(val query: String, val results: List<SearchResult>)

    private val rawQuery = MutableStateFlow("")

    private val hasSearchIndex = installedRegions.installed.map { regions -> regions.any { PackageFileKind.Search in it.kinds } }

    private val outcome = rawQuery
        .map { it.trim() }
        .debounce { query -> if (query.isEmpty()) 0L else debounceMillis }
        .distinctUntilChanged()
        .mapLatest { query -> Outcome(query, if (query.isEmpty()) emptyList() else search(query)) }
        .onStart { emit(Outcome("", emptyList())) }

    val uiState: StateFlow<SearchUiState> = combine(rawQuery, hasSearchIndex, outcome) { query, hasIndex, outcome ->
        SearchUiState(query = query, status = statusOf(query.trim(), hasIndex, outcome), results = outcome.results)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SearchUiState())

    fun onQueryChange(query: String) {
        rawQuery.value = query
    }

    private suspend fun search(query: String): List<SearchResult> {
        val position = locationProvider.lastKnown()?.point
        return placeSearch.search(query, near = position).map { place ->
            SearchResult(place, distanceMeters = position?.let(place.location::distanceMetersTo))
        }
    }

    private fun statusOf(query: String, hasIndex: Boolean, outcome: Outcome): SearchStatus = when {
        !hasIndex -> SearchStatus.NoRegions
        query.isEmpty() -> SearchStatus.Idle
        outcome.query != query -> SearchStatus.Searching
        outcome.results.isEmpty() -> SearchStatus.NoResults
        else -> SearchStatus.Results
    }

    private companion object {
        const val DEBOUNCE_MILLIS = 250L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
