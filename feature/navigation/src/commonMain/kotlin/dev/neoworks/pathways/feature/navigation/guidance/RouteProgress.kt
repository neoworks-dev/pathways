package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.GeoPoint

/** Where a position is relative to the route, as worked out by [RouteProgressTracker]. */
internal data class RouteProgress(
    /** The nearest point on the route line. */
    val snappedPoint: GeoPoint,
    /** How far the position is from the route line. */
    val offsetMeters: Double,
    /** Distance travelled along the route to [snappedPoint]. */
    val alongMeters: Double,
    val remainingMeters: Double,
    val remainingSeconds: Double,
    /** Which straight piece of the route line the position snapped to. */
    val segmentIndex: Int,
    /** Direction of the route at [snappedPoint], degrees clockwise from north. */
    val routeBearingDegrees: Double,
    /** Index in `Route.instructions` of the next maneuver ahead (the last one, arrival, at the end); null without instructions. */
    val nextInstructionIndex: Int?,
    /** Distance along the route from [snappedPoint] to that maneuver. */
    val distanceToNextInstructionMeters: Double,
)
