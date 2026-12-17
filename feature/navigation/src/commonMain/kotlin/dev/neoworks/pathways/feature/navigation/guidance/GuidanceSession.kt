package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.core.model.TravelMode

/** What one location fix means for the trip. */
internal data class GuidanceUpdate(
    val progress: RouteProgress,
    /** The traveller has left the route and needs a new one. */
    val isOffRoute: Boolean,
    /** The traveller is at the destination. Stays true afterwards. */
    val hasArrived: Boolean,
    /** Spoken now, if anything. */
    val announcement: Announcement?,
)

/**
 * The platform-free heart of guidance for one [Route]: feed it location fixes, get progress, off-route and
 * arrival decisions and voice announcements back. It holds no timers, coroutines or Android and iOS types,
 * so it is tested by replaying a track. A new route (after rerouting) gets a new session.
 */
internal class GuidanceSession(route: Route) {
    private val mode = route.mode
    private val tracker = RouteProgressTracker(route)
    private val offRouteDetector = OffRouteDetector(OffRouteConfig.forMode(mode))
    private val announcements = AnnouncementPlanner(route)
    private var arrived = false

    /** Handles one fix; null if it is too inaccurate to be useful. */
    fun onLocation(location: Location): GuidanceUpdate? {
        if ((location.accuracyMeters ?: 0f) > MAX_USABLE_ACCURACY_METERS) return null

        val progress = tracker.update(location.point)
        val offRoute = offRouteDetector.update(progress.offsetMeters, location.accuracyMeters)
        val justArrived = !arrived && !offRoute && isAtDestination(progress)
        if (justArrived) arrived = true

        val announcement = when {
            justArrived -> Announcement.Arrived
            arrived || offRoute -> null
            else -> announcements.plan(progress, location.speedMetersPerSecond)
        }
        return GuidanceUpdate(progress, offRoute, arrived, announcement)
    }

    private fun isAtDestination(progress: RouteProgress): Boolean =
        progress.remainingMeters <= arrivalRadiusMeters(mode) && progress.offsetMeters <= MAX_ARRIVAL_OFFSET_METERS

    private companion object {
        /** A fix that may be this far off tells nothing about which street the traveller is on. */
        const val MAX_USABLE_ACCURACY_METERS = 150f

        /** Standing next to the route end counts as arriving only when actually near the route. */
        const val MAX_ARRIVAL_OFFSET_METERS = 60.0

        fun arrivalRadiusMeters(mode: TravelMode): Double = when (mode) {
            TravelMode.Car -> 30.0
            TravelMode.Bike -> 20.0
            TravelMode.Foot -> 15.0
        }
    }
}
