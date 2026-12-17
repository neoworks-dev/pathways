package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.routing.ev.BikeRoadAccess
import com.graphhopper.routing.ev.EncodedValueLookup
import com.graphhopper.routing.ev.HikeRating
import com.graphhopper.routing.ev.MtbRating
import com.graphhopper.routing.ev.RoadClass
import com.graphhopper.routing.ev.Roundabout
import com.graphhopper.routing.ev.VehicleAccess
import com.graphhopper.routing.ev.VehiclePriority
import com.graphhopper.routing.ev.VehicleSpeed
import com.graphhopper.util.EdgeIteratorState

/**
 * Bicycle, after GraphHopper's bike.json: prefers bike-friendly roads (`bike_priority`), pushes the
 * bike against one-way streets at walking pace, and avoids mountain-bike trails and private roads.
 */
internal class BikeModel(lookup: EncodedValueLookup) : VehicleModel {
    private val access = lookup.getBooleanEncodedValue(VehicleAccess.key(RoutingProfiles.BIKE))
    private val averageSpeed = lookup.getDecimalEncodedValue(VehicleSpeed.key(RoutingProfiles.BIKE))
    private val bikePriority = lookup.getDecimalEncodedValue(VehiclePriority.key(RoutingProfiles.BIKE))
    private val roadAccess = lookup.getEnumEncodedValue(BikeRoadAccess.KEY, BikeRoadAccess::class.java)
    private val roadClass = lookup.getEnumEncodedValue(RoadClass.KEY, RoadClass::class.java)
    private val roundabout = lookup.getBooleanEncodedValue(Roundabout.KEY)
    private val mountainBikeRating = lookup.getIntEncodedValue(MtbRating.KEY)
    private val hikeRating = lookup.getIntEncodedValue(HikeRating.KEY)

    override val maxSpeedKmh: Double = averageSpeed.maxStorableDecimal
    override val distanceInfluenceSecondsPerKilometer: Double = 0.0

    override fun speedKmh(edge: EdgeIteratorState, reverse: Boolean): Double {
        var speed = if (reverse) edge.getReverse(averageSpeed) else edge.get(averageSpeed)
        if (isPushing(edge, reverse) || isRestricted(edge)) speed = minOf(speed, PUSHING_SPEED_KMH)
        return speed
    }

    override fun priority(edge: EdgeIteratorState, reverse: Boolean): Double {
        if (edge.get(mountainBikeRating) > MAX_MOUNTAIN_BIKE_RATING) return 0.0
        if (edge.get(hikeRating) > MAX_HIKE_RATING) return 0.0
        if (edge.get(roadClass) == RoadClass.BRIDLEWAY && edge.get(roadAccess) != BikeRoadAccess.YES) return 0.0

        var priority = if (reverse) edge.getReverse(bikePriority) else edge.get(bikePriority)
        if (isRestricted(edge)) priority *= RESTRICTED_ROAD_PRIORITY_FACTOR
        if (!edge.isSet(access, reverse)) {
            // Against a one-way street the bike can only be pushed; never inside a roundabout.
            if (!edge.isSet(access, !reverse) || edge.get(roundabout)) return 0.0
            priority *= PUSHING_PRIORITY_FACTOR
        }
        return priority
    }

    private fun isPushing(edge: EdgeIteratorState, reverse: Boolean): Boolean = !edge.isSet(access, reverse) && edge.isSet(access, !reverse)

    private fun isRestricted(edge: EdgeIteratorState): Boolean =
        edge.get(roadAccess).let { it == BikeRoadAccess.PRIVATE || it == BikeRoadAccess.DESTINATION }

    private companion object {
        const val PUSHING_SPEED_KMH = 6.0
        const val PUSHING_PRIORITY_FACTOR = 0.2
        const val RESTRICTED_ROAD_PRIORITY_FACTOR = 0.1
        const val MAX_MOUNTAIN_BIKE_RATING = 2
        const val MAX_HIKE_RATING = 1
    }
}
