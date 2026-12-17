package dev.neoworks.pathways.core.model

enum class TravelMode { Car, Bike, Foot }

data class RouteRequest(val from: GeoPoint, val to: GeoPoint, val via: List<GeoPoint> = emptyList(), val mode: TravelMode)

data class Route(
    /** The line to draw, from start to destination. */
    val points: List<GeoPoint>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val instructions: List<RouteInstruction>,
    val mode: TravelMode,
)

/** One maneuver, starting at [pointIndex] in [Route.points]. */
data class RouteInstruction(
    val maneuver: Maneuver,
    /** The street the maneuver leads onto, if it has a name. */
    val streetName: String?,
    /** Distance and time from this maneuver to the next one. */
    val distanceMeters: Double,
    val durationSeconds: Double,
    val pointIndex: Int,
    /** For [Maneuver.Roundabout]: which exit to take, counted from 1. */
    val roundaboutExit: Int? = null,
)

enum class Maneuver {
    Depart,
    Continue,
    SlightLeft,
    Left,
    SharpLeft,
    SlightRight,
    Right,
    SharpRight,
    UTurn,
    KeepLeft,
    KeepRight,
    Roundabout,
    Arrive,
}

sealed interface RouteResult {
    data class Success(val route: Route) : RouteResult

    sealed interface Failure : RouteResult

    /** No installed region with routing data covers both ends. */
    data object NoRoutingData : Failure

    /** A point is too far from any road usable with the travel mode. */
    data object PointNotRoutable : Failure

    data object NoPathFound : Failure

    data class Error(val message: String) : Failure
}
