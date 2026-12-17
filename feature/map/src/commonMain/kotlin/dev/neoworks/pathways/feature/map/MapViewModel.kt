package dev.neoworks.pathways.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.location.LocationProvider
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.search.PlaceSearch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State of the home screen: which regions are installed, where the user is, what is selected. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class MapViewModel(
    installedRegions: InstalledRegionRepository,
    private val locationProvider: LocationProvider,
    private val placeSearch: PlaceSearch,
) : ViewModel() {
    private val selected = MutableStateFlow<SelectedPlace?>(null)
    private var lookup: Job? = null

    private val installed: Flow<List<InstalledRegion>> = installedRegions.installed

    private val userLocation: Flow<Location?> = locationProvider.permissionGranted.flatMapLatest { granted ->
        if (granted) locationUpdates() else flowOf(null)
    }

    val uiState: StateFlow<MapUiState> = combine(
        installed,
        locationProvider.permissionGranted,
        userLocation,
        selected,
    ) { regions, granted, location, selected ->
        MapUiState(
            regions = if (regions.isEmpty()) RegionsStatus.None else RegionsStatus.Available,
            installedBounds = regions.map(InstalledRegion::bounds).union(),
            locationPermissionGranted = granted,
            userLocation = location,
            selected = selected,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), MapUiState())

    /** Shows the place at [point], e.g. the result the user picked in search, and looks up its address. */
    fun showPlace(point: GeoPoint, name: String?) = select(SelectedPlace(point, name, address = null, resolving = true))

    /** A long press on the map: select the point and find out what is there. */
    fun onLongPress(point: GeoPoint) = showPlace(point, name = null)

    fun dismissSelection() {
        lookup?.cancel()
        selected.value = null
    }

    private fun select(place: SelectedPlace) {
        lookup?.cancel()
        selected.value = place
        lookup = viewModelScope.launch {
            val found = placeSearch.reverse(place.point)
            selected.update { current -> if (current?.point == place.point) current.resolvedWith(found) else current }
        }
    }

    // A cached position first, so the puck appears before the first new fix.
    private fun locationUpdates(): Flow<Location?> = flow {
        emit(locationProvider.lastKnown())
        emitAll(locationProvider.locations(highAccuracy = false))
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** The smallest box around all boxes; null for none. */
private fun List<BoundingBox>.union(): BoundingBox? {
    if (isEmpty()) return null
    return BoundingBox(
        west = minOf { it.west },
        south = minOf { it.south },
        east = maxOf { it.east },
        north = maxOf { it.north },
    )
}
