package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.TravelMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AnnouncementPlannerTest {
    private fun planner(mode: TravelMode = TravelMode.Car) = AnnouncementPlanner(lShapedRoute(mode))

    private fun progressAt(distanceToTurn: Double, nextInstruction: Int = 1) = RouteProgress(
        snappedPoint = GeoPoint(53.0, 8.8),
        offsetMeters = 0.0,
        alongMeters = 1000.0 - distanceToTurn,
        remainingMeters = distanceToTurn + 500.0,
        remainingSeconds = 100.0,
        segmentIndex = 0,
        routeBearingDegrees = 0.0,
        nextInstructionIndex = nextInstruction,
        distanceToNextInstructionMeters = distanceToTurn,
    )

    private fun AnnouncementPlanner.at(distance: Double, speed: Float? = 14f, nextInstruction: Int = 1): Announcement.Maneuver? =
        plan(progressAt(distance, nextInstruction), speed) as Announcement.Maneuver?

    @Test
    fun silentWhileTheManeuverIsFarAway() {
        assertNull(planner().at(2000.0))
    }

    @Test
    fun announcesEarlyApproachingAndNowEachOnce() {
        val planner = planner()

        val early = assertIs<Announcement.Maneuver>(planner.at(600.0))
        assertEquals(AnnouncementStage.Early, early.stage)
        assertEquals(600, early.distanceMeters)
        assertEquals(Maneuver.Right, early.instruction.maneuver)
        assertNull(planner.at(550.0), "not twice")

        assertNull(planner.at(200.0), "still beyond 12 s of travel")
        val approaching = assertIs<Announcement.Maneuver>(planner.at(160.0))
        assertEquals(AnnouncementStage.Approaching, approaching.stage)
        assertEquals(150, approaching.distanceMeters, "rounded to 50 m")
        assertNull(planner.at(120.0))

        val now = assertIs<Announcement.Maneuver>(planner.at(25.0))
        assertEquals(AnnouncementStage.Now, now.stage)
        assertEquals(0, now.distanceMeters)
        assertNull(planner.at(10.0))
    }

    @Test
    fun comingInCloseSpeaksOnlyTheMostUrgentStage() {
        val announcement = assertIs<Announcement.Maneuver>(planner().at(120.0))

        assertEquals(AnnouncementStage.Approaching, announcement.stage)
        assertEquals(100, announcement.distanceMeters)
    }

    @Test
    fun stagesPassedInOneStepAreNotSpokenLater() {
        val planner = planner()

        assertEquals(AnnouncementStage.Now, planner.at(40.0)?.stage)
        assertNull(planner.at(30.0))
        assertNull(planner.at(100.0), "the Approaching stage was skipped, not owed")
    }

    @Test
    fun fasterTravelAnnouncesEarlier() {
        val slow = AnnouncementDistances.forSpeed(TravelMode.Car, 8f)
        val fast = AnnouncementDistances.forSpeed(TravelMode.Car, 30f)

        assertTrue(fast.earlyMeters > slow.earlyMeters)
        assertTrue(fast.approachingMeters > slow.approachingMeters)
        assertEquals(1350.0, fast.earlyMeters, 1e-9)
        assertNull(planner().at(900.0, speed = 8f))
        assertEquals(AnnouncementStage.Early, planner().at(900.0, speed = 30f)?.stage)
    }

    @Test
    fun distancesAreLimitedToSensibleValues() {
        val crawling = AnnouncementDistances.forSpeed(TravelMode.Car, 3f)
        val motorway = AnnouncementDistances.forSpeed(TravelMode.Car, 60f)

        assertEquals(400.0, crawling.earlyMeters)
        assertEquals(1500.0, motorway.earlyMeters)
        assertEquals(60.0, motorway.nowMeters)
    }

    @Test
    fun withoutSpeedATypicalOneForTheModeIsUsed() {
        val car = AnnouncementDistances.forSpeed(TravelMode.Car, null)
        val standingStill = AnnouncementDistances.forSpeed(TravelMode.Car, 0f)
        val foot = AnnouncementDistances.forSpeed(TravelMode.Foot, null)

        assertEquals(car, standingStill)
        assertTrue(foot.earlyMeters < car.earlyMeters)
        assertTrue(foot.earlyMeters > foot.approachingMeters && foot.approachingMeters > foot.nowMeters)
    }

    @Test
    fun walkersAreToldAtShortDistances() {
        val planner = planner(TravelMode.Foot)

        assertNull(planner.at(400.0, speed = 1.4f))
        assertEquals(AnnouncementStage.Early, planner.at(100.0, speed = 1.4f)?.stage)
    }

    @Test
    fun arrivalIsAnnouncedAheadButNotAtTheEnd() {
        val planner = planner()

        val early = planner.at(400.0, nextInstruction = 2)
        assertEquals(AnnouncementStage.Early, early?.stage)
        assertEquals(Maneuver.Arrive, early?.instruction?.maneuver)
        assertNull(planner.at(10.0, nextInstruction = 2), "the Arrived announcement covers the end")
    }

    @Test
    fun theStartAndPlainContinuationsAreNotAnnounced() {
        val route = lShapedRoute()
        val withContinue = route.copy(
            instructions = route.instructions.toMutableList().also {
                it[1] = it[1].copy(maneuver = Maneuver.Continue)
            },
        )

        assertNull(AnnouncementPlanner(withContinue).plan(progressAt(100.0, nextInstruction = 1), 14f))
        assertNull(AnnouncementPlanner(route).plan(progressAt(100.0, nextInstruction = 0), 14f))
    }

    @Test
    fun routesWithoutInstructionsAreSilent() {
        val progress = progressAt(100.0).copy(nextInstructionIndex = null)

        assertNull(AnnouncementPlanner(lShapedRoute()).plan(progress, 14f))
    }

    @Test
    fun speechDistancesAreRoundedTheWayPeopleSayThem() {
        assertEquals(10, AnnouncementPlanner.roundForSpeech(3.0))
        assertEquals(30, AnnouncementPlanner.roundForSpeech(33.0))
        assertEquals(100, AnnouncementPlanner.roundForSpeech(99.0))
        assertEquals(150, AnnouncementPlanner.roundForSpeech(137.0))
        assertEquals(950, AnnouncementPlanner.roundForSpeech(949.0))
        assertEquals(1200, AnnouncementPlanner.roundForSpeech(1180.0))
        assertEquals(2400, AnnouncementPlanner.roundForSpeech(2449.0))
    }
}
