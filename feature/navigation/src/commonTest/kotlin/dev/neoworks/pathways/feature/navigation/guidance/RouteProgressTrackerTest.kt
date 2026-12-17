package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.core.model.RouteInstruction
import dev.neoworks.pathways.core.model.TravelMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RouteProgressTrackerTest {
    private val route = lShapedRoute()
    private val tracker = RouteProgressTracker(route)

    @Test
    fun atTheStartEverythingIsAhead() {
        val progress = tracker.update(pointAt(0.0, 0.0))

        assertEquals(0.0, progress.offsetMeters, 0.5)
        assertEquals(0.0, progress.alongMeters, 0.5)
        assertEquals(1500.0, progress.remainingMeters, 1.0)
        assertEquals(108.0, progress.remainingSeconds, 0.5)
        assertEquals(1, progress.nextInstructionIndex)
        assertEquals(1000.0, progress.distanceToNextInstructionMeters, 1.0)
    }

    @Test
    fun snapsAPositionBesideTheRoadOntoIt() {
        val progress = tracker.update(pointAt(north = 250.0, east = 12.0))

        assertEquals(12.0, progress.offsetMeters, 0.5)
        assertEquals(250.0, progress.alongMeters, 1.0)
        assertEquals(250.0, GeoMathProbe.distanceNorth(progress.snappedPoint), 1.0)
        assertEquals(0.0, progress.routeBearingDegrees, 0.1)
    }

    @Test
    fun remainingTimeShrinksWithDistance() {
        val halfwayToTheTurn = tracker.update(pointAt(500.0, 0.0))

        // Half of the 72 s leg is left, plus the 36 s leg after the turn.
        assertEquals(72.0 / 2 + 36.0, halfwayToTheTurn.remainingSeconds, 0.5)
        assertEquals(1000.0, halfwayToTheTurn.remainingMeters, 1.0)
        assertEquals(500.0, halfwayToTheTurn.distanceToNextInstructionMeters, 1.0)
    }

    @Test
    fun afterTheTurnTheArrivalIsNext() {
        tracker.update(pointAt(990.0, 0.0))
        val progress = tracker.update(pointAt(1000.0, 200.0))

        assertEquals(2, progress.nextInstructionIndex)
        assertEquals(300.0, progress.distanceToNextInstructionMeters, 1.0)
        assertEquals(300.0, progress.remainingMeters, 1.0)
        assertEquals(90.0, progress.routeBearingDegrees, 0.5)
        assertEquals(36.0 * 300 / 500, progress.remainingSeconds, 0.5)
    }

    @Test
    fun beforeTheTurnTheTurnIsNext() {
        val progress = tracker.update(pointAt(950.0, 0.0))

        assertEquals(1, progress.nextInstructionIndex)
        assertEquals(50.0, progress.distanceToNextInstructionMeters, 1.0)
    }

    @Test
    fun progressNeverGoesBackwardsWhileOnTheRoute() {
        var previous = -1.0
        walkAlong(route, stepMeters = 7.0).forEach { position ->
            val progress = tracker.update(position)
            assertTrue(progress.alongMeters >= previous - 0.001, "went back from $previous to ${progress.alongMeters}")
            previous = progress.alongMeters
        }
        assertEquals(1500.0, previous, 1.0)
    }

    @Test
    fun pastTheEndThereIsNothingLeft() {
        val progress = tracker.update(pointAt(1000.0, 650.0))

        assertEquals(0.0, progress.remainingMeters, 0.001)
        assertEquals(0.0, progress.remainingSeconds, 0.001)
        assertEquals(2, progress.nextInstructionIndex)
        assertEquals(150.0, progress.offsetMeters, 1.0)
    }

    @Test
    fun aRouteThatPassesItselfDoesNotJump() {
        // North 400 m, east 100 m, south 400 m (back down 100 m east of the way up), then east 400 m:
        // the way down runs 100 m from the way up. The route never meets itself, but a position at 50 m
        // from both (below) would be ambiguous; the tracker prefers what lies ahead.
        val loop = Route(
            points = listOf(
                pointAt(0.0, 0.0),
                pointAt(400.0, 0.0),
                pointAt(400.0, 100.0),
                pointAt(0.0, 100.0),
                pointAt(0.0, 500.0),
            ),
            distanceMeters = 1300.0,
            durationSeconds = 100.0,
            instructions = listOf(
                RouteInstruction(Maneuver.Depart, null, 400.0, 30.0, 0),
                RouteInstruction(Maneuver.Right, null, 100.0, 8.0, 1),
                RouteInstruction(Maneuver.Right, null, 400.0, 30.0, 2),
                RouteInstruction(Maneuver.Left, null, 400.0, 30.0, 3),
                RouteInstruction(Maneuver.Arrive, null, 0.0, 0.0, 4),
            ),
            mode = TravelMode.Car,
        )
        val loopTracker = RouteProgressTracker(loop)
        loopTracker.update(pointAt(400.0, 0.0))
        loopTracker.update(pointAt(400.0, 100.0))

        // Between the way up and the way down, 50 m from both: the way down, which lies ahead, wins.
        val onTheWayDown = loopTracker.update(pointAt(300.0, 50.0))

        assertEquals(600.0, onTheWayDown.alongMeters, 1.0)
        assertEquals(50.0, onTheWayDown.offsetMeters, 1.0)
        assertEquals(3, onTheWayDown.nextInstructionIndex)
    }

    @Test
    fun recoversWhenThePositionJumpsFarAhead() {
        tracker.update(pointAt(100.0, 0.0))

        // 1.4 km further, on the second street: beyond the look-ahead window, so the whole route is searched.
        val progress = tracker.update(pointAt(1000.0, 400.0))

        assertEquals(1400.0, progress.alongMeters, 1.0)
        assertEquals(2, progress.nextInstructionIndex)
    }

    @Test
    fun aPositionFarOffTheRouteStaysAtItsNearestPoint() {
        tracker.update(pointAt(500.0, 0.0))

        val progress = tracker.update(pointAt(500.0, -300.0))

        assertEquals(300.0, progress.offsetMeters, 1.0)
        assertEquals(500.0, progress.alongMeters, 1.0)
    }

    @Test
    fun aRouteWithoutInstructionsScalesTheTotalTime() {
        val bare = route.copy(instructions = emptyList())
        val progress = RouteProgressTracker(bare).update(pointAt(500.0, 0.0))

        assertEquals(null, progress.nextInstructionIndex)
        assertEquals(1000.0, progress.distanceToNextInstructionMeters, 1.0)
        assertEquals(108.0 * 1000 / 1500, progress.remainingSeconds, 0.5)
    }

    @Test
    fun aRouteOfASinglePointIsAlreadyDone() {
        val here = GeoPoint(53.0, 8.8)
        val single = Route(listOf(here), 0.0, 0.0, listOf(RouteInstruction(Maneuver.Arrive, null, 0.0, 0.0, 0)), TravelMode.Foot)

        val progress = RouteProgressTracker(single).update(pointAt(30.0, 0.0))

        assertEquals(0.0, progress.remainingMeters)
        assertEquals(30.0, progress.offsetMeters, 0.5)
        assertEquals(0, progress.nextInstructionIndex)
    }
}

/** Test helper: north distance of a point from the test origin. */
private object GeoMathProbe {
    fun distanceNorth(point: GeoPoint): Double = (point.latitude - pointAt(0.0, 0.0).latitude) * 111_195.0
}
