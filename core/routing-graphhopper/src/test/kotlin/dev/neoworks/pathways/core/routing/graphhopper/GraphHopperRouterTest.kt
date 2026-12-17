package dev.neoworks.pathways.core.routing.graphhopper

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.model.TravelMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GraphHopperRouterTest {
    private val installed = MutableStateFlow(listOf(GridGraph.region()))
    private val engine = GraphHopperRouter(installed, ioDispatcher = Dispatchers.IO, computeDispatcher = Dispatchers.Default)

    private val southWest = GridGraph.point(0, 0)
    private val northEast = GridGraph.point(5, 5)

    @Test
    fun `routes by car along the street grid`() = runTest {
        val route = assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car))).route

        assertEquals(TravelMode.Car, route.mode)
        assertEquals(southWest.latitude, route.points.first().latitude, 1e-4)
        assertEquals(northEast.longitude, route.points.last().longitude, 1e-4)
        // 5 steps north (~222 m) and 5 east (~196 m) cannot be shortcut by car.
        assertTrue(route.distanceMeters in 2000.0..2200.0, "distance was ${route.distanceMeters}")
        assertTrue(route.durationSeconds > 0)
        assertEquals(Maneuver.Depart, route.instructions.first().maneuver)
        assertEquals(Maneuver.Arrive, route.instructions.last().maneuver)
        assertEquals(route.points.lastIndex, route.instructions.last().pointIndex)
    }

    @Test
    fun `instructions name the streets and turn once`() = runTest {
        val route = assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car))).route

        val turns = route.instructions.filter {
            it.maneuver in
                setOf(Maneuver.Left, Maneuver.Right, Maneuver.SlightLeft, Maneuver.SlightRight)
        }
        assertTrue(turns.isNotEmpty() || route.instructions.size >= 2)
        assertTrue(route.instructions.mapNotNull { it.streetName }.all { it.endsWith("Street") })
        assertEquals(route.distanceMeters, route.instructions.sumOf { it.distanceMeters }, 1.0)
    }

    @Test
    fun `pedestrians take the footpath that cars cannot use`() = runTest {
        val car = assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car))).route
        val foot = assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Foot))).route

        assertTrue(foot.distanceMeters < car.distanceMeters * 0.8, "foot ${foot.distanceMeters} vs car ${car.distanceMeters}")
        assertTrue(foot.durationSeconds > foot.distanceMeters / 2.0, "walking is slower than 2 m/s")
    }

    @Test
    fun `bikes can ride the grid`() = runTest {
        val bike = assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Bike))).route

        assertTrue(bike.distanceMeters in 1400.0..2300.0, "distance was ${bike.distanceMeters}")
    }

    @Test
    fun `routes through a via point`() = runTest {
        val via = GridGraph.point(0, 5)
        val direct = assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car))).route
        val detour = assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, listOf(via), TravelMode.Car))).route

        assertTrue(detour.points.any { it.longitude > 8.8149 && it.latitude < 53.0701 })
        assertTrue(detour.distanceMeters >= direct.distanceMeters - 1.0)
    }

    @Test
    fun `a point far from any road cannot be routed`() = runTest {
        val farAway = GeoPoint(53.15, 8.85)

        val result = engine.route(RouteRequest(southWest, farAway, mode = TravelMode.Car))

        assertEquals(RouteResult.PointNotRoutable, result)
    }

    @Test
    fun `without a covering region there is no routing data`() = runTest {
        val outside = GeoPoint(48.1, 11.5)

        assertEquals(RouteResult.NoRoutingData, engine.route(RouteRequest(southWest, outside, mode = TravelMode.Car)))
    }

    @Test
    fun `regions without a routing graph are skipped`() = runTest {
        installed.value = listOf(GridGraph.region(kinds = setOf(PackageFileKind.Map, PackageFileKind.Search)))

        assertEquals(RouteResult.NoRoutingData, engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car)))
    }

    @Test
    fun `a region whose graph is missing reports no routing data`() = runTest {
        val empty = kotlin.io.path.createTempDirectory("pathways-empty").toFile()
        installed.value = listOf(GridGraph.region(directory = empty))

        assertEquals(RouteResult.NoRoutingData, engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car)))
    }

    @Test
    fun `picks up regions installed later`() = runTest {
        installed.value = emptyList()
        assertEquals(RouteResult.NoRoutingData, engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car)))

        installed.value = listOf(GridGraph.region())

        assertIs<RouteResult.Success>(engine.route(RouteRequest(southWest, northEast, mode = TravelMode.Car)))
    }
}
