package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.routing.ev.DecimalEncodedValue
import com.graphhopper.routing.ev.EncodedValueLookup
import com.graphhopper.routing.ev.RoadAccess
import com.graphhopper.routing.ev.VehicleAccess
import com.graphhopper.routing.ev.VehicleSpeed
import com.graphhopper.util.EdgeIteratorState

/** Passenger car: the roads `car_access` allows, at `car_average_speed`, avoiding destination-only roads. */
internal class CarModel(lookup: EncodedValueLookup) : VehicleModel {
    private val access = lookup.getBooleanEncodedValue(VehicleAccess.key(RoutingProfiles.CAR))
    private val speed: DecimalEncodedValue = lookup.getDecimalEncodedValue(VehicleSpeed.key(RoutingProfiles.CAR))
    private val roadAccess = lookup.getEnumEncodedValue(RoadAccess.KEY, RoadAccess::class.java)

    override val maxSpeedKmh: Double = speed.maxStorableDecimal
    override val distanceInfluenceSecondsPerKilometer: Double = DISTANCE_INFLUENCE

    override fun speedKmh(edge: EdgeIteratorState, reverse: Boolean): Double = if (reverse) edge.getReverse(speed) else edge.get(speed)

    override fun priority(edge: EdgeIteratorState, reverse: Boolean): Double {
        if (!edge.isSet(access, reverse)) return 0.0
        return when (edge.get(roadAccess)) {
            RoadAccess.DESTINATION, RoadAccess.DELIVERY, RoadAccess.CUSTOMERS -> RESTRICTED_ROAD_PRIORITY
            else -> VehicleModel.MAX_PRIORITY
        }
    }

    private companion object {
        /** As in GraphHopper's car.json. */
        const val DISTANCE_INFLUENCE = 90.0

        /** Roads open only to those with business there: usable, but never a shortcut. */
        const val RESTRICTED_ROAD_PRIORITY = 0.1
    }
}
