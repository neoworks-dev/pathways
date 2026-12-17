package dev.neoworks.pathways.feature.search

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val bremen = GeoPoint(53.0758, 8.8072)
    private val search = FakePlaceSearch()
    private val location = FakeLocation()
    private val regions = FakeRegions(listOf(region(PackageFileKind.Search)))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): SearchViewModel {
        val viewModel = SearchViewModel(search, location, regions)
        // The state only runs while somebody collects it, like the screen does.
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun startsIdleWhenARegionHasASearchIndex() = runTest {
        val viewModel = viewModel()

        assertEquals(SearchStatus.Idle, viewModel.uiState.value.status)
    }

    @Test
    fun withoutAnySearchIndexThereIsNothingToSearch() = runTest {
        regions.state.value = listOf(region(PackageFileKind.Map))
        val viewModel = viewModel()

        assertEquals(SearchStatus.NoRegions, viewModel.uiState.value.status)
    }

    @Test
    fun searchStartsOnlyAfterTheUserPauses() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("b")
        advanceTimeBy(100)
        viewModel.onQueryChange("br")
        advanceTimeBy(100)
        viewModel.onQueryChange("bre")
        runCurrent()
        assertEquals(SearchStatus.Searching, viewModel.uiState.value.status)
        assertEquals(emptyList(), search.queries)

        advanceTimeBy(300)
        runCurrent()
        assertEquals(listOf("bre"), search.queries)
    }

    @Test
    fun showsResultsWithDistanceFromTheLastKnownLocation() = runTest {
        search.results = listOf(place("n1", "Bremen", bremen), place("n2", "Hamburg", GeoPoint(53.5511, 9.9937)))
        location.last = Location(bremen, 5f, null, null, 0)
        val viewModel = viewModel()

        viewModel.onQueryChange("b")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SearchStatus.Results, state.status)
        assertEquals(listOf("Bremen", "Hamburg"), state.results.map { it.place.name })
        assertEquals(0.0, state.results[0].distanceMeters)
        assertEquals(95_000.0, assertNotNull(state.results[1].distanceMeters), absoluteTolerance = 2_000.0)
        assertEquals(bremen, search.nearArguments.single())
    }

    @Test
    fun distancesAreMissingWithoutALocation() = runTest {
        search.results = listOf(place("n1", "Bremen", bremen))
        val viewModel = viewModel()

        viewModel.onQueryChange("bremen")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.results.single().distanceMeters)
        assertNull(search.nearArguments.single())
    }

    @Test
    fun reportsWhenNothingMatches() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("zzz")
        advanceUntilIdle()

        assertEquals(SearchStatus.NoResults, viewModel.uiState.value.status)
    }

    @Test
    fun clearingTheQueryReturnsToIdleWithoutSearching() = runTest {
        search.results = listOf(place("n1", "Bremen", bremen))
        val viewModel = viewModel()
        viewModel.onQueryChange("bremen")
        advanceUntilIdle()

        viewModel.onQueryChange("  ")
        advanceUntilIdle()

        assertEquals(SearchStatus.Idle, viewModel.uiState.value.status)
        assertEquals(emptyList(), viewModel.uiState.value.results)
        assertEquals(listOf("bremen"), search.queries)
    }

    @Test
    fun aNewQueryReplacesAnOlderSearchStillRunning() = runTest {
        val slow = CompletableDeferred<List<Place>>()
        search.pending = slow
        val viewModel = viewModel()
        viewModel.onQueryChange("old")
        advanceTimeBy(300)
        runCurrent()

        search.pending = null
        search.results = listOf(place("n2", "New", bremen))
        viewModel.onQueryChange("new")
        advanceUntilIdle()
        slow.complete(listOf(place("n1", "Old", bremen)))
        advanceUntilIdle()

        assertEquals(listOf("New"), viewModel.uiState.value.results.map { it.place.name })
        assertEquals("new", viewModel.uiState.value.query)
    }

    private fun region(vararg kinds: PackageFileKind) = InstalledRegion(
        id = RegionId("europe/germany/bremen"),
        name = "Bremen",
        bounds = BoundingBox(8.4, 53.0, 9.0, 53.6),
        version = LocalDate(2026, 12, 1),
        sizeBytes = 1,
        directory = "/regions/bremen",
        kinds = kinds.toSet(),
    )

    private fun place(osmId: String, name: String, at: GeoPoint) =
        Place(osmId, name, PlaceCategory.City, at, address = null, regionId = RegionId("europe/germany/bremen"))
}

private class FakePlaceSearch : PlaceSearch {
    var results: List<Place> = emptyList()
    var pending: CompletableDeferred<List<Place>>? = null
    val queries = mutableListOf<String>()
    val nearArguments = mutableListOf<GeoPoint?>()

    override suspend fun search(query: String, near: GeoPoint?, limit: Int): List<Place> {
        queries += query
        nearArguments += near
        return pending?.await() ?: results
    }

    override suspend fun reverse(point: GeoPoint): Place? = null
}

private class FakeLocation : LocationProvider {
    var last: Location? = null
    override val permissionGranted: StateFlow<Boolean> = MutableStateFlow(true)

    override fun refreshPermission() = Unit

    override fun locations(highAccuracy: Boolean): Flow<Location> = emptyFlow()

    override suspend fun lastKnown(): Location? = last
}

private class FakeRegions(initial: List<InstalledRegion>) : InstalledRegionRepository {
    val state = MutableStateFlow(initial)
    override val installed: Flow<List<InstalledRegion>> = state

    override suspend fun delete(id: RegionId) = Unit
}
