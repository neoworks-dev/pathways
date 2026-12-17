package dev.neoworks.pathways.feature.navigation.planner

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.model.TravelMode
import dev.neoworks.pathways.feature.navigation.ActiveRouteHolder
import dev.neoworks.pathways.feature.navigation.FakeLocationProvider
import dev.neoworks.pathways.feature.navigation.FakeRoutingEngine
import dev.neoworks.pathways.feature.navigation.guidance.fix
import dev.neoworks.pathways.feature.navigation.guidance.lShapedRoute
import dev.neoworks.pathways.feature.navigation.guidance.pointAt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
class RoutePlannerViewModelTest {
    private val here = pointAt(0.0, 0.0)
    private val destination = GeoPoint(53.08, 8.81)
    private val route = lShapedRoute()

    private val location = FakeLocationProvider(lastKnownLocation = fix(pointAt(0.0, 0.0)))
    private val engine = FakeRoutingEngine(RouteResult.Success(route))
    private val holder = ActiveRouteHolder()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(timeoutMillis: Long = 10_000): RoutePlannerViewModel {
        val viewModel = RoutePlannerViewModel(destination, "Rathaus", location, engine, holder, timeoutMillis)
        runCurrent()
        return viewModel
    }

    @Test
    fun plansFromTheLastKnownPositionByCar() = runTest {
        val viewModel = viewModel()

        val state = viewModel.uiState.value
        assertEquals(PlannerStatus.Ready(route), state.status)
        assertEquals(route, state.route)
        assertEquals("Rathaus", state.destinationName)
        assertEquals(TravelMode.Car, state.mode)
        val request = engine.requests.single()
        assertEquals(here, request.from)
        assertEquals(destination, request.to)
        assertEquals(TravelMode.Car, request.mode)
    }

    @Test
    fun startsByLocating() = runTest {
        val viewModel = RoutePlannerViewModel(destination, null, location, engine, holder)

        assertEquals(PlannerStatus.Locating, viewModel.uiState.value.status)
    }

    @Test
    fun changingTheModePlansAgainWithoutLookingForThePositionAgain() = runTest {
        val viewModel = viewModel()
        location.lastKnownLocation = null

        viewModel.onModeSelected(TravelMode.Foot)
        runCurrent()

        assertEquals(TravelMode.Foot, viewModel.uiState.value.mode)
        assertEquals(listOf(TravelMode.Car, TravelMode.Foot), engine.requests.map { it.mode })
        assertEquals(here, engine.requests.last().from)
        assertIs<PlannerStatus.Ready>(viewModel.uiState.value.status)
    }

    @Test
    fun selectingTheCurrentModeDoesNothing() = runTest {
        val viewModel = viewModel()

        viewModel.onModeSelected(TravelMode.Car)
        runCurrent()

        assertEquals(1, engine.requests.size)
    }

    @Test
    fun withoutPermissionThereIsNoLocation() = runTest {
        location.setPermission(false)

        val viewModel = viewModel()

        assertEquals(PlannerStatus.Failed(PlannerFailure.NoLocation), viewModel.uiState.value.status)
        assertEquals(1, location.refreshCount, "asks the provider to re-read the permission once")
        assertTrue(engine.requests.isEmpty())
    }

    @Test
    fun permissionGrantedMeanwhileIsPickedUp() = runTest {
        location.setPermission(false)
        location.grantOnRefresh = true

        val viewModel = viewModel()

        assertIs<PlannerStatus.Ready>(viewModel.uiState.value.status)
    }

    @Test
    fun waitsForTheFirstFixWhenNothingIsKnown() = runTest {
        location.lastKnownLocation = null
        val viewModel = viewModel()
        assertEquals(PlannerStatus.Locating, viewModel.uiState.value.status)

        location.fixes.emit(fix(pointAt(100.0, 0.0)))
        runCurrent()

        assertIs<PlannerStatus.Ready>(viewModel.uiState.value.status)
        assertEquals(pointAt(100.0, 0.0), engine.requests.single().from)
        assertEquals(listOf(false), location.highAccuracyRequests, "planning does not need the GPS at full power")
    }

    @Test
    fun givesUpWaitingForAFixAfterTheTimeout() = runTest {
        location.lastKnownLocation = null
        val viewModel = viewModel(timeoutMillis = 5_000)

        advanceTimeBy(4_999)
        assertEquals(PlannerStatus.Locating, viewModel.uiState.value.status)
        advanceTimeBy(2)
        runCurrent()

        assertEquals(PlannerStatus.Failed(PlannerFailure.NoLocation), viewModel.uiState.value.status)
    }

    @Test
    fun retryLooksForThePositionAgain() = runTest {
        location.lastKnownLocation = null
        val viewModel = viewModel(timeoutMillis = 1_000)
        advanceTimeBy(1_500)
        assertEquals(PlannerStatus.Failed(PlannerFailure.NoLocation), viewModel.uiState.value.status)

        location.lastKnownLocation = fix(pointAt(50.0, 0.0))
        viewModel.retry()
        runCurrent()

        assertIs<PlannerStatus.Ready>(viewModel.uiState.value.status)
        assertEquals(pointAt(50.0, 0.0), engine.requests.single().from)
    }

    @Test
    fun everyRoutingFailureHasItsOwnState() = runTest {
        val expected = mapOf(
            RouteResult.NoRoutingData to PlannerFailure.NoRoutingData,
            RouteResult.PointNotRoutable to PlannerFailure.PointNotRoutable,
            RouteResult.NoPathFound to PlannerFailure.NoPathFound,
            RouteResult.Error("boom") to PlannerFailure.Error("boom"),
        )

        for ((result, failure) in expected) {
            engine.result = result
            val viewModel = viewModel()
            assertEquals(PlannerStatus.Failed(failure), viewModel.uiState.value.status, "for $result")
            assertNull(viewModel.uiState.value.route)
        }
    }

    @Test
    fun aNewRouteReplacesAFailure() = runTest {
        engine.result = RouteResult.NoRoutingData
        val viewModel = viewModel()

        engine.result = RouteResult.Success(route)
        viewModel.retry()
        runCurrent()

        assertEquals(PlannerStatus.Ready(route), viewModel.uiState.value.status)
    }

    @Test
    fun startingGuidanceHandsTheRouteOver() = runTest {
        val viewModel = viewModel()

        assertTrue(viewModel.startGuidance())

        val active = assertNotNull(holder.active.value)
        assertEquals(route, active.route)
        assertEquals(destination, active.destination)
        assertEquals("Rathaus", active.destinationName)
    }

    @Test
    fun withoutARouteThereIsNothingToStart() = runTest {
        engine.result = RouteResult.NoPathFound
        val viewModel = viewModel()

        assertFalse(viewModel.startGuidance())
        assertNull(holder.active.value)
    }

    @Test
    fun theStepListOpensAndClosesAndClosesWithTheRoute() = runTest {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.showSteps)

        viewModel.toggleSteps()
        assertTrue(viewModel.uiState.value.showSteps)

        engine.result = RouteResult.NoPathFound
        viewModel.onModeSelected(TravelMode.Bike)
        runCurrent()
        assertFalse(viewModel.uiState.value.showSteps)

        engine.result = RouteResult.Success(route)
        viewModel.onModeSelected(TravelMode.Foot)
        runCurrent()
        assertFalse(viewModel.uiState.value.showSteps, "a new route starts collapsed")
    }
}
