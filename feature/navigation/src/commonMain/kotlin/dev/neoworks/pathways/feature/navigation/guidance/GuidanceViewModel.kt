package dev.neoworks.pathways.feature.navigation.guidance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.neoworks.pathways.core.location.LocationProvider
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.routing.RoutingEngine
import dev.neoworks.pathways.feature.navigation.ActiveRoute
import dev.neoworks.pathways.feature.navigation.ActiveRouteHolder
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Turn-by-turn guidance along the route in [ActiveRouteHolder]. Each location fix goes through a
 * [GuidanceSession]; this class adds what needs coroutines: collecting fixes, asking the routing engine
 * for a new route when the traveller leaves the old one, and handing voice announcements to the UI.
 *
 * A new route (from rerouting, or one chosen in the planner meanwhile) restarts guidance on it.
 */
internal class GuidanceViewModel(
    private val activeRoute: ActiveRouteHolder,
    private val locationProvider: LocationProvider,
    private val routingEngine: RoutingEngine,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val mutableState = MutableStateFlow(GuidanceUiState())
    val uiState: StateFlow<GuidanceUiState> = mutableState.asStateFlow()

    private val pendingAnnouncements = Channel<Announcement>(capacity = ANNOUNCEMENT_BUFFER, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** What to say, in order. Nothing is queued while the voice is muted, so unmuting does not replay old turns. */
    val announcements: Flow<Announcement> = pendingAnnouncements.receiveAsFlow()

    private var rerouting: Job? = null
    private var lastRerouteStartMillis: Long? = null
    private var announcedLeavingRoute = false
    private var hasPosition = false

    init {
        if (activeRoute.active.value == null) mutableState.value = GuidanceUiState(status = GuidanceStatus.NoRoute)
        viewModelScope.launch {
            activeRoute.active.filterNotNull().collectLatest { follow(it) }
        }
    }

    fun toggleVoiceMuted() {
        mutableState.update { it.copy(voiceMuted = !it.voiceMuted) }
    }

    /** Ends guidance: forgets the route. The screen then leaves. */
    fun endNavigation() {
        rerouting?.cancel()
        activeRoute.clear()
    }

    private suspend fun follow(active: ActiveRoute) {
        val session = GuidanceSession(active.route)
        announcedLeavingRoute = false
        mutableState.update { startOf(active, it) }
        locationProvider.locations(highAccuracy = true).collect { location -> onLocation(active, session, location) }
    }

    /** The state before the first fix on [active]: the whole trip ahead. */
    private fun startOf(active: ActiveRoute, previous: GuidanceUiState): GuidanceUiState {
        val progress = RouteProgressTracker(active.route).update(active.route.points.firstOrNull() ?: active.destination)
        return previous.copy(
            status = if (hasPosition) GuidanceStatus.Navigating else GuidanceStatus.WaitingForLocation,
            route = active.route,
            destinationName = active.destinationName,
            banner = bannerOf(active, progress),
            remainingMeters = progress.remainingMeters,
            remainingSeconds = progress.remainingSeconds,
            arrivalEpochMillis = arrivalAfter(progress.remainingSeconds),
        )
    }

    private fun onLocation(active: ActiveRoute, session: GuidanceSession, location: Location) {
        val update = session.onLocation(location) ?: return
        hasPosition = true
        val progress = update.progress

        val status = when {
            update.hasArrived -> GuidanceStatus.Arrived
            update.isOffRoute -> rerouteFrom(active, location)
            else -> GuidanceStatus.Navigating.also { announcedLeavingRoute = false }
        }
        mutableState.update { previous ->
            previous.copy(
                status = status,
                banner = bannerOf(active, progress),
                userLocation = if (update.isOffRoute) location else onRoute(location, progress),
                remainingMeters = progress.remainingMeters,
                remainingSeconds = progress.remainingSeconds,
                arrivalEpochMillis = arrivalAfter(progress.remainingSeconds),
            )
        }
        update.announcement?.let(::announce)
    }

    /** Starts looking for a new route from [location] unless one is being looked for or was tried a moment ago. */
    private fun rerouteFrom(active: ActiveRoute, location: Location): GuidanceStatus {
        val now = nowMillis()
        val tooSoon = lastRerouteStartMillis?.let { now - it < MIN_REROUTE_INTERVAL_MILLIS } ?: false
        if (rerouting?.isActive != true && !tooSoon) {
            lastRerouteStartMillis = now
            if (!announcedLeavingRoute) announce(Announcement.Rerouting)
            announcedLeavingRoute = true
            rerouting = viewModelScope.launch { reroute(active, location) }
        }
        return if (rerouting?.isActive == true) GuidanceStatus.Rerouting else GuidanceStatus.RerouteFailed
    }

    private suspend fun reroute(active: ActiveRoute, from: Location) {
        val result = routingEngine.route(RouteRequest(from.point, active.destination, mode = active.route.mode))
        if (result is RouteResult.Success) {
            activeRoute.set(active.copy(route = result.route))
        } else {
            // The old route stays; the next off-route fix after the pause tries again.
            mutableState.update { if (it.status == GuidanceStatus.Rerouting) it.copy(status = GuidanceStatus.RerouteFailed) else it }
        }
    }

    private fun announce(announcement: Announcement) {
        if (!mutableState.value.voiceMuted) pendingAnnouncements.trySend(announcement)
    }

    private fun bannerOf(active: ActiveRoute, progress: RouteProgress): ManeuverBanner? {
        val instruction = progress.nextInstructionIndex?.let { active.route.instructions[it] } ?: return null
        return ManeuverBanner(
            instruction.maneuver,
            instruction.streetName,
            instruction.roundaboutExit,
            progress.distanceToNextInstructionMeters,
        )
    }

    /** The traveller drawn on the route, facing along it: steadier than the raw fix, which jitters and has no heading at a standstill. */
    private fun onRoute(location: Location, progress: RouteProgress) =
        location.copy(point = progress.snappedPoint, bearingDegrees = progress.routeBearingDegrees.toFloat())

    private fun arrivalAfter(seconds: Double): Long = nowMillis() + (seconds * MILLIS_PER_SECOND).toLong()

    private companion object {
        const val ANNOUNCEMENT_BUFFER = 8
        const val MIN_REROUTE_INTERVAL_MILLIS = 8_000L
        const val MILLIS_PER_SECOND = 1000.0
    }
}
