package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.TravelMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuidanceSessionTest {
    private val route = lShapedRoute()

    /** A car driving the whole route at 14 m/s (50 km/h), one fix per second. */
    private fun driveTheRoute(session: GuidanceSession): List<GuidanceUpdate> =
        walkAlong(route, stepMeters = 14.0).mapNotNull { session.onLocation(fix(it, speed = 14f)) }

    @Test
    fun drivingTheRouteAnnouncesTheTurnThreeTimesThenTheArrival() {
        val updates = driveTheRoute(GuidanceSession(route))

        val announcements = updates.mapNotNull { it.announcement }
        val turn = announcements.filterIsInstance<Announcement.Maneuver>().filter { it.instruction.maneuver == Maneuver.Right }
        assertEquals(
            listOf(AnnouncementStage.Early, AnnouncementStage.Approaching, AnnouncementStage.Now),
            turn.map { it.stage },
        )
        assertTrue(turn[0].distanceMeters > turn[1].distanceMeters)
        assertEquals(Announcement.Arrived, announcements.last())
        assertEquals(1, announcements.count { it == Announcement.Arrived })
    }

    @Test
    fun theTripEndsArrivedAndNeverOffRoute() {
        val updates = driveTheRoute(GuidanceSession(route))

        assertTrue(updates.none { it.isOffRoute })
        assertTrue(updates.last().hasArrived)
        assertFalse(updates.first().hasArrived)
        assertEquals(0.0, updates.last().progress.remainingMeters, 15.0)
    }

    @Test
    fun remainingDistanceOnlyShrinks() {
        val remaining = driveTheRoute(GuidanceSession(route)).map { it.progress.remainingMeters }

        assertEquals(remaining.sortedDescending(), remaining)
    }

    @Test
    fun leavingTheRouteIsNoticedAfterAFewFixes() {
        val session = GuidanceSession(route)
        session.onLocation(fix(pointAt(100.0, 0.0)))

        val updates = (1..4).map { session.onLocation(fix(pointAt(200.0, it * 60.0)))!! }

        assertEquals(listOf(false, false, true, true), updates.map { it.isOffRoute })
        assertTrue(updates.last().progress.offsetMeters > 100)
    }

    @Test
    fun noAnnouncementsWhileOffRoute() {
        val session = GuidanceSession(route)
        val off = (1..6).map { session.onLocation(fix(pointAt(960.0, -it * 60.0)))!! }

        // 40 m before the turn at 14 m/s would be "now", but the traveller is not on this route.
        assertTrue(off.last().isOffRoute)
        assertNull(off.last().announcement)
    }

    @Test
    fun comingBackOntoTheRouteClearsOffRoute() {
        val session = GuidanceSession(route)
        repeat(4) { session.onLocation(fix(pointAt(200.0, 120.0))) }

        val back = session.onLocation(fix(pointAt(220.0, 5.0)))

        assertNotNull(back)
        assertFalse(back.isOffRoute)
    }

    @Test
    fun fixesTooInaccurateToTrustAreIgnored() {
        val session = GuidanceSession(route)

        assertNull(session.onLocation(fix(pointAt(100.0, 0.0), accuracy = 400f)))
        assertNotNull(session.onLocation(fix(pointAt(100.0, 0.0), accuracy = 50f)))
    }

    @Test
    fun aMissingAccuracyIsAccepted() {
        assertNotNull(GuidanceSession(route).onLocation(fix(pointAt(100.0, 0.0), accuracy = null)))
    }

    @Test
    fun standingNearTheEndButOffTheRouteIsNotArriving() {
        val session = GuidanceSession(route)

        // 200 m north of the last metres of the route.
        val update = session.onLocation(fix(pointAt(1200.0, 490.0), accuracy = 5f))

        assertNotNull(update)
        assertFalse(update.hasArrived)
    }

    @Test
    fun arrivalIsSticky() {
        val session = GuidanceSession(route)
        val end = route.points.last()

        assertTrue(session.onLocation(fix(end))!!.hasArrived)
        assertEquals(null, session.onLocation(fix(pointAt(1000.0, 300.0)))!!.announcement)
        assertTrue(session.onLocation(fix(pointAt(1000.0, 300.0)))!!.hasArrived)
    }

    @Test
    fun walkersArriveCloserThanCars() {
        val footRoute = lShapedRoute(TravelMode.Foot)
        val almost = pointAt(1000.0, 480.0)

        assertFalse(GuidanceSession(footRoute).onLocation(fix(almost, speed = 1.4f))!!.hasArrived)
        assertTrue(GuidanceSession(route).onLocation(fix(almost, speed = 14f))!!.hasArrived)
    }
}
