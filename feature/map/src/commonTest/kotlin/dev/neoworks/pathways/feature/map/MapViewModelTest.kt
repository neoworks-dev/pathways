package dev.neoworks.pathways.feature.map

import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.location.LocationProvider
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.Place
import dev.neoworks.pathways.core.model.PlaceCategory
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.core.search.PlaceSearch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {
    private val regions = FakeRegions()
    private val location = FakeLocation()
    private val search = FakeSearch()

    private val bremenCenter = GeoPoint(53.0758, 8.8072)
    private val bremenBounds = BoundingBox(8.48, 53.01, 8.99, 53.61)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): MapViewModel {
        val viewModel = MapViewModel(regions, location, search)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun withoutInstalledRegionsTheMapOffersADownload() = runTest {
        val state = viewModel().uiState.value

        assertEquals(RegionsStatus.None, state.regions)
        assertNull(state.installedBounds)
    }

    @Test
    fun withRegionsTheMapShowsThemAndKnowsTheirBounds() = runTest {
        regions.state.value =
            listOf(region("europe/germany/bremen", bremenBounds), region("europe/germany/hamburg", BoundingBox(9.7, 53.4, 10.3, 53.8)))

        val state = viewModel().uiState.value

        assertEquals(RegionsStatus.Available, state.regions)
        assertEquals(BoundingBox(8.48, 53.01, 10.3, 53.8), state.installedBounds)
    }

    @Test
    fun noUserLocationWithoutPermission() = runTest {
        location.lastKnown = Location(bremenCenter, 5f, null, null, 0)

        val state = viewModel().uiState.value

        assertEquals(false, state.locationPermissionGranted)
        assertNull(state.userLocation)
    }

    @Test
    fun withPermissionTheCachedPositionComesFirstThenLiveFixes() = runTest {
        val cached = Location(bremenCenter, 50f, null, null, 0)
        val live = Location(GeoPoint(53.08, 8.81), 5f, 90f, 3f, 1)
        location.lastKnown = cached
        location.granted.value = true
        val viewModel = viewModel()
        assertEquals(cached, viewModel.uiState.value.userLocation)

        location.fixes.emit(live)
        runCurrent()

        assertEquals(live, viewModel.uiState.value.userLocation)
    }

    @Test
    fun grantingPermissionLaterStartsTheLocationUpdates() = runTest {
        val viewModel = viewModel()
        location.lastKnown = Location(bremenCenter, 5f, null, null, 0)

        location.granted.value = true
        runCurrent()

        assertEquals(bremenCenter, viewModel.uiState.value.userLocation?.point)
    }

    @Test
    fun longPressSelectsThePointThenFillsInWhatIsThere() = runTest {
        val pressed = GeoPoint(53.0770, 8.8060)
        val gate = CompletableDeferred<Place?>()
        search.reverseResult = gate
        val viewModel = viewModel()

        viewModel.onLongPress(pressed)
        runCurrent()
        assertEquals(SelectedPlace(pressed, name = null, address = null, resolving = true), viewModel.uiState.value.selected)

        gate.complete(place("n4", "Obernstraße", pressed, address = "Bremen"))
        runCurrent()
        assertEquals(SelectedPlace(pressed, "Obernstraße", "Bremen", resolving = false), viewModel.uiState.value.selected)
    }

    @Test
    fun longPressOnEmptyGroundKeepsABarePoint() = runTest {
        search.reverseResult = found(null)
        val viewModel = viewModel()

        viewModel.onLongPress(bremenCenter)
        runCurrent()

        assertEquals(SelectedPlace(bremenCenter, null, null, resolving = false), viewModel.uiState.value.selected)
    }

    @Test
    fun aPlaceFromSearchKeepsItsNameAndTakesTheAddressOfTheSamePlace() = runTest {
        search.reverseResult = found(place("n3", "café brehm", bremenCenter, address = "Obernstraße 12, Bremen"))
        val viewModel = viewModel()

        viewModel.showPlace(bremenCenter, "Café Brehm")
        runCurrent()

        assertEquals(
            SelectedPlace(bremenCenter, "Café Brehm", "Obernstraße 12, Bremen", resolving = false),
            viewModel.uiState.value.selected,
        )
    }

    @Test
    fun aDifferentPlaceNearbyDoesNotLendItsAddress() = runTest {
        search.reverseResult = found(place("n9", "Bakery", bremenCenter, address = "Somewhere 1"))
        val viewModel = viewModel()

        viewModel.showPlace(bremenCenter, "Café Brehm")
        runCurrent()

        assertEquals(SelectedPlace(bremenCenter, "Café Brehm", null, resolving = false), viewModel.uiState.value.selected)
    }

    @Test
    fun aNewLongPressReplacesTheLookupOfTheOldOne() = runTest {
        val first = CompletableDeferred<Place?>()
        search.reverseResult = first
        val viewModel = viewModel()
        viewModel.onLongPress(GeoPoint(53.0, 8.0))
        runCurrent()

        search.reverseResult = found(null)
        viewModel.onLongPress(GeoPoint(54.0, 9.0))
        runCurrent()
        first.complete(place("n1", "Old", GeoPoint(53.0, 8.0), address = null))
        runCurrent()

        assertEquals(SelectedPlace(GeoPoint(54.0, 9.0), null, null, resolving = false), viewModel.uiState.value.selected)
    }

    @Test
    fun dismissingClearsTheSelection() = runTest {
        search.reverseResult = found(null)
        val viewModel = viewModel()
        viewModel.onLongPress(bremenCenter)
        runCurrent()

        viewModel.dismissSelection()
        runCurrent()

        assertNull(viewModel.uiState.value.selected)
    }

    private fun region(id: String, bounds: BoundingBox) = InstalledRegion(
        id = RegionId(id),
        name = id,
        bounds = bounds,
        version = LocalDate(2026, 12, 1),
        sizeBytes = 1,
        directory = "/regions/$id",
        kinds = setOf(PackageFileKind.Map, PackageFileKind.Search),
    )

    private fun place(osmId: String, name: String, at: GeoPoint, address: String?) =
        Place(osmId, name, PlaceCategory.Other, at, address, RegionId("europe/germany/bremen"))
}

// `CompletableDeferred(null)` would pick the overload taking a parent job and never complete.
private fun found(place: Place?) = CompletableDeferred<Place?>().apply { complete(place) }

private class FakeRegions : InstalledRegionRepository {
    val state = MutableStateFlow<List<InstalledRegion>>(emptyList())
    override val installed: Flow<List<InstalledRegion>> = state

    override suspend fun delete(id: RegionId) = Unit
}

private class FakeLocation : LocationProvider {
    val granted = MutableStateFlow(false)
    val fixes = MutableSharedFlow<Location>()
    var lastKnown: Location? = null

    override val permissionGranted: StateFlow<Boolean> = granted

    override fun refreshPermission() = Unit

    override fun locations(highAccuracy: Boolean): Flow<Location> = fixes

    override suspend fun lastKnown(): Location? = lastKnown
}

private class FakeSearch : PlaceSearch {
    var reverseResult: CompletableDeferred<Place?> = found(null)

    override suspend fun search(query: String, near: GeoPoint?, limit: Int): List<Place> = emptyList()

    override suspend fun reverse(point: GeoPoint): Place? = reverseResult.await()
}
