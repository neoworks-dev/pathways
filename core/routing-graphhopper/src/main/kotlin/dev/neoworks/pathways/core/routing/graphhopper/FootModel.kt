package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.routing.ev.EncodedValueLookup
import com.graphhopper.routing.ev.FootRoadAccess
import com.graphhopper.routing.ev.HikeRating
import com.graphhopper.routing.ev.MtbRating
import com.graphhopper.routing.ev.RoadClass
import com.graphhopper.routing.ev.VehicleAccess
import com.graphhopper.routing.ev.VehiclePriority
import com.graphhopper.routing.ev.VehicleSpeed
import com.graphhopper.util.EdgeIteratorState

/** Pedestrian, after GraphHopper's foot.json: prefers footways, avoids demanding trails and private roads. */
internal class FootModel(lookup: EncodedValueLookup) : VehicleModel {
    private val access = lookup.getBooleanEncodedValue(VehicleAccess.key(RoutingProfiles.FOOT))
    private val averageSpeed = lookup.getDecimalEncodedValue(VehicleSpeed.key(RoutingProfiles.FOOT))
    private val footPriority = lookup.getDecimalEncodedValue(VehiclePriority.key(RoutingProfiles.FOOT))
    private val roadAccess = lookup.getEnumEncodedValue(FootRoadAccess.KEY, FootRoadAccess::class.java)
    private val roadClass = lookup.getEnumEncodedValue(RoadClass.KEY, RoadClass::class.java)
    private val mountainBikeRating = lookup.getIntEncodedValue(MtbRating.KEY)
    private val hikeRating = lookup.getIntEncodedValue(HikeRating.KEY)

    override val maxSpeedKmh: Double = averageSpeed.maxStorableDecimal
    override val distanceInfluenceSecondsPerKilometer: Double = 0.0

    override fun speedKmh(edge: EdgeIteratorState, reverse: Boolean): Double =
        if (reverse) edge.getReverse(averageSpeed) else edge.get(averageSpeed)

    override fun priority(edge: EdgeIteratorState, reverse: Boolean): Double {
        if (!edge.isSet(access, reverse) || edge.get(hikeRating) >= MIN_FORBIDDEN_HIKE_RATING) return 0.0
        if (edge.get(roadClass) == RoadClass.BRIDLEWAY && edge.get(roadAccess) != FootRoadAccess.YES) return 0.0

        var priority = if (reverse) edge.getReverse(footPriority) else edge.get(footPriority)
        // mtb_rating 0 means "unknown"; 1 corresponds to mtb:scale=0.
        if (edge.get(mountainBikeRating) > MAX_COMFORTABLE_MOUNTAIN_BIKE_RATING) priority *= DIFFICULT_TRAIL_PRIORITY_FACTOR
        if (edge.get(roadAccess) == FootRoadAccess.PRIVATE) priority *= PRIVATE_ROAD_PRIORITY_FACTOR
        return priority
    }

    private companion object {
        const val MIN_FORBIDDEN_HIKE_RATING = 2
        const val MAX_COMFORTABLE_MOUNTAIN_BIKE_RATING = 3
        const val DIFFICULT_TRAIL_PRIORITY_FACTOR = 0.7
        const val PRIVATE_ROAD_PRIORITY_FACTOR = 0.1
    }
}
