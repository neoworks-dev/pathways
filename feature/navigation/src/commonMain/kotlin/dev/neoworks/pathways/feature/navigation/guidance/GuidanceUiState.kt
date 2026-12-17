package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.Route

/** What the traveller needs to know about the next maneuver. */
internal data class ManeuverBanner(
    val maneuver: Maneuver,
    val streetName: String?,
    val roundaboutExit: Int?,
    /** Distance from the traveller to the maneuver. */
    val distanceMeters: Double,
)

internal enum class GuidanceStatus {
    /** There is no route to follow, for example after the app was restarted on this screen; the screen leaves. */
    NoRoute,

    /** No position fix yet. */
    WaitingForLocation,

    Navigating,

    /** Off the route; a new one is being worked out. */
    Rerouting,

    /** Off the route and no new route could be found (yet); the old one is kept and another try follows. */
    RerouteFailed,

    Arrived,
}

internal data class GuidanceUiState(
    val status: GuidanceStatus = GuidanceStatus.WaitingForLocation,
    val route: Route? = null,
    val destinationName: String? = null,
    val banner: ManeuverBanner? = null,
    /** Where to draw the user: on the route while following it, at the real position when off it. */
    val userLocation: Location? = null,
    val remainingMeters: Double = 0.0,
    val remainingSeconds: Double = 0.0,
    /** Estimated arrival, in epoch milliseconds; null before the first fix. */
    val arrivalEpochMillis: Long? = null,
    val voiceMuted: Boolean = false,
)
