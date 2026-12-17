package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.model.TravelMode
import dev.neoworks.pathways.feature.navigation.ActiveRoute
import dev.neoworks.pathways.feature.navigation.ActiveRouteHolder
import dev.neoworks.pathways.feature.navigation.FakeLocationProvider
import dev.neoworks.pathways.feature.navigation.FakeRoutingEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GuidanceViewModelTest {
    private val route = lShapedRoute()
    private val destination = GeoPoint(53.01, 8.81)

    private val location = FakeLocationProvider()
    private val engine = FakeRoutingEngine()
    private val holder = ActiveRouteHolder()
    private var clock = 1_000_000L

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(withRoute: Boolean = true): GuidanceViewModel {
        if (withRoute) holder.set(ActiveRoute(route, destination, "Rathaus"))
        val viewModel = GuidanceViewModel(holder, location, engine) { clock }
        runCurrent()
        return viewModel
    }

    private suspend fun TestScope.driveTo(north: Double, east: Double = 0.0, speed: Float = 14f) {
        location.fixes.emit(fix(pointAt(north, east), speed = speed))
        runCurrent()
    }

    private fun TestScope.collectAnnouncements(viewModel: GuidanceViewModel): List<Announcement> {
        val spoken = mutableListOf<Announcement>()
        backgroundScope.launch { viewModel.announcements.collect { spoken += it } }
        runCurrent()
        return spoken
    }

    @Test
    fun withoutARouteThereIsNothingToFollow() = runTest {
        val viewModel = viewModel(withRoute = false)

        assertEquals(GuidanceStatus.NoRoute, viewModel.uiState.value.status)
    }

    @Test
    fun beforeTheFirstFixItShowsTheWholeTrip() = runTest {
        val viewModel = viewModel()

        val state = viewModel.uiState.value
        assertEquals(GuidanceStatus.WaitingForLocation, state.status)
        assertEquals(route, state.route)
        assertEquals("Rathaus", state.destinationName)
        assertEquals(Maneuver.Right, state.banner?.maneuver)
        assertEquals("Oststraße", state.banner?.streetName)
        assertEquals(1000.0, state.banner?.distanceMeters ?: 0.0, 1.0)
        assertEquals(1500.0, state.remainingMeters, 1.0)
        assertEquals(clock + 108_000, state.arrivalEpochMillis)
        assertEquals(listOf(true), location.highAccuracyRequests)
    }

    @Test
    fun followingTheRouteUpdatesTheBannerAndTheTripNumbers() = runTest {
        val viewModel = viewModel()

        driveTo(north = 700.0, east = 8.0)

        val state = viewModel.uiState.value
        assertEquals(GuidanceStatus.Navigating, state.status)
        assertEquals(Maneuver.Right, state.banner?.maneuver)
        assertEquals(300.0, state.banner?.distanceMeters ?: 0.0, 1.0)
        assertEquals(800.0, state.remainingMeters, 1.0)
        // 30 % of the 72 s leg is left, plus the 36 s leg after the turn.
        assertEquals(clock + 57_600.0, (state.arrivalEpochMillis ?: 0).toDouble(), 500.0)
    }

    @Test
    fun theUserIsDrawnOnTheRouteFacingAlongIt() = runTest {
        val viewModel = viewModel()

        driveTo(north = 700.0, east = 8.0)

        val drawn = assertNotNull(viewModel.uiState.value.userLocation)
        assertEquals(pointAt(700.0, 0.0).latitude, drawn.point.latitude, 1e-5)
        assertEquals(pointAt(700.0, 0.0).longitude, drawn.point.longitude, 1e-5)
        assertEquals(0f, drawn.bearingDegrees)
    }

    @Test
    fun announcesTheTurnAsItApproaches() = runTest {
        val viewModel = viewModel()
        val spoken = collectAnnouncements(viewModel)

        driveTo(north = 100.0)
        assertTrue(spoken.isEmpty())
        driveTo(north = 400.0)
        driveTo(north = 850.0)
        driveTo(north = 965.0)

        val stages = spoken.filterIsInstance<Announcement.Maneuver>().map { it.stage }
        assertEquals(listOf(AnnouncementStage.Early, AnnouncementStage.Approaching, AnnouncementStage.Now), stages)
    }

    @Test
    fun saysNothingWhileMuted() = runTest {
        val viewModel = viewModel()
        val spoken = collectAnnouncements(viewModel)
        viewModel.toggleVoiceMuted()

        driveTo(north = 400.0)
        driveTo(north = 850.0)

        assertTrue(viewModel.uiState.value.voiceMuted)
        assertTrue(spoken.isEmpty())
    }

    @Test
    fun unmutingDoesNotReplayWhatWasMissed() = runTest {
        val viewModel = viewModel()
        val spoken = collectAnnouncements(viewModel)
        viewModel.toggleVoiceMuted()
        driveTo(north = 400.0)

        viewModel.toggleVoiceMuted()
        runCurrent()

        assertFalse(viewModel.uiState.value.voiceMuted)
        assertTrue(spoken.isEmpty())
    }

    @Test
    fun leavingTheRouteStartsReroutingFromThePositionToTheDestination() = runTest {
        val viewModel = viewModel()
        val spoken = collectAnnouncements(viewModel)
        engine.result = RouteResult.NoPathFound

        repeat(3) { driveTo(north = 300.0, east = 200.0 + it * 10) }

        val request = engine.requests.single()
        assertEquals(pointAt(300.0, 220.0), request.from)
        assertEquals(destination, request.to)
        assertEquals(TravelMode.Car, request.mode)
        assertEquals(listOf<Announcement>(Announcement.Rerouting), spoken)
    }

    @Test
    fun aNewRouteTakesOverAndGuidanceFollowsIt() = runTest {
        val viewModel = viewModel()
        val newRoute = route.copy(durationSeconds = 50.0, distanceMeters = 900.0)
        engine.result = RouteResult.Success(newRoute)

        repeat(3) { driveTo(north = 300.0, east = 200.0) }

        assertEquals(newRoute, holder.active.value?.route)
        assertEquals(newRoute, viewModel.uiState.value.route)
        assertEquals("Rathaus", holder.active.value?.destinationName, "the destination is kept")
        assertEquals(GuidanceStatus.Navigating, viewModel.uiState.value.status)

        driveTo(north = 500.0)
        assertEquals(GuidanceStatus.Navigating, viewModel.uiState.value.status)
        assertEquals(1000.0, viewModel.uiState.value.remainingMeters, 1.0)
    }

    @Test
    fun aFailedRerouteKeepsTheOldRouteAndTriesAgainLater() = runTest {
        val viewModel = viewModel()
        engine.result = RouteResult.NoPathFound

        repeat(3) { driveTo(north = 300.0, east = 200.0) }

        assertEquals(GuidanceStatus.RerouteFailed, viewModel.uiState.value.status)
        assertEquals(route, viewModel.uiState.value.route)
        assertEquals(1, engine.requests.size)

        driveTo(north = 300.0, east = 210.0)
        assertEquals(1, engine.requests.size, "not again within the pause")

        clock += 20_000
        driveTo(north = 300.0, east = 220.0)
        assertEquals(2, engine.requests.size)
    }

    @Test
    fun theUserIsShownWhereTheyReallyAreWhileOffRoute() = runTest {
        val viewModel = viewModel()
        engine.result = RouteResult.NoPathFound

        repeat(3) { driveTo(north = 300.0, east = 200.0) }

        assertEquals(pointAt(300.0, 200.0), viewModel.uiState.value.userLocation?.point)
    }

    @Test
    fun comingBackOntoTheRouteResumesNavigation() = runTest {
        val viewModel = viewModel()
        engine.result = RouteResult.NoPathFound
        repeat(3) { driveTo(north = 300.0, east = 200.0) }

        driveTo(north = 320.0, east = 4.0)

        assertEquals(GuidanceStatus.Navigating, viewModel.uiState.value.status)
    }

    @Test
    fun theTripEndsWithArrival() = runTest {
        val viewModel = viewModel()
        val spoken = collectAnnouncements(viewModel)

        driveTo(north = 1000.0, east = 300.0)
        driveTo(north = 1000.0, east = 495.0)

        val state = viewModel.uiState.value
        assertEquals(GuidanceStatus.Arrived, state.status)
        assertEquals(Announcement.Arrived, spoken.last())
    }

    @Test
    fun endingNavigationForgetsTheRoute() = runTest {
        val viewModel = viewModel()
        driveTo(north = 100.0)

        viewModel.endNavigation()

        assertNull(holder.active.value)
    }

    @Test
    fun aFixThatIsTooInaccurateChangesNothing() = runTest {
        val viewModel = viewModel()
        driveTo(north = 100.0)
        val before = viewModel.uiState.value

        location.fixes.emit(fix(pointAt(500.0, 0.0), accuracy = 500f))
        runCurrent()

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun theStartStateIsTheSameWhateverTheRouteStartsWith() = runTest {
        val viewModel = viewModel()
        val state = viewModel.uiState.value

        assertIs<ManeuverBanner>(state.banner)
        assertNull(state.userLocation)
        assertFalse(state.voiceMuted)
    }
}
