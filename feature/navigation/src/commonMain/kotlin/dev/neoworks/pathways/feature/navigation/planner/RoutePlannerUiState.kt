package dev.neoworks.pathways.feature.navigation.planner

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.core.model.TravelMode

/** Why no route is shown; each has its own message and way out. */
internal sealed interface PlannerFailure {
    /** No position fix: no permission, location off, or no signal yet. */
    data object NoLocation : PlannerFailure

    /** No downloaded region covers both ends. */
    data object NoRoutingData : PlannerFailure

    /** The start or the destination is too far from a road usable by the travel mode. */
    data object PointNotRoutable : PlannerFailure

    data object NoPathFound : PlannerFailure

    data class Error(val message: String) : PlannerFailure
}

internal sealed interface PlannerStatus {
    /** Waiting for the device position, the start of the route. */
    data object Locating : PlannerStatus

    data object Routing : PlannerStatus

    data class Ready(val route: Route) : PlannerStatus

    data class Failed(val failure: PlannerFailure) : PlannerStatus
}

internal data class RoutePlannerUiState(
    val destination: GeoPoint,
    /** What the destination is called, if it has a name; the screen falls back to a generic title. */
    val destinationName: String?,
    val mode: TravelMode = TravelMode.Car,
    val status: PlannerStatus = PlannerStatus.Locating,
    /** The turn-by-turn list of the route is open. */
    val showSteps: Boolean = false,
) {
    val route: Route? get() = (status as? PlannerStatus.Ready)?.route
}
