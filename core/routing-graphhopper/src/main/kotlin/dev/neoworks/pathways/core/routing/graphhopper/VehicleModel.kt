package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.routing.ev.BooleanEncodedValue
import com.graphhopper.routing.ev.EncodedValueLookup
import com.graphhopper.util.EdgeIteratorState

/**
 * How one travel profile rates a road segment. This replaces GraphHopper's "custom model" JSON,
 * whose expressions are compiled to JVM bytecode at runtime (Janino): Android cannot load that,
 * so the same rules are written here as plain code, mirroring GraphHopper's `car.json`,
 * `bike.json` and `foot.json`.
 *
 * Both the region builder (landmark preparation) and the app (queries) use these classes, so the
 * weights stored in a routing graph always match the weights used to search it.
 */
internal interface VehicleModel {
    /** Fastest speed [speedKmh] can return; bounds the search heuristic. */
    val maxSpeedKmh: Double

    /** Seconds charged per kilometre on top of the travel time, to prefer shorter routes. */
    val distanceInfluenceSecondsPerKilometer: Double

    /** Speed on [edge] in km/h; 0 if the segment cannot be used. [reverse]: against the stored direction. */
    fun speedKmh(edge: EdgeIteratorState, reverse: Boolean): Double

    /** Between 0 (forbidden) and 1 (ideal); a lower priority makes the segment less attractive without slowing the trip. */
    fun priority(edge: EdgeIteratorState, reverse: Boolean): Double

    companion object {
        /** The highest value [priority] returns. */
        const val MAX_PRIORITY = 1.0
    }
}

/** The model for GraphHopper profile [profileName], reading from the encoded values in [lookup]. */
internal fun vehicleModelFor(profileName: String, lookup: EncodedValueLookup): VehicleModel = when (profileName) {
    RoutingProfiles.CAR -> CarModel(lookup)
    RoutingProfiles.BIKE -> BikeModel(lookup)
    RoutingProfiles.FOOT -> FootModel(lookup)
    else -> throw IllegalArgumentException("Unknown routing profile '$profileName'")
}

/** Reads [value] in the direction of travel. */
internal fun EdgeIteratorState.isSet(value: BooleanEncodedValue, reverse: Boolean): Boolean = if (reverse) getReverse(value) else get(value)
